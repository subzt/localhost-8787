// Generate explicit enum declarations and import shims from the PUBLIC host
// references. Implementations are locally authored in remote_models.dart.
const fs = require('node:fs');
const path = require('node:path');
const root = path.resolve(__dirname, '../integrations/namida');
function walk(dir) { return fs.readdirSync(dir, {withFileTypes:true}).flatMap(e => e.isDirectory() ? walk(path.join(dir,e.name)) : e.name.endsWith('.dart') ? [path.join(dir,e.name)] : []); }
const files=walk(path.join(root,'lib'));
const source=files.map(f=>fs.readFileSync(f,'utf8')).join('\n');
const enumNames=['AccountCookiesValidity','CacheDecision','ChannelNotifications','CommentsSortType','InnertubeClients','LikeAction','LikeStatus','NotificationMenuActionType','PlaylistPrivacy','VideoEndScreenItemType','VideoPlayabiltyStatus','YoutiPieOperation','YoutiPieFetchAllResType','YoutiPieSearchDate','YoutiPieSearchMatchMode','YoutiPieSearchSort','YoutiPieSearchType','YoutiPieSearchUploadDate'];
const output = ['// Locally authored compatibility enums derived from public call sites.'];
for(const name of enumNames) {
  const values = [...new Set([...source.matchAll(new RegExp('\\b'+name+'\\.([A-Za-z][A-Za-z0-9_]*)','g'))].map(m=>m[1]))].filter(v=>!['values','name','index'].includes(v));
  if(!values.length) values.push('unknown');
  output.push(`enum ${name} { ${values.join(', ')} }`);
}
const lib=path.join(root,'replacements/youtipie/lib');
fs.mkdirSync(path.join(lib,'core'),{recursive:true});
fs.writeFileSync(path.join(lib,'core/enum.dart'), output.join('\n')+'\n');
const imports=[...new Set([...source.matchAll(/import 'package:youtipie\/([^']+)'/g)].map(m=>m[1]))];
for(const relative of imports.filter(p=>p.startsWith('class/'))) {
  const destination=path.join(lib,relative);
  if(fs.existsSync(destination)) continue;
  fs.mkdirSync(path.dirname(destination),{recursive:true});
  const prefix='../'.repeat(relative.split('/').length-1);
  fs.writeFileSync(destination,`// Local compatibility import for Namida's public model reference.\nexport '${prefix}remote_models.dart';\n`);
}
console.log(`Created ${enumNames.length} enums and model import shims.`);
