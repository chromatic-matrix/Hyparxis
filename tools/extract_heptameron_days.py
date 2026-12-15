"""Heptameron (Peter de Abano, attrib.) day conjurations and considerations from J.H. Peterson's transcription
(esotericarchives.com/solomon/heptamer.htm): Latin of the 1559 Marburg edition (M1559) and Turner's English (1655/1665).
The 1559 Latin and Turner's English are public domain; Peterson's notes are not copied."""
import re,sys,json
t=open(sys.argv[1]).read()
def emend(m):   # Peterson's corrections "word [*fix]": use the correction for the same number of words
    pre, fix = m.group(1).strip(), m.group(2).strip(); n=len(fix.split()); w=pre.split(' ')
    return ' '.join(w[:-n] + [fix]) if len(w)>=n else fix
t=re.sub(r'((?:[^\s\[\]]+ ?){1,3}) ?\[\* ?([^\]]+)\]', emend, t)
DAYS=[('Sun','Sunday','Dominic'),('Moon','Monday','Lun'),('Mars','Tuesday','Martis'),('Mercury','Wednesday','Mercurij'),('Jupiter','Thursday','Iouis'),('Venus','Friday','Veneris'),('Saturn','Saturday','Saturni')]
heads=[(d, re.search(r'Coniuratio\s+diei\s+'+k, t, re.I).start()) for d in DAYS for k in [d[2]]]
cons=[m.start() for m in re.finditer(r'Considerations of', t)]
def clean(x):
    x=re.sub(r'\[\d+\]','',x); x=re.sub(r'^C\s?ONIVRO','Coniuro',x); x=re.sub(r'^C oniuro','Coniuro',x); x=re.sub(r'\s+',' ',x).strip(); x=re.sub(r' ([,;:.])',r'\1',x); return x
out=[]
for i,((planet,day,_),h) in enumerate(heads):
    end = min([c for c in cons if c>h] + [h+12000])
    seg=t[h:end]
    m=re.search(r'\[(I\s*[Cc]onjure.*?)\]',seg,re.S)
    eng=clean(m.group(1)) if m else None
    after=seg[m.end():] if m else seg
    lm=re.search(r'C\s?(ONIVRO|oniuro|ONIURO)\b.*?(?=\n\s*\d+\.\s|\n\s*\[?(The|Conjuration|Considerations|Orationes|Oratio)\b)',after,re.S)
    lat=clean(lm.group(0)) if lm else None
    c0=max([c for c in cons if c<h], default=0); cseg=t[c0:h]
    def grab(lbl):
        mm=re.search(lbl+r'[^\n]*\n\s*([^\n]+)',cseg); return clean(mm.group(1)) if mm else None
    out.append(dict(planet=planet,day=day,angels=grab(r'The Angels of (?!the Air)[^\n]*day'),air_king=grab(r'The Angels of the Air'),
        ministers=grab(r'(?:His )?Ministers'),wind=grab(r'The winde'),perfume=grab(r'The (?:perfume|Perfume|fumigation|Fumigation|suffumigation)[^\n]*'),perfume_latin=grab(r'Fumigium'),
        latin=lat,english=eng))
json.dump(out,open(sys.argv[2],'w'),ensure_ascii=False,indent=1)
for o in out: print(o['day'],'|',o['angels'],'|',o['air_king'],'|',o['ministers'],'|',o['wind'],'|',o['perfume'],'/',o['perfume_latin'],'| LAT',len(o['latin'] or ''),(o['latin'] or '')[:60],'...',(o['latin'] or '')[-50:],'| EN',len(o['english'] or ''))
