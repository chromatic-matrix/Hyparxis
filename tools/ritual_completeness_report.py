"""Build-time audit of ritual completeness (mirror of core/RitualCompleteness.kt). Usage: ritual_completeness_report.py <core.sqlite> <out.md>"""
import json, re, sqlite3, sys, collections
EVO=re.compile(r'evocat|evoke|conjur(e|ation) of (the )?spirit|call(ing)? (up |forth )?(the |a )?(spirit|demon|daemon|angel|genius|intelligence)|into the triangle|to visible appearance',re.I)
DEP=re.compile(r'licen[cs]e to depart|licen[cs]e (the|each|him|them|it)|dismiss|depart in peace|go in peace|ite in pace|return to (thy|your) (proper )?place|discharge (the )?spirit',re.I)
def L(d,k):
    v=d.get(k); return len(v) if isinstance(v,list) else (1 if isinstance(v,str) and v.strip() else 0)
def check(d):
    ws=str(d.get('words_status','')).lower(); out={}
    out['Purpose']=1 if len(str(d.get('objective','')))>10 else 0
    st=L(d,'steps'); out['Steps']=1 if st>=3 else (.5 if st else 0)
    t=str(d.get('timing','')).strip(); out['Timing']=1 if len(t)>3 and t.lower()!='not stated' else 0
    out['Materials']=1 if L(d,'materials') else 0
    out['Preparation']=1 if L(d,'preparation') else 0
    w=L(d,'words'); sp=L(d,'spoken')
    out['Spoken words']=1 if w and any(x in ws for x in ('verbatim','pd','traditional')) else (.5 if (w or sp) else 0)
    if EVO.search(' '.join(str(d.get(k,'')) for k in ('name','objective','steps'))): out['Licence to depart']=1 if DEP.search(json.dumps(d)) else 0
    return out
db=sqlite3.connect(sys.argv[1]); rows=[]
for rid,name,rec in db.execute('select id,name,record from ritual where record is not null'):
    try: d=json.loads(rec)
    except: continue
    c=check(d); rows.append((rid,name,round(100*sum(c.values())/len(c)),c))
miss=collections.Counter(k for *_,c in rows for k,v in c.items() if v==0)
bands=collections.Counter(('90-100' if s>=90 else '70-89' if s>=70 else '50-69' if s>=50 else 'below 50') for _,_,s,_ in rows)
with open(sys.argv[2],'w') as f:
    f.write(f"# Ritual completeness report\n\n{len(rows)} rites with records.\n\n## Score bands\n"+''.join(f"- {k}: {bands[k]}\n" for k in ('90-100','70-89','50-69','below 50')))
    f.write("\n## Most often missing\n"+''.join(f"- {k}: {v}\n" for k,v in miss.most_common()))
    f.write("\n## Evocations without a licence to depart\n"+''.join(f"- {rid} {name}\n" for rid,name,s,c in rows if c.get('Licence to depart')==0))
    f.write("\n## Lowest 100\n"+''.join(f"- {s}% {rid} {name} (missing: {', '.join(k for k,v in c.items() if v==0)})\n" for rid,name,s,c in sorted(rows,key=lambda r:r[2])[:100]))
print(dict(bands), miss.most_common(8))
