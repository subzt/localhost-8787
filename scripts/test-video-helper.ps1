$ErrorActionPreference = 'Stop'
# Compile only the embedded source. Never execute the helper's startup/replacement code.
$asset = Join-Path $PSScriptRoot '../app/src/main/assets/blazeit-pc.bat'
$sourceText = [IO.File]::ReadAllText((Resolve-Path $asset))
$match = [regex]::Match($sourceText, "(?s)\`$source = @'\r?\n(.*?)\r?\n'@")
if (!$match.Success) { throw 'Embedded C# not found' }
Add-Type -TypeDefinition $match.Groups[1].Value -Language CSharp -ReferencedAssemblies System.Windows.Forms, System.Drawing, System.IO.Compression, System.IO.Compression.FileSystem, System.Web.Extensions, System.Web
Add-Type -TypeDefinition @'
using System;
using System.IO;
using System.Net;
using System.Net.Sockets;
using System.Reflection;
using System.Text;
using System.Threading;
public static class VideoHttpTest {
    public static string Request(Type helper, string method, object cast, string request) {
        var listener = new TcpListener(IPAddress.Loopback, 0); listener.Start();
        int port = ((IPEndPoint)listener.LocalEndpoint).Port;
        Exception failure = null;
        var thread = new Thread(delegate() {
            try {
                using (var peer = listener.AcceptTcpClient()) {
                    peer.ReceiveTimeout = peer.SendTimeout = 3000;
                    helper.GetMethod(method, BindingFlags.Static | BindingFlags.NonPublic).Invoke(null,
                        cast == null ? new object[] { peer } : new object[] { cast, peer });
                }
            } catch (Exception e) { failure = e; }
        });
        thread.IsBackground = true; thread.Start();
        string result;
        using (var client = new TcpClient("127.0.0.1", port)) {
            client.ReceiveTimeout = 5000;
            var stream = client.GetStream(); var bytes = Encoding.UTF8.GetBytes(request);
            stream.Write(bytes, 0, bytes.Length);
            result = new StreamReader(stream).ReadToEnd();
        }
        listener.Stop();
        if (!thread.Join(5000)) throw new Exception("HTTP handler did not finish");
        if (failure != null) throw failure;
        return result;
    }
}
'@
$flags = [Reflection.BindingFlags]'Static,NonPublic'
$type = [BlazeItPc]
function Invoke-Helper($name, [object[]]$arguments) {
    $type.GetMethod($name, $flags).Invoke($null, $arguments)
}
function Assert($condition, $message) { if (!$condition) { throw $message } }
foreach ($address in @('127.0.0.1','10.1.2.3','192.168.1.1','172.16.1.1','169.254.1.1','100.64.1.1','::1','fc00::1','::ffff:192.168.1.1')) {
    Assert (!(Invoke-Helper 'PublicAddress' @([Net.IPAddress]::Parse($address)))) "Allowed private address $address"
}
foreach ($address in @('8.8.8.8','2606:4700:4700::1111')) {
    Assert (Invoke-Helper 'PublicAddress' @([Net.IPAddress]::Parse($address))) "Rejected public address $address"
}
foreach ($url in @('file:///C:/test','http://localhost/video','http://user:pass@example.com/a','http://host.local/a')) {
    Assert (!(Invoke-Helper 'MediaUri' @($url, $null))) "Allowed invalid source $url"
}
$sessionType = $type.GetNestedType('VideoSession', [Reflection.BindingFlags]'NonPublic')
$cast = [Activator]::CreateInstance($sessionType, $true)
$cast.Id = 'test-session'
$type.GetField('video', $flags).SetValue($null, $cast)
$bytes = [byte[]]@(1,2,3)
Assert ((Invoke-Helper 'VideoChunk' @('test-session', $bytes, '0')) -match '"ok":true') 'First chunk rejected'
Assert ((Invoke-Helper 'VideoChunk' @('test-session', $bytes, '0')) -match '"ok":false') 'Duplicate sequence accepted'
Assert ((Invoke-Helper 'VideoChunk' @('stale-session', $bytes, '1')) -match '"ok":false') 'Stale session accepted'
Assert ($cast.PendingBytes -eq 3) 'Rejected chunks changed pending bytes'
Assert ($cast.NextSequence -eq 1) 'Sequence advanced on a rejected chunk'
$cast.Toggle = $true
Assert ((Invoke-Helper 'CastStatus' @('test-session')) -match '"toggle":true') 'Pause event lost'
Assert ((Invoke-Helper 'CastStatus' @('test-session')) -match '"toggle":false') 'Pause event delivered twice'
$cast.Contexts.Add('https://example.com', (New-Object 'System.Collections.Generic.Dictionary[string,string]'))
Invoke-Helper 'EndVideo' @('stale-session', $false)
Assert (!$cast.Closed) 'Stale stop closed current session'
Invoke-Helper 'EndVideo' @('test-session', $false)
Assert ($cast.Closed -and $cast.PendingBytes -eq 0 -and $cast.Contexts.Count -eq 0) 'Stop did not release buffers and credentials'
$type.GetField('videoToken', $flags).SetValue($null, 'test-secret')
function Local-Http($request) { [VideoHttpTest]::Request($type, 'ServeLocal', $null, $request) }
Assert ((Local-Http "POST /blazeit/cast/config HTTP/1.1`r`nOrigin: https://untrusted.example`r`nContent-Length: 0`r`n`r`n") -match '403 Forbidden') 'Web page obtained helper token'
Assert ((Local-Http "POST /blazeit/cast/config HTTP/1.1`r`nOrigin: chrome-extension://aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa`r`nContent-Length: 0`r`n`r`n") -match '"token":"test-secret"') 'Extension config handshake failed'
Assert ((Local-Http "POST /blazeit/cast/config HTTP/1.1`r`nOrigin: moz-extension://01234567-89ab-cdef-0123-456789abcdef`r`nContent-Length: 0`r`n`r`n") -match '"token":"test-secret"') 'Firefox config handshake failed'
Assert ((Local-Http "POST /blazeit/cast/config HTTP/1.1`r`nOrigin: moz-extension://not-an-extension`r`nContent-Length: 0`r`n`r`n") -match '403 Forbidden') 'Malformed Firefox origin accepted'
Assert ((Local-Http "POST /blazeit/cast/control?t=test-secret HTTP/1.1`r`nContent-Length: 1`r`n`r`n{") -match '"ok":false') 'Malformed control was not safely rejected'
Assert ((Local-Http "POST /blazeit/video/chunk?t=test-secret HTTP/1.1`r`nContent-Length: 4194305`r`n`r`n") -match '413 Payload Too Large') 'Oversized request accepted'
$cast.Closed = $false; $cast.Key = 'capability'
$prefix = "GET /cast/test-session?key="
$suffix = " HTTP/1.1`r`nHost: relay`r`n`r`n"
Assert ([VideoHttpTest]::Request($type, 'ServeCastMedia', $cast, $prefix + 'wrong&url=https%3A%2F%2Fexample.com%2Fvideo' + $suffix) -match '403 Forbidden') 'Wrong media capability accepted'
Assert ([VideoHttpTest]::Request($type, 'ServeCastMedia', $cast, $prefix + 'capability&url=http%3A%2F%2Flocalhost%2Fvideo' + $suffix) -match '400 Bad Request') 'Relay allowed localhost'
Assert ([VideoHttpTest]::Request($type, 'ServeCastMedia', $cast, $prefix + 'capability&url=http%3A%2F%2F192.168.1.1%2Fvideo' + $suffix) -eq '') 'Relay fetched a private address'
Write-Output 'PASS: helper compiles; URL/address validation, chunk ordering, stale sessions, one-shot controls, cleanup, extension handshake, malformed/oversized HTTP, and relay capabilities'
