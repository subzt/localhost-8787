const fs = require('node:fs');
const path = require('node:path');
const filename = path.resolve(__dirname, '../tmp/namida-integration/namida-analysis.txt');
const errors = fs.readFileSync(filename, 'utf8').split(/\r?\n/).filter(l=>l.startsWith('ERROR|'));
const report = {};
for(const line of errors) {
  const fields=line.split('|');
  const message=fields.slice(7).join('|');
  const match=message.match(/The (getter|setter|method) '([^']+)' isn't defined for the type '([^']+)'/);
  if(match) {
    const [,kind,name,type]=match;
    report[type]??={};
    report[type][name]??={kind,source:fields[3],line:Number(fields[4])};
  }
}
fs.writeFileSync(path.resolve(__dirname,'../tmp/namida-integration/api-gaps.json'),JSON.stringify(report,null,2));
for(const type of process.argv.slice(2)) console.log(type+': '+Object.keys(report[type]??{}).join(', '));
