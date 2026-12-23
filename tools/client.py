# Client-only assets: tinted frames, coloured glints, camera filters, bucket overlays. All drawn here from scratch.
for k in ('', '_map'):
    m = vj(f'assets/minecraft/models/block/template_item_frame{k}.json')
    for e_ in m['elements']:
        for f_ in e_['faces'].values():
            if f_['texture'] == '#wood': f_['tintindex'] = 0
    m['textures'] = {'particle': P('block/tinted_frame'), 'wood': P('block/tinted_frame'), 'back': 'minecraft:block/item_frame'}
    w(A+f'models/block/tinted_item_frame{k}.json', m)
r = rng('tinted_frame'); save('tinted_frame', alpha(np.clip(np.array([225.]*3) + r.normal(0, 12, (16, 16, 1)) - (np.arange(16)[:, None, None] % 4 == 3)*25, 0, 255) * np.ones((1, 1, 3)), np.ones((16, 16), bool)), 'block')
def raw(path, a):
    p = os.path.join(ROOT, A+'textures/'+path); os.makedirs(os.path.dirname(p), exist_ok=True); Image.fromarray(a.astype(np.uint8), 'RGBA').save(p)
DYES = dict(white='f9fffe', orange='f9801d', magenta='c74ebd', light_blue='3ab3da', yellow='fed83d', lime='80c71f', pink='f38baa', gray='474f52', light_gray='9d9d97', cyan='169c9c', purple='8932b8', blue='3c44aa', brown='835432', green='5e7c16', red='b02e26', black='1d1d21')
yy, xx = np.mgrid[0:64, 0:64] / 64 * 2*np.pi
streak = np.clip((np.sin(xx+yy) + .6*np.sin(2*xx-yy+1) + .5*np.sin(3*yy+xx+2) + .3*np.sin(5*xx+3*yy)) / 2.4, 0, 1) ** 1.3
for part, lo, hi in (('', .5, 1.), ('armor_', .03, .5)):  # worn armour is lit by a much weaker sheen than items
    level = lo + (hi-lo)*streak
    for k, c in DYES.items():
        c = np.maximum(hexc(c), 26); c = c*(90 if k == 'black' else 150 if k == 'gray' else 255)/max(c)
        raw(f'misc/glint_{part}{k}.png', np.dstack([level*v for v in c] + [np.full((64, 64), 255)]))
    raw(f'misc/glint_{part}rainbow.png', np.dstack([level*(127+127*np.sin(xx+yy+p)) for p in (0, 2.1, 4.2)] + [np.full((64, 64), 255)]))
for k in [*DYES, 'rainbow', *('armor_'+d for d in DYES), 'armor_rainbow']: w(A+f'textures/misc/glint_{k}.png.mcmeta', {'texture': {'blur': True}})
# arrow in vanilla's arrow layout: shaft with a glowing head
a = np.zeros((32, 32, 4)); a[2, 0:12] = [120, 86, 50, 255]; a[2, 11:14] = [255, 214, 90, 255]; a[1:4, 13:16] = [255, 150, 40, 255]; a[0, 0:4] = a[4, 0:4] = [226, 226, 226, 255]; a[1, 0:3] = a[3, 0:3] = [200, 200, 200, 255]
a[5:10, 0:5] = [226, 226, 226, 255]; a[7, 2] = [120, 86, 50, 255]; raw('entity/torch_arrow.png', a)
SCREEN = 'minecraft:core/'+next(s for s in ('screentriangle', 'screenquad') if os.path.exists(os.path.join(V, f'assets/minecraft/shaders/core/{s}.vsh')))
LAYOUT = 'layout(location' in open(os.path.join(V, 'assets/minecraft/shaders/core/screenquad.vsh' if SCREEN.endswith('quad') else 'assets/minecraft/shaders/core/screentriangle.vsh')).read()
FILTERS = dict(mono=((.30, .59, .11), (.30, .59, .11), (.30, .59, .11)), sepia=((.393, .769, .189), (.349, .686, .168), (.272, .534, .131)), warm=((1.08, .05, 0), (0, 1, 0), (0, 0, .82)), cold=((.85, 0, 0), (0, 1, .02), (0, .08, 1.12)), vivid=((1.35, -.2, -.1), (-.1, 1.3, -.15), (-.1, -.2, 1.35)), faded=((.75, .15, .08), (.1, .75, .1), (.1, .15, .7)))
for k, m in FILTERS.items():
    w(A+f'post_effect/camera_{k}.json', {'targets': {'swap': {}}, 'passes': [
        {'vertex_shader': SCREEN, 'fragment_shader': f'{NS}:post/camera', 'inputs': [{'sampler_name': 'In', 'target': 'minecraft:main'}], 'output': 'swap', 'uniforms': {'CameraConfig': [{'name': n_, 'type': 'vec3', 'value': list(v)} for n_, v in zip(('RedMatrix', 'GreenMatrix', 'BlueMatrix'), m)]}},
        {'vertex_shader': SCREEN, 'fragment_shader': f'{NS}:post/camera', 'inputs': [{'sampler_name': 'In', 'target': 'swap'}], 'output': 'minecraft:main', 'uniforms': {'CameraConfig': [{'name': n_, 'type': 'vec3', 'value': v} for n_, v in zip(('RedMatrix', 'GreenMatrix', 'BlueMatrix'), ([1., 0., 0.], [0., 1., 0.], [0., 0., 1.]))]}}]})
p = os.path.join(ROOT, A+'shaders/post/camera.fsh'); os.makedirs(os.path.dirname(p), exist_ok=True)
_glsl = '''#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;

layout(std140) uniform CameraConfig {
    vec3 RedMatrix;
    vec3 GreenMatrix;
    vec3 BlueMatrix;
};

layout(location = 0) out vec4 fragColor;

void main() {
    vec3 c = texture(InSampler, texCoord).rgb;
    fragColor = vec4(clamp(vec3(dot(c, RedMatrix), dot(c, GreenMatrix), dot(c, BlueMatrix)), 0.0, 1.0), 1.0);
}
'''
open(p, 'w').write(_glsl if LAYOUT else _glsl.replace('#extension GL_ARB_separate_shader_objects : require\n', '').replace('layout(location = 0) ', ''))
# buckets: a small fish or axolotl peeks out of the vanilla bucket, coloured like the one inside
def cond_item(i, on): w(f'assets/minecraft/items/{i}.json', {'model': {'type': 'minecraft:condition', 'property': f'{NS}:feature', 'feature': 'buckets_show_inhabitants', 'on_true': on, 'on_false': {'type': 'minecraft:model', 'model': f'minecraft:item/{i}'}}})
sprite(['', '', '   ##   ###', '   ### #####', '    #########', '   ### #####', '   ##   ###'], {'#': 'ffffff'}, 'bucket_fish_body')
sprite(['', '', '    #   # #', '     # # # #', '    # # # #', '     # # # #', '    #   # #'], {'#': 'ffffff'}, 'bucket_fish_pattern')
w(A+'models/item/tropical_fish_bucket.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'minecraft:item/bucket', 'layer1': P('item/bucket_fish_body'), 'layer2': P('item/bucket_fish_pattern')}})
cond_item('tropical_fish_bucket', {'type': 'minecraft:model', 'model': P('item/tropical_fish_bucket'), 'tints': [{'type': 'minecraft:constant', 'value': -1}, {'type': f'{NS}:fish', 'pattern': False}, {'type': f'{NS}:fish', 'pattern': True}]})
cases = []
for k, c, g in (('lucy', 'f7c1d8', 'd4508f'), ('wild', '7a5a44', '4a3426'), ('gold', 'f2c53a', 'c98a1e'), ('cyan', 'e4f3f7', '3a9fc4'), ('blue', '6a72d8', 'e08a3a')):
    sprite(['', '  g        g', '  gg#####gg', '   #######', '  g#e###e#g', '  g#######g', '    #####'], {'#': c, 'g': g, 'e': '202020'}, 'bucket_axolotl_'+k)
    w(A+f'models/item/axolotl_bucket_{k}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'minecraft:item/bucket', 'layer1': P('item/bucket_axolotl_'+k)}}); cases.append({'when': k, 'model': {'type': 'minecraft:model', 'model': P(f'item/axolotl_bucket_{k}')}})
cond_item('axolotl_bucket', {'type': 'minecraft:select', 'property': 'minecraft:component', 'component': 'minecraft:axolotl/variant', 'cases': cases, 'fallback': cases[0]['model']})
