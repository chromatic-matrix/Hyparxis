"""Rewrite a pack so pack.json is its first entry (the app reads the label before anything else) and prove nothing else changed."""
import sys,zipfile,json,os
for f in sys.argv[1:]:
    t=f+'.tmp'
    with zipfile.ZipFile(f) as a, zipfile.ZipFile(t,'w') as b:
        n=a.namelist(); assert len(n)==len(set(n)),'duplicate names'
        for x in ['pack.json']+[x for x in n if x!='pack.json']: b.writestr(x,a.read(x))
    with zipfile.ZipFile(f) as a, zipfile.ZipFile(t) as b:
        assert b.namelist()[0]=='pack.json' and {i.filename:i.CRC for i in a.infolist()}=={i.filename:i.CRC for i in b.infolist()}
        p=json.loads(b.read('pack.json')); d=json.loads(b.read(f"data/painted_add.{p['id']}.json"))
        miss=[k for k,v in d['pictures'].items() if 'art/'+v['path'] not in b.namelist()]
    os.replace(t,f); print(os.path.basename(f),p['id'],'pictures',len(d['pictures']),'missing',len(miss),'files field',p.get('files'),'actual',len(n)-1)
