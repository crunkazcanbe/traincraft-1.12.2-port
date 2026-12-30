#!/usr/bin/env python3
"""pos.py out/sheet-X-stock: where the models stand. forward 0 = the entity, front bogie at |shift| from EnumTrains"""
import os,re,sys,collections
D=sys.argv[1]+'/'; E=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../../src/main/java/train/common/library/EnumTrains.java')).read()
sh={}
for l in E.splitlines():
    m=re.match(r'\s+\w+\("[^"]*",\s*(\w+)\.class',l)
    if not m: continue
    t=re.sub(r'new String\[\]\{[^}]*\}','X',l); t=re.sub(r'"[^"]*"','S',t); a=[x.strip() for x in t[t.index('(')+1:t.rindex(')')].split(',')]
    n=[x for x in a]; 
    try: sh[m[1]]=abs(float((n[-1] if n[-1]!='S' else n[-2]).rstrip('dDfF'))) if len(a)>=16 else 0
    except ValueError: sh[m[1]]=0
L=[l.rstrip('\n').split('\t') for l in open(D+'sheet.tsv')]; by=collections.defaultdict(dict); rows=0
for r in L:
    if r[0]=='ROW': by[r[1]].setdefault(r[2],r); rows+=1
print(len(by),'trains',rows,'pictures measured')
out=[];turn=[];seat=[];mag=[];thin=[]
for n,d in by.items():
    for k,r in d.items():
        s=sh.get(n,0) if r[4]=='true' else 0; mn,mx,y0,y1,mg,s0,s1=map(float,r[6:13]); 
        if k=='0':
            c=(mn+mx)/2-s/2; out.append((round(c,2),n,'bogie %.1f body %.2f..%.2f'%(s,mn,mx))); b0=(mn,mx)
            if (s0+s1)/2>.1 or (s0+s1)/2<-.1: thin.append((n,'sideways off',s0,s1))
            if mx-mn<1.6 or y1-y0<.7: thin.append((n,'size',round(mx-mn,2),round(y1-y0,2)))
            if y0<-.85 or y0>-.35: thin.append((n,'height',y0,y1))
        elif max(abs(mn-b0[0]),abs(mx-b0[1]))>.12: turn.append((n,k,mn,mx,b0))
        if len(r)>16:
            f,q,u=map(float,r[16:19])
            if f<mn-.05 or f>mx+.05 or not s0-.05<=q<=s1+.05: seat.append((n,k,f,q,u,(mn,mx),(s0,s1)))
for r in L:
    if r[0]=='ROW' and (r[10]=='EMPTY' or float(r[10])>.005 or float(r[15])>.005): mag.append((r[1],r[2],r[3],r[10]))
out.sort(key=lambda t:-abs(t[0]))
print('off centre > 0.3:',sum(abs(o[0])>.3 for o in out)); [print('  ',*o) for o in out if abs(o[0])>.3]
for t,l in (('different per direction',turn),('seat outside the body',seat),('magenta or empty',mag),('odd shape',thin)): print(t,len(l)); [print('  ',*x) for x in l[:45]]
print('other lines'); [print('  ','\t'.join(r)[:180]) for r in L if r[0] not in('ROW','DONE')]
