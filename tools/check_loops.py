#!/usr/bin/env python3
"""Looks for item gains: recipe A -> n B followed by B -> m A. Usage: check_loops.py <extracted vanilla jar>"""
import json,glob,os,collections,sys
ROOT=os.path.join(os.path.dirname(os.path.abspath(__file__)),'..'); S=sys.argv[1]
R=[]
def tag(t,seen=()):
    ns,p=t.split(':'); out=set()
    for b in (ROOT+'/src/main/generated/data',ROOT+'/src/main/resources/data',S+'/data'):
        f=f'{b}/{ns}/tags/items/{p}.json'
        if os.path.exists(f):
            for v in json.load(open(f))['values']:
                v=v if isinstance(v,str) else v['id']; out|=tag(v[1:]) if v[0]=='#' else {v}
    return out
def ing(i):
    if isinstance(i,list): return set().union(*map(ing,i))
    if isinstance(i,dict): return tag(i['tag']) if 'tag' in i else ing(i['item']) if 'item' in i else set()
    return {i if ':' in i else 'minecraft:'+i}
for b in (ROOT+'/src/main/generated/data/*/recipes',ROOT+'/src/main/resources/data/*/recipes',S+'/data/minecraft/recipes'):
    for f in glob.glob(b+'/**/*.json',recursive=True):
        j=json.load(open(f)); t=j.get('type','').split(':')[-1]
        if 'shaped' in t: L=[j['key'][c] for r in j['pattern'] for c in r if c!=' ']
        elif 'shapeless' in t: L=j['ingredients']
        elif t in('stonecutting','smelting','blasting','smoking','campfire_cooking'): L=[j['ingredient']]
        else: continue
        r=j['result']; r={**r,'id':r['item']} if isinstance(r,dict) else {'id':r,'count':j.get('count',1)}
        R.append((os.path.basename(f),[frozenset(ing(i)) for i in L],r['id'],r.get('count',1)))
print(len(R),'recipes')
# A items -> n B, then k B -> m A : profit when n/k*m > number of A consumed
by=collections.defaultdict(list)
for r in R:
    if len(set(r[1]))==1:
        for i in r[1][0]: by[i].append(r)
bad=0
for n,L,o,c in R:
    for n2,L2,o2,c2 in by.get(o,()):
        used=sum(o2 in i for i in L)
        if used and c/len(L2)*c2>used+1e-9: bad+=1; print('GAIN',n,'x',n2,o2,used,'->',c/len(L2)*c2)
print('gains',bad)
sys.exit(bad>0)
