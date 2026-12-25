import json,zipfile,cv2,glob,re,subprocess,sys
R='/home/claude/magnum/'; M={m['id']:m for m in json.load(open(R+'core/build-assets/makes.json'))['makes']}; F=lambda h:glob.glob(f'/tmp/claude-tool-results/*/*{h}.png')[0]
G={'Sirius':(5,'e68cacda'),'Procyon':(6,'814ef24b'),'Regulus':(7,'6daaab84'),'Corvus':(8,'91d7186d'),'Spica':(9,'084adcef'),'Arcturus':(10,'631224a6'),'Alkaid':(11,'66b674ff'),'Alphecca':(12,'d617aa3d'),'Vega':(14,'69f39ffb'),'Deneb_Algedi':(15,'bd05d59f')}
S={'sg_gems':'Star gems of the Behenian stars','sg_seals':'Heptacle and seals of the seven night angels (1796)'}; P={};A={};z='/home/claude/ship/Hyparxis-pack-star-gems-and-seals-1.zip'; o=zipfile.ZipFile(z,'w'); n=t=0
def put(k,src,st,name,work,rows,make=None):
    global n,t
    im=cv2.imread(src); hi=cv2.imencode('.webp',im,[1,90,cv2.IMWRITE_WEBP_QUALITY,90][2:])[1].tobytes(); sm=cv2.imencode('.webp',cv2.resize(im,(480,480),interpolation=cv2.INTER_AREA),[cv2.IMWRITE_WEBP_QUALITY,84])[1].tobytes()
    L=[(f'art/flow/{k}.webp',sm),(f'art_hi/{k}.webp',hi)]+([('art_hi/made_'+re.sub('[^A-Za-z0-9]','_',make)+'.webp',hi)] if make else [])
    for a,b in L: o.writestr(a,b); n+=1; t+=len(b)
    P[k]=dict(path=f'flow/{k}.webp',set=st,caption=name,source_work=work,source_page='',stream='',source_line=work,w=480,h=480); A[k]={'t':name,'k':S[st],'s':[['What it is',[[a,b[:900],''] for a,b in rows if b]]]}
for s,(i,h) in G.items():
    m=M[f'M24AST-148#{i}']; put('sg_'+s,F(h),'sg_gems',m['thing'].replace(' (image + sigil)',''),json.load(open(R+'core/build-assets/makes.json'))['books']['M24AST-148'],[['For',m['use']],['Made of',m['materials']],['The figure',m['figure']],['When',m['when']],['Page',m['page']],['The picture','Pictured by FLUX 3 Image Klein from one of the figures the book allows. The setting is our choice, and the sigil is not shown: take it from the book.']],m['id'])
W='A Collection of Magical Secrets (Wellcome MS 4669, 1796), ed. Skinner and Rankine'
for f in sorted(glob.glob('/home/claude/work/free/seals/*.webp')):
    b=f.split('/')[-1][:-5]
    if b.startswith('HEPT'): put('sg_heptacle',f,'sg_seals','Heptacle of the seven names',W,[['For','What its psalm verse is for: favour, honour, health, victory, knowledge'],['Made of','Pure gold, pure silver or virgin wax'],['How it is laid out','Name of God in each point, its angel beneath; the verse for the need goes in the empty middle. Turn the names so the ruling day stands at the top.'],['When','Begun before sunrise on the day of the ruling planet, seven mornings, finished on the eighth'],['Page','sections 34-36 of the file'],['The picture','Names drawn from the manuscript\'s own figure, with Mars at the top as drawn there.']])
    else:
        _,p,a=b.split('_'); put('sg_'+a,f,'sg_seals',f'{a}, night angel of {p}',W,[['For','An answer in a dream, on the night of his day'],['Made of','In the book: new blessed ink on blessed paper, a dove feather for a pen'],['How it is used','Fast, cense the room, kneel and pray with a blessed candle; write the question under the seal, lay it under the pillow and sleep'],['Page','sections 39-46 of the file'],['The picture','The strokes are the manuscript\'s own ink, cut into metal; the rings are redrawn true. The metal is our choice.']])
o.writestr('data/painted_add.star-gems-and-seals.json',json.dumps({'pictures':P,'sets':S},ensure_ascii=False));o.writestr('data/art_about.star-gems-and-seals.json',json.dumps(A,ensure_ascii=False));o.writestr('pack.json',json.dumps({'id':'star-gems-and-seals','title':'Star gems, the Heptacle and the seven night angels','version':'1','about':f'{len(P)} hyperrealistic pieces: ten star gems, the Heptacle of 1796 and the seals of the seven night angels.','files':n+2,'bytes':t}));o.close()
subprocess.run([sys.executable,'-I',R+'tools/pack_label_first.py',z],check=True)
