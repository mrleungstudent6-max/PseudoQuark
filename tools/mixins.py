#!/usr/bin/env python3
"""Refreshes the mixin lists in both mixin config files from the source tree."""
import glob, json, os
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src')
for cfg, d, key in (('main/resources/pseudoquark.mixins.json', 'main/java/io/github/pseudoquark/mixin', 'mixins'), ('client/resources/pseudoquark.client.mixins.json', 'client/java/io/github/pseudoquark/client/mixin', 'client')):
    f = os.path.join(R, cfg); j = json.load(open(f)); j[key] = sorted(os.path.basename(x)[:-5] for x in glob.glob(os.path.join(R, d, '*.java'))); json.dump(j, open(f, 'w'), indent=2)
