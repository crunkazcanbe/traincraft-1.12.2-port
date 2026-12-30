#!/usr/bin/env python3
"""sum.py out.txt [exclude-regex]: one line per piece/train and speed"""
import re,sys,collections
d=collections.OrderedDict(); ex=re.compile(sys.argv[2]) if len(sys.argv)>2 else None; oth=[]; ok=bad=0
for l in open(sys.argv[1]):
    m=re.match(r'(ok|BAD) +(.*?) +dir=(\d) v= *(\d+) (FWD|REV)(?: HOLES\d+)? (.*)',l)
    b=re.match(r'(.*?) +dir=(\d) v= *(\d+) FWD.* (BUILD FAILED|CRASH) (.*)',l)
    if m: k=(m[2],m[4]); st=m[1]; t=m[6]; di=m[3]+m[5][0]
    elif b: k=(b[1],b[3]); st='BAD'; t=b[4]+' '+b[5]; di=b[2]
    else:
        if not l.startswith('ok'): oth.append(l.rstrip()[:250])
        continue
    e=d.setdefault(k,[0,[],'']); 
    if st=='ok': e[0]+=1; ok+=1
    else: bad+=1; e[1].append(di); e[2]=e[2] or t
for k,v in d.items():
    if v[1] and not (ex and ex.search(v[2])): print(f'{k[0]:34}{k[1]:>4} ok={v[0]} bad={",".join(v[1])} {v[2][:230]}')
print(len(d),'cases',ok,'ok',bad,'bad')
print('\n'.join(oth[:40]))
