import json,glob,re,collections,lzma,base64,hashlib,zipfile
made={re.sub(r'\W','_',n) for n in zipfile.ZipFile('/home/claude/ship/Hyparxis-pack-made-from-the-books-1.zip').namelist()}
bad=re.compile(r"\b(naked|nude|nudity|sexual|sex|intercourse|copulat\w*|phall\w*|genital\w*|penis|vulva|vagina|semen|breasts?|rape\w*|ravish\w*|incest\w*|suicid\w*|hang(?:s|ed)? (?:him|her|them)sel\w*|kill(?:s|ed)? (?:him|her|them)sel\w*|noose|castrat\w*|dismember\w*|behead\w*|decapitat\w*|entrails|disembowel\w*|flay\w*|corpses?|tortur\w*|mutilat\w*|impal\w*|slaughter\w*|gore|bloody|abort\w*|devour\w* (?:his|her|their) (?:own )?child\w*|swastika|hitler|nazi|jews?|gyps(?:y|ies)|lovers? (?:in|embrac)\w*|lies with|lay with|undress\w*|self-harm|cuts? off)\b",re.I)
P=[];why=collections.Counter()
for f in sorted(glob.glob('/home/claude/ship/prompts/*/prompts.json')):
    d=json.load(open(f)); l=d if isinstance(d,list) else d.get('lines') or list(d.values())
    for x in l:
        if not isinstance(x,dict): continue
        t=x['line']
        if 'INSCRIPTION' in t: why['writing']+=1; continue
        if x.get('flag'): why['flagged']+=1; continue
        if bad.search(t): why['words']+=1; continue
        if any(x['code'] in m or re.sub(r'\W','_',x['code']) in m for m in made): why['made']+=1; continue
        if re.search(r'form not (described|given|stated)|not described\)|no figure given',t): why['no form given']+=1; continue
        t=re.sub(r'\b(?:Colours|Made of|Form|Size): (?:not (?:stated|given|described)|none(?: stated)?)[^.]*\.\s*','',t); t=re.sub(r'\(p+\. ?[^)]*\)|\(pdf[^)]*\)|\(p\d[^)]*\)','',t)
        t=re.sub(r'^\S+\s+','',t).replace('No writing anywhere.','').strip(); m=re.match(r'([^.a-z]{3,}?[A-Z)])\.\s',t); t=(m[1].capitalize()+': '+t[m.end():] if m else t); t=t.replace('One scene that shows the turning point of this story, as a great sacred painting or temple relief brought to life, with each figure it names: ','').replace('A vision as the rite describes it: ',''); P.append([x['code'],x['kind'],t[:800]])
order={'M':0,'I':1,'V':2,'B':3,'S':4}; P.sort(key=lambda p:order[p[1]])
print(len(P),collections.Counter(p[1] for p in P),why); raw=json.dumps(P,ensure_ascii=False).encode(); b=base64.b64encode(lzma.compress(raw,preset=9)); print(len(raw),len(b))
for i in range(0,len(b),60000): open(f'p{i//60000}.txt','wb').write(b[i:i+60000]); print(i//60000,hashlib.sha256(b[i:i+60000]).hexdigest())
for k in 'MIVBS': print([p for p in P if p[1]==k][7][2][:330])
import os
for f in glob.glob('p*.txt'): os.remove(f)
buf='';n=0
def out():
    global buf,n
    b=buf.encode(); open(f'p{n:02d}.txt','wb').write(b); print(f'p{n:02d}',len(b),hashlib.sha256(b).hexdigest()); n+=1; buf=''
for c,k,t in P:
    l=f"{c}\t{' '.join(t.split())}\n"
    if len((buf+l).encode())>64000: out()
    buf+=l
out()
