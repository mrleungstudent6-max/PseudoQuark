#!/usr/bin/env python3
"""Every feature and option named in the code must exist in features.txt."""
import glob, os, re, sys
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'); F = {}
for l in open(os.path.join(R, 'tools/features.txt'), encoding='utf-8'):
    p = l.rstrip('\n').split('|')
    if len(p) > 6 and not l.startswith('#'): F[p[1]] = {o.split('=')[0] for o in ''.join(p[7:8]).split(';') if o}
bad = 0
for f in glob.glob(os.path.join(R, 'src/**/*.java'), recursive=True):
    s = open(f, encoding='utf-8').read()
    for m in re.finditer(r'Features\.(on|opt|text|get)\("(\w+)"(?:, "(\w+)")?', s):
        if m[2] not in F or m[3] and m[3] not in F[m[2]]: print(os.path.relpath(f, R), m[0]); bad += 1
sys.exit(bad > 0)
