"""Keep the whole-library job alive across small library additions during the pass."""
import argparse,json,os,subprocess,sys,time
from pathlib import Path
from align import Phone
from inventory import fingerprint

def main():
    ap=argparse.ArgumentParser();ap.add_argument('--phone',required=True);ap.add_argument('--out',required=True);ap.add_argument('--serial');args=ap.parse_args()
    if args.serial:os.environ['PHONE_BRIDGE_SERIAL']=args.serial
    here=Path(__file__).resolve().parent;out=Path(args.out).resolve();out.mkdir(exist_ok=True)
    Phone(args.phone).repair_usb()
    for round_number in range(1,101):
        print('Full library pass',round_number,flush=True)
        for program in ['inventory.py','complete.py']:
            result=subprocess.run([sys.executable,'-W','ignore','-u',str(here/program),'--phone',args.phone,'--out',str(out)])
            if result.returncode:raise SystemExit(result.returncode)
        report=json.loads((out/'progress.json').read_text(encoding='utf-8'))
        if not report.get('complete'):
            if report.get('authorizationBlocked'):print('Phone authorization needs attention; no new pairing was attempted.',flush=True);raise SystemExit(1)
            if round_number<10:
                print('Retrying failed requests; completed work is saved.',flush=True);time.sleep(min(300,30*round_number));continue
            print('Run has persistent errors; completed work is saved. See progress.json.',flush=True);raise SystemExit(1)
        previous={fingerprint(t) for t in json.loads((out/'tracks.json').read_text(encoding='utf-8'))}
        latest={fingerprint(t) for t in Phone(args.phone).tracks()}
        if previous==latest:
            print('Full current catalogue checked; all matched lyrics have been processed.',flush=True);return
        print('Library changed during processing; including new/changed songs.',flush=True)
    print('Library still changing; rerun this command to include later additions.',flush=True)

if __name__=='__main__':main()
