"""The owner's own stone tablets (made by him in Flow, 25 Dec 2026): titles cut into the gold strips, card names by feature match to the deck in the app, checked by eye. PRIVATE: pictures never in Git.
Usage: stone_deck.py <src dir> <strips.json> <match.json> <out dir>"""
import cv2,json,sys,glob,numpy as np
from PIL import Image,ImageDraw,ImageFont
src,st,mt,out=sys.argv[1:5]; S={int(k):v for k,v in json.load(open(st)).items()}; M=json.load(open(mt))
M={i:k for i,k in enumerate(M)}; M.update({0:'two_of_cups',11:'four_of_wands',18:'two_of_wands',19:'ace_of_pentacles',21:'ace_of_cups',22:'ace_of_wands',75:'the_fool',76:'ace_of_swords',77:'seven_of_cups'}); del M[42]
assert len(set(M.values()))==78==len(M)
T=['the_fool','the_magician','the_high_priestess','the_empress','the_emperor','the_hierophant','the_lovers','the_chariot','strength_fortitude','the_hermit','wheel_of_fortune','justice','the_hanged_man','death','temperance','the_devil','the_tower','the_star','the_moon','the_sun','the_last_judgment','the_world']
R=['0','I','II','III','IV','V','VI','VII','VIII','IX','X','XI','XII','XIII','XIV','XV','XVI','XVII','XVIII','XIX','XX','XXI']
F='/home/claude/magnum/ui/src/main/res/font/cinzel.ttf'
S[36]=[150,1003,564,32]
def font(z):
    f=ImageFont.truetype(F,z)
    try: f.set_variation_by_axes([700])
    except Exception: pass
    return f
for i,k in M.items():
    g=cv2.imread(f'{src}/{i:02d}.jpg'); g=cv2.resize(g,None,fx=2,fy=2,interpolation=cv2.INTER_LANCZOS4)
    if i not in (26,53):
        t=k.replace('_',' ').upper().replace('STRENGTH FORTITUDE','STRENGTH'); t=(R[T.index(k)]+'   '+t) if k in T else t
        x,y,w,h=[2*v for v in S[i]]; z=int(h*.62); gap=.09; lim=.86
        if w<330 and k in T: t=t.replace('   ',' '); gap=.03; lim=.95
        while True:
            f=font(z); sp=z*gap; tw=sum(f.getlength(c) for c in t)+sp*(len(t)-1)
            if tw<=w*lim or z<12: break
            z-=1
        q=4; m=Image.new('L',(w*q,h*q),0); d=ImageDraw.Draw(m); f=font(z*q); b=f.getbbox('H'); px=(w-tw)/2*q
        for c in t: d.text((px,h*q/2-(b[1]+b[3])/2),c,font=f,fill=255); px+=f.getlength(c)+sp*q
        m=np.array(m.resize((w,h),Image.LANCZOS)).astype(np.float32)/255; dep=cv2.GaussianBlur(m,(0,0),1.)*.7+cv2.GaussianBlur(m,(0,0),2.2)*.3
        l=np.clip((cv2.Sobel(dep,cv2.CV_32F,1,0)+cv2.Sobel(dep,cv2.CV_32F,0,1))*1.2,-1,1)[...,None]; r=g[y:y+h,x:x+w].astype(np.float32)
        o=r*(1-.80*m[...,None])-np.clip(l,0,1)*r*.35+np.clip(-l,0,1)*(1-m[...,None])*(np.array([150,215,250],np.float32)-r)*.55; g[y:y+h,x:x+w]=np.clip(o,0,255).astype(np.uint8)
    cv2.imwrite(f'{out}/{k}.webp',g,[cv2.IMWRITE_WEBP_QUALITY,84])
