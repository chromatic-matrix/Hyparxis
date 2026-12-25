import zipfile,json,glob,re,cv2,numpy as np,datetime
P=dict(l.rstrip('\n').split('\t',1) for l in open('Hyparxis_Pictures_Prompt_List.txt') if '\t' in l)
B={}
for f in glob.glob('/home/claude/archive/mining/records/agent/*.json'):
    k=re.sub(r'^ARCHIVE-(BOOK-)?','',f.split('/')[-1][:-5]); 
    try: B[re.sub(r'[^A-Z0-9]','',k)]=json.load(open(f)).get('title','')
    except: pass
Z=[zipfile.ZipFile(f'Hyparxis_Pictures_{k}_of_3.zip') for k in (1,2)]; N={x:z for z in Z for x in z.namelist()}
S=[x for x in N if '_B' in x]; V=[x for x in N if '_V' in x]; I=[x for x in list(Z[0].namelist())[367:468]]
def g(base,rows): return [S[base+r*16+c] for r,cs in rows.items() for c in cs]
R=lambda a,b: list(range(a,b))
st=g(0,{0:R(0,16),1:R(0,4),2:[9,10],3:[0,4,5,6,7,9,10,12,14,15],4:[6,8,13],6:[2,4],7:[1,5,7,8,10,11,12,13,14,15]})
st+=g(192,{4:[0,2,5,8,10,11],5:[4,5,6,7,8,12],6:[0,1,3,4,8,10,12,13,15],7:[0,1,8,11],8:[0,3,6,12],9:[2,4,5,6,12],10:[1,5,9,12],11:[3,5,7,8,9,10,12]})
st+=g(384,{0:[1,2,4,5,9,11],1:[0,5,8,12,13],2:[0,2,6,9,11],3:[2,3,5,11,13],4:[4,5,6,12,14],5:[0,2,3,8,13,14],6:[3,5,8,9,11],7:[0,3,4,14,15],8:[0,4,8,9],9:[3,4,8],10:[0,2,6,15],11:[1,2,4,8]})
st+=g(576,{0:[1,5,15],1:[0,1,2,3,4,5,7,12],2:[3,5,6,11,12,13],3:[0,1,11],4:[0,2,3,5,8,9],5:[2,14],6:[3,6,7,15],7:[0,3,9,11],8:[4,14,15],9:[0,5],10:[3,5]})
bad={(0,8),(0,10),(2,1),(2,12),(3,4),(3,7),(3,8),(3,10),(3,12),(4,0),(4,2),(4,3),(4,1),(4,7),(4,8),(5,0),(5,1),(5,2),(5,12),(6,12),(6,14),(6,15),(7,5),(7,7),(7,9),(7,10),(8,6),(8,7),(8,12),(9,3),(9,7),(9,12),(9,15),(10,14),(11,13)}
vi=[x for i,x in enumerate(V[:192]) if (i//16,i%16) not in bad]
F={16+1-0}; it=[x for i,x in enumerate(I) if x not in {}]
pick=[(x,'hf_tablets') for x in it]+[(x,'hf_statues') for x in st]+[(x,'hf_visions') for x in vi]
