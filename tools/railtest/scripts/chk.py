#!/usr/bin/env python3
"""chk.py out.txt : the CHECK lines of a stock sweep grouped by kind, then the runs"""
import re,sys,collections
c=collections.Counter(); ex={}
for l in open(sys.argv[1]).read().splitlines():
    if l.startswith('ok'): c['ok']+=1; continue
    n=l.split()[1] if l.startswith('BAD') else l.split()[0]
    m=re.search(r'CHECK \[?(.*)',l)
    parts=re.split(r', (?=[A-Z])',m[1].rstrip(']')) if m else [re.sub(r'^.*?(FWD|REV) ','',l)]
    for q in parts:
        k=('CHECK ' if m else 'RUN ')+re.sub(r'-?[\d.]+','#',q)[:46 if m else 14]
        c[k]+=1; ex.setdefault(k,collections.OrderedDict()).setdefault(n,q[:150 if m else 330])
for k,v in c.most_common(): 
    print(v,k,'|',len(ex.get(k,[])),'trains:',' '.join(list(ex.get(k,{}))[:int(sys.argv[2]) if len(sys.argv)>2 else 12])); 
    for n,q in list(ex.get(k,{}).items())[:2]: print('      ',n,q)
