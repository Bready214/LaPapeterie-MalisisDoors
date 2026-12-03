# Genere les ressources JSON du mod (blockstates, modeles, recettes, tags, sons, langues).
# Relancer apres chaque ajout de bloc : python -I tools/gen_resources.py
import json, os

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(os.path.dirname(HERE), 'src', 'main', 'resources')
ASSETS = os.path.join(RES, 'assets', 'malisisdoors')
DATA = os.path.join(RES, 'data')
MOD = 'malisisdoors'


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


WOODS = ['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'bamboo', 'crimson', 'warped']
WOOD_FR = {'oak': 'chêne', 'spruce': 'sapin', 'birch': 'bouleau', 'jungle': 'acajou', 'acacia': 'acacia', 'dark_oak': 'chêne noir',
           'mangrove': 'palétuvier', 'cherry': 'cerisier', 'bamboo': 'bambou', 'crimson': 'carmin', 'warped': 'biscornu'}
COLORS = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan', 'purple', 'blue', 'brown',
          'green', 'red', 'black']
COLOR_EN = {c: c.replace('_', ' ').title() for c in COLORS}
COLOR_FR = {'white': 'blanc', 'orange': 'orange', 'magenta': 'magenta', 'light_blue': 'bleu clair', 'yellow': 'jaune', 'lime': 'vert clair',
            'pink': 'rose', 'gray': 'gris', 'light_gray': 'gris clair', 'cyan': 'cyan', 'purple': 'violet', 'blue': 'bleu',
            'brown': 'marron', 'green': 'vert', 'red': 'rouge', 'black': 'noir'}
BIG3 = ['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'iron', 'rusty']


def title(s):
    return s.replace('_', ' ').title()


# ---------------------------------------------------------------- blockstates + block models (particle only)
blocks = {}  # name -> particle texture


def mc(p):
    return 'minecraft:' + p


def md(p):
    return MOD + ':' + p


for w in WOODS:
    blocks[w + '_door'] = mc('block/%s_door_bottom' % w)
    blocks[w + '_trapdoor'] = mc('block/%s_trapdoor' % w)
    blocks[w + '_fence_gate'] = mc('block/%s_planks' % w)
blocks['iron_door'] = mc('block/iron_door_bottom')
blocks['iron_trapdoor'] = mc('block/iron_trapdoor')
blocks.update({
    'wood_sliding_door': md('block/sliding_door_wood_lower'),
    'iron_sliding_door': md('block/sliding_door_iron_lower'),
    'jail_door': md('block/jail_door_lower'),
    'laboratory_door': md('block/laboratory_door_lower'),
    'factory_door': md('block/factory_door_lower'),
    'shoji_door': md('block/shoji_door_lower'),
    'saloon_door': md('block/saloon_door'),
    'vertical_hatch': md('block/vertical_hatch'),
    'custom_door': mc('block/oak_planks'),
    'sliding_trapdoor': md('block/sliding_trapdoor'),
    'camo_fence_gate': md('block/camo_fencegate'),
    'garage_door': md('block/garage_door'),
    'carriage_door': md('block/carriage_door'),
    'medieval_door': md('block/medieval_door'),
    'rusty_hatch': md('block/rusty_hatch'),
    'rusty_ladder': md('block/rusty_hatch_handle'),
    'hitech_door': md('block/hitechdoor'),
    'forcefield': md('block/forcefield'),
    'multiblock_part': mc('block/iron_block'),
})
# portes réalistes 3D (modèle obj + texture générés par tools/gen_realistic_doors.js)
REALISTIC = ['entrance_door', 'interior_door', 'glass_door', 'metal_door', 'chalet_door']
for n in REALISTIC:
    blocks[n] = md('block/' + n)
for c in COLORS:
    tex = 'silver' if c == 'light_gray' else c
    blocks['curtain_' + c] = md('block/curtains/curtain_%s_lower' % tex)
for b in BIG3:
    blocks['big_door_%s_3x3' % b] = md('block/big_door_%s_3x3' % b)

for name, particle in blocks.items():
    write(os.path.join(ASSETS, 'blockstates', name + '.json'), {'variants': {'': {'model': md('block/' + name)}}})
    write(os.path.join(ASSETS, 'models', 'block', name + '.json'), {'textures': {'particle': particle}})

# door factory : real block model, rotated by facing
write(os.path.join(ASSETS, 'models', 'block', 'door_factory.json'), {
    'parent': 'minecraft:block/orientable',
    'textures': {'front': md('block/door_factory'), 'side': md('block/door_factory_side'), 'top': md('block/door_factory_side')}})
write(os.path.join(ASSETS, 'blockstates', 'door_factory.json'), {'variants': {
    'facing=north': {'model': md('block/door_factory')},
    'facing=east': {'model': md('block/door_factory'), 'y': 90},
    'facing=south': {'model': md('block/door_factory'), 'y': 180},
    'facing=west': {'model': md('block/door_factory'), 'y': 270}}})

# ---------------------------------------------------------------- item models
items = os.path.join(ASSETS, 'models', 'item')


def generated(name, layer):
    write(os.path.join(items, name + '.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': layer}})


for w in WOODS:
    write(os.path.join(items, w + '_door.json'), {'parent': mc('item/%s_door' % w)})
    write(os.path.join(items, w + '_trapdoor.json'), {'parent': mc('block/%s_trapdoor_bottom' % w)})
    write(os.path.join(items, w + '_fence_gate.json'), {'parent': mc('block/%s_fence_gate' % w)})
write(os.path.join(items, 'iron_door.json'), {'parent': mc('item/iron_door')})
write(os.path.join(items, 'iron_trapdoor.json'), {'parent': mc('block/iron_trapdoor_bottom')})

for n, tex in {'wood_sliding_door': 'sliding_door_wood', 'iron_sliding_door': 'sliding_door_iron', 'jail_door': 'jail_door',
               'laboratory_door': 'laboratory_door', 'factory_door': 'factory_door', 'shoji_door': 'shoji_door',
               'saloon_door': 'saloon_door', 'carriage_door': 'carriage_door_item', 'medieval_door': 'medieval_door_item',
               'rusty_hatch': 'rusty_hatch_item'}.items():
    generated(n, md('item/' + tex))
for n in REALISTIC:
    generated(n, md('item/' + n))
for c in COLORS:
    tex = 'silver' if c == 'light_gray' else c
    generated('curtain_' + c, md('item/curtains/curtain_' + tex))
for b in BIG3:
    generated('big_door_%s_3x3' % b, md('item/big_door_%s_3x3' % b))

write(os.path.join(items, 'sliding_trapdoor.json'),
      {'parent': mc('block/template_trapdoor_bottom'), 'textures': {'texture': md('block/sliding_trapdoor')}})
write(os.path.join(items, 'camo_fence_gate.json'),
      {'parent': mc('block/template_fence_gate'), 'textures': {'texture': md('block/camo_fencegate')}})
write(os.path.join(items, 'garage_door.json'), {'parent': mc('block/cube_column'),
                                                'textures': {'end': md('block/garage_door'), 'side': md('block/garage_door_top')}})
write(os.path.join(items, 'door_factory.json'), {'parent': md('block/door_factory')})
write(os.path.join(items, 'forcefield_controller.json'), {
    'parent': 'minecraft:item/generated', 'textures': {'layer0': md('item/forcefielditem')},
    'overrides': [{'predicate': {md('state'): 0.25}, 'model': md('item/forcefield_controller_yellow')},
                  {'predicate': {md('state'): 0.5}, 'model': md('item/forcefield_controller_red')},
                  {'predicate': {md('state'): 0.75}, 'model': md('item/forcefield_controller_green')}]})
for col in ['yellow', 'red', 'green']:
    generated('forcefield_controller_' + col, md('item/forcefielditem_' + col))

BUILTIN_DISPLAY = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]}}
for n, particle in {'custom_door': mc('block/oak_planks'), 'vertical_hatch': md('block/vertical_hatch'),
                    'hitech_door': md('block/hitechdoor'), 'rusty_ladder': md('block/rusty_hatch_handle'),
                    'rusty_handle': md('block/rusty_hatch_handle')}.items():
    write(os.path.join(items, n + '.json'), {'parent': 'builtin/entity', 'gui_light': 'side',
                                             'textures': {'particle': particle}, 'display': BUILTIN_DISPLAY})

# ---------------------------------------------------------------- sounds
sounds = {}
for name, file in {'slidingdooro': 'slidingdooro', 'jaildoor': 'jaildoor', 'space_door_open': 'space_door_open',
                   'space_door_close': 'space_door_close', 'shoji_door': 'shoji', 'rustyhatch_open': 'rustyhatch_open',
                   'rustyhatch_close': 'rustyhatch_close', 'carriage_opening': 'carriage_opening', 'carriage_closing': 'carriage_closing',
                   'carriage_closed': 'carriage_closed', 'rustydoor_opening': 'rustydoor_opening', 'rustydoor_closing': 'rustydoor_closing',
                   'rustydoor_closed': 'rustydoor_closed'}.items():
    sounds[name] = {'category': 'block', 'sounds': [md(file)]}
write(os.path.join(ASSETS, 'sounds.json'), sounds)

# ---------------------------------------------------------------- font (digicode)
write(os.path.join(ASSETS, 'font', 'digital.json'),
      {'providers': [{'type': 'ttf', 'file': md('digital7.ttf'), 'shift': [0, 0], 'size': 9.0, 'oversample': 3.0}]})

# ---------------------------------------------------------------- tags
TAGS = os.path.join(DATA, 'minecraft', 'tags', 'blocks')
wood_blocks = [md(w + s) for w in WOODS for s in ['_door', '_trapdoor', '_fence_gate']] + [
    md(n) for n in ['wood_sliding_door', 'shoji_door', 'saloon_door', 'custom_door', 'camo_fence_gate', 'garage_door', 'carriage_door',
                    'medieval_door', 'entrance_door', 'interior_door', 'chalet_door'] + ['curtain_' + c for c in COLORS] + ['big_door_%s_3x3' % b for b in BIG3[:6]]]
metal_blocks = [md(n) for n in ['iron_door', 'iron_trapdoor', 'iron_sliding_door', 'jail_door', 'laboratory_door', 'factory_door',
                                'vertical_hatch', 'sliding_trapdoor', 'rusty_hatch', 'rusty_ladder', 'hitech_door', 'door_factory',
                                'big_door_iron_3x3', 'big_door_rusty_3x3', 'glass_door', 'metal_door', 'doorbell']]
write(os.path.join(TAGS, 'mineable', 'axe.json'), {'replace': False, 'values': wood_blocks})
write(os.path.join(TAGS, 'mineable', 'pickaxe.json'), {'replace': False, 'values': metal_blocks})
write(os.path.join(TAGS, 'climbable.json'), {'replace': False, 'values': [md('rusty_ladder')]})
write(os.path.join(TAGS, 'wooden_doors.json'), {'replace': False, 'values': [md(w + '_door') for w in WOODS]})
write(os.path.join(TAGS, 'doors.json'), {'replace': False, 'values': [md('iron_door')]})
write(os.path.join(TAGS, 'wooden_trapdoors.json'), {'replace': False, 'values': [md(w + '_trapdoor') for w in WOODS]})
write(os.path.join(TAGS, 'trapdoors.json'), {'replace': False, 'values': [md('iron_trapdoor'), md('sliding_trapdoor')]})
write(os.path.join(TAGS, 'fence_gates.json'), {'replace': False, 'values': [md(w + '_fence_gate') for w in WOODS] + [md('camo_fence_gate')]})

# ---------------------------------------------------------------- recipes
REC = os.path.join(DATA, MOD, 'recipes')


def shaped(name, pattern, key, result, count=1):
    write(os.path.join(REC, name + '.json'), {'type': 'minecraft:crafting_shaped', 'pattern': pattern,
                                              'key': {k: ({'tag': v[1:]} if v.startswith('#') else {'item': v}) for k, v in key.items()},
                                              'result': {'item': result, 'count': count}})


for b in BIG3[:6]:
    shaped('big_door_%s_3x3' % b, ['AA', 'AA'], {'A': mc(b + '_door')}, md('big_door_%s_3x3' % b))
shaped('big_door_iron_3x3', ['AA', 'AA'], {'A': mc('iron_door')}, md('big_door_iron_3x3'))
write(os.path.join(REC, 'big_door_rusty_3x3.json'), {'type': 'minecraft:crafting_shapeless',
                                                     'ingredients': [{'item': md('big_door_iron_3x3')}, {'item': mc('water_bucket')}],
                                                     'result': {'item': md('big_door_rusty_3x3')}})
shaped('camo_fence_gate', ['ABC'], {'A': mc('acacia_fence_gate'), 'B': mc('jungle_fence_gate'), 'C': mc('birch_fence_gate')},
       md('camo_fence_gate'), 3)
write(os.path.join(REC, 'carriage_door.json'), {'type': md('big_door'), 'door': {'item': mc('oak_door')}, 'result': {'item': md('carriage_door')}})
write(os.path.join(REC, 'medieval_door.json'), {'type': md('big_door'), 'door': {'item': mc('spruce_door')}, 'result': {'item': md('medieval_door')}})
shaped('door_factory', ['ABA', 'C C', 'ADA'], {'A': mc('iron_ingot'), 'B': mc('iron_door'), 'C': mc('redstone'), 'D': mc('piston')},
       md('door_factory'))
shaped('factory_door', ['AA', 'BB', 'AA'], {'A': mc('gold_ingot'), 'B': mc('iron_ingot')}, md('factory_door'), 3)
shaped('forcefield_controller', ['ABA', 'CDC', 'AEA'], {'A': mc('diamond'), 'B': mc('obsidian'), 'C': mc('repeater'), 'D': mc('ender_eye'),
                                                       'E': mc('comparator')}, md('forcefield_controller'))
shaped('garage_door', ['ABA', 'AAA'], {'A': '#minecraft:planks', 'B': mc('glass')}, md('garage_door'))
shaped('hitech_door', ['ABA', 'ABA'], {'A': mc('gold_ingot'), 'B': md('iron_sliding_door')}, md('hitech_door'))
shaped('iron_sliding_door', ['AB', 'AB', 'AB'], {'A': mc('iron_ingot'), 'B': '#forge:glass/colorless'}, md('iron_sliding_door'), 3)
shaped('wood_sliding_door', ['AB', 'AB', 'AB'], {'A': '#minecraft:planks', 'B': '#forge:glass/colorless'}, md('wood_sliding_door'), 3)
shaped('jail_door', ['AA', 'AA', 'AA'], {'A': mc('iron_bars')}, md('jail_door'), 3)
shaped('laboratory_door', ['AA', 'BB', 'BB'], {'A': mc('gold_ingot'), 'B': mc('iron_ingot')}, md('laboratory_door'), 3)
shaped('rusty_handle', ['AAA', 'A  '], {'A': mc('iron_ingot')}, md('rusty_handle'))
shaped('rusty_hatch', ['A ', 'AB', 'A '], {'A': mc('iron_ingot'), 'B': md('rusty_handle')}, md('rusty_hatch'))
shaped('rusty_ladder', ['A A', 'AAA', 'A A'], {'A': mc('iron_ingot')}, md('rusty_ladder'), 2)
shaped('saloon_door', ['AA', 'BB', 'AA'], {'A': '#minecraft:planks', 'B': mc('stick')}, md('saloon_door'), 3)
shaped('shoji_door', ['AB', 'AB', 'AB'], {'A': '#minecraft:planks', 'B': mc('paper')}, md('shoji_door'), 3)
shaped('sliding_trapdoor', ['ABB', 'ABB'], {'A': mc('gold_ingot'), 'B': md('iron_sliding_door')}, md('sliding_trapdoor'))
shaped('vertical_hatch', ['AA ', 'AAA', 'AA '], {'A': mc('iron_ingot')}, md('vertical_hatch'))
shaped('entrance_door', ['AA', 'AB', 'AA'], {'A': '#minecraft:planks', 'B': mc('gold_nugget')}, md('entrance_door'), 2)
shaped('interior_door', ['AC', 'AB', 'AA'], {'A': '#minecraft:planks', 'B': mc('iron_nugget'), 'C': mc('white_dye')},
       md('interior_door'), 2)
shaped('glass_door', ['AB', 'AB', 'AC'], {'A': mc('iron_ingot'), 'B': '#forge:glass/colorless', 'C': mc('iron_nugget')},
       md('glass_door'), 2)
shaped('metal_door', ['AA', 'AB', 'AA'], {'A': mc('iron_ingot'), 'B': '#forge:glass_panes/colorless'}, md('metal_door'), 2)
shaped('chalet_door', ['AA', 'AB', 'AA'], {'A': mc('spruce_planks'), 'B': mc('iron_ingot')}, md('chalet_door'), 2)
for c in COLORS:
    shaped('curtain_' + c, ['AA', 'AA', 'AA'], {'A': mc(c + '_wool')}, md('curtain_' + c), 3)

# ---------------------------------------------------------------- lang
en = {'itemGroup.malisisdoors': "Malisis' Doors"}
fr = {'itemGroup.malisisdoors': "Malisis' Doors"}


def name(id_, e, f):
    en['block.malisisdoors.' + id_] = e
    fr['block.malisisdoors.' + id_] = f
    en['item.malisisdoors.' + id_] = e
    fr['item.malisisdoors.' + id_] = f


for w in WOODS:
    name(w + '_door', title(w) + ' Door', 'Porte en ' + WOOD_FR[w])
    name(w + '_trapdoor', title(w) + ' Trapdoor', 'Trappe en ' + WOOD_FR[w])
    name(w + '_fence_gate', title(w) + ' Fence Gate', 'Portillon en ' + WOOD_FR[w])
name('iron_door', 'Iron Door', 'Porte en fer')
name('iron_trapdoor', 'Iron Trapdoor', 'Trappe en fer')
for id_, e, f in [
    ('wood_sliding_door', 'Wooden Glass Door', 'Porte vitrée en bois'),
    ('iron_sliding_door', 'Iron Glass Door', 'Porte vitrée en fer'),
    ('jail_door', 'Jail Door', 'Porte de prison'),
    ('laboratory_door', 'Laboratory Door', 'Porte de laboratoire'),
    ('factory_door', 'Factory Door', "Porte d'usine"),
    ('shoji_door', 'Shoji Door', 'Porte shoji'),
    ('saloon_door', 'Saloon Door', 'Porte de saloon'),
    ('entrance_door', 'Front Door', "Porte d'entrée"),
    ('interior_door', 'Interior Door', 'Porte intérieure'),
    ('glass_door', 'Glass Shop Door', 'Porte vitrée'),
    ('metal_door', 'Building Door', "Porte d'immeuble"),
    ('chalet_door', 'Chalet Door', 'Porte de chalet'),
    ('vertical_hatch', 'Reinforced Door', 'Porte renforcée'),
    ('custom_door', 'Custom Door', 'Porte personnalisée'),
    ('sliding_trapdoor', 'Sliding Trapdoor', 'Trappe coulissante'),
    ('camo_fence_gate', 'Camo Fence Gate', 'Portillon camouflé'),
    ('garage_door', 'Garage Door', 'Porte de garage'),
    ('carriage_door', 'Carriage Door', 'Porte cochère'),
    ('medieval_door', 'Medieval Door', 'Porte médiévale'),
    ('rusty_hatch', 'Rusty Hatch', 'Trappe rouillée'),
    ('rusty_handle', 'Rusty Handle', 'Poignée rouillée'),
    ('rusty_ladder', 'Rusty Ladder', 'Échelle rouillée'),
    ('hitech_door', 'Hi-tech Door', 'Porte hi-tech'),
    ('forcefield', 'Forcefield', 'Champ de force'),
    ('forcefield_controller', 'Forcefield Controller', 'Contrôleur de champ de force'),
    ('multiblock_part', 'Door Part', 'Morceau de porte'),
    ('door_factory', 'Door Factory', 'Assembleur de portes')]:
    name(id_, e, f)
for c in COLORS:
    name('curtain_' + c, COLOR_EN[c] + ' Curtain', 'Rideau ' + COLOR_FR[c])
for b, e, f in [('oak', 'Oak', 'en chêne'), ('spruce', 'Spruce', 'en sapin'), ('birch', 'Birch', 'en bouleau'), ('jungle', 'Jungle', 'en acajou'),
                ('acacia', 'Acacia', 'en acacia'), ('dark_oak', 'Dark Oak', 'en chêne noir'), ('iron', 'Iron', 'en fer'),
                ('rusty', 'Rusty Iron', 'en fer rouillé')]:
    name('big_door_%s_3x3' % b, 'Large %s Double Doors' % e, 'Grande double porte %s' % f)

movements = {
    'rotating_door': ('Rotating', 'Tournante'), 'sliding_door': ('Sliding on the side', 'Coulissante sur le côté'),
    'sliding_up_door': ('Sliding up', 'Coulissante vers le haut'), 'sliding_split_door': ('Sliding up and down', 'Coulissante vers le haut et le bas'),
    'rotating_split_door': ('Rotating up and down', 'Tournante vers le haut et le bas'), 'vault_door': ('Vault', 'Coffre-fort'),
    'sliding_4ways': ('Sliding four ways', 'Coulissante des quatre côtés'), 'rotating_4ways': ('Rotating four ways', 'Tournante des quatre côtés'),
    'rotate_around': ('Rotating around', 'Circulaire'), 'rotate_slide': ('Rotating and sliding', 'Tournante et coulissante'),
    'rotate_place': ('Rotating and replacing', 'Tournante se replace'), 'vanishing_door': ('Vanishing', 'Disparaissante'),
    'spinning_door': ('Spinning', 'Tourbillonnante'), 'spinning_around_door': ('Vortex', 'Vortex'),
    'double_slide_left': ('Double sliding left', 'Coulissante double à gauche'), 'double_slide_right': ('Double sliding right', 'Coulissante double à droite'),
    'double_rotate_left': ('Double rotating left', 'Tournante double à gauche'), 'double_rotate_right': ('Double rotating right', 'Tournante double à droite'),
    'trap_door': ('Trapdoor', 'Trappe'), 'fence_gate': ('Fence gate', 'Portillon'), 'rusty_hatch': ('Rusty hatch', 'Trappe rouillée'),
    'curtain': ('Curtain', 'Rideau'), 'carriageDoor': ('Carriage door', 'Porte cochère'), 'sliding_trapdoor': ('Sliding trapdoor', 'Trappe coulissante'),
    'saloon_door': ('Saloon door', 'Porte de saloon'), 'vertical_hatch': ('Reinforced door', 'Porte renforcée'), 'door3x3': ('Large door', 'Grande porte')}
for k, (e, f) in movements.items():
    en['door_movement.' + k] = e
    fr['door_movement.' + k] = f

soundnames = {
    'silent_door': ('Silent', 'Silencieux'), 'vanilla_door': ('Wooden door', 'Porte en bois'), 'glass_door': ('Glass door', 'Porte vitrée'),
    'jail_door': ('Jail door', 'Porte de prison'), 'pneumatic_door': ('Pneumatic door', 'Porte pneumatique'), 'shoji_door': ('Shoji door', 'Porte shoji'),
    'carriage_door': ('Big door', 'Grande porte'), 'fence_gate': ('Fence gate', 'Portillon'), 'iron_door': ('Iron door', 'Porte en fer'),
    'iron_trapdoor': ('Iron trapdoor', 'Trappe en fer'), 'wooden_trapdoor': ('Wooden trapdoor', 'Trappe en bois'),
    'rustyDoor': ('Rusty door', 'Porte rouillée'), 'rusty_hatch': ('Rusty hatch', 'Trappe rouillée'),
    'cherry_door': ('Cherry door', 'Porte en cerisier'), 'bamboo_door': ('Bamboo door', 'Porte en bambou'),
    'nether_wood_door': ('Nether wood door', 'Porte en bois du Nether'), 'cherry_trapdoor': ('Cherry trapdoor', 'Trappe en cerisier'),
    'bamboo_trapdoor': ('Bamboo trapdoor', 'Trappe en bambou'), 'nether_wood_trapdoor': ('Nether wood trapdoor', 'Trappe en bois du Nether'),
    'cherry_fence_gate': ('Cherry fence gate', 'Portillon en cerisier'), 'bamboo_fence_gate': ('Bamboo fence gate', 'Portillon en bambou'),
    'nether_wood_fence_gate': ('Nether wood fence gate', 'Portillon en bois du Nether')}
for k, (e, f) in soundnames.items():
    en['gui.door_factory.door_sound.' + k] = e
    fr['gui.door_factory.door_sound.' + k] = f

gui = {
    'tab_properties': ('Properties', 'Propriétés'), 'tab_materials': ('Materials', 'Matériaux'), 'tab_digicode': ('Digicode', 'Digicode'),
    'rb_create': ('Create', 'Créer'), 'rb_edit': ('Modify', 'Modifier'), 'door_movement': ('Movement', 'Mouvement'),
    'door_open_time': ('Opening time', "Temps d'ouverture"), 'door_auto_close_time': ('Auto close delay', 'Délai de fermeture'),
    'proximity_detection': ('Player detection', 'Détection de joueur'), 'redstone_behavior': ('Redstone behavior', 'Comportement redstone'),
    'door_double_door': ('Double door', 'Double porte'), 'door_sound': ('Sound type', 'Type de son'),
    'redstone_behavior.STANDARD': ('Standard', 'Standard'), 'redstone_behavior.REDSTONE_ONLY': ('Redstone only', 'Redstone seulement'),
    'redstone_behavior.REDSTONE_LOCK': ('Redstone lock', 'Verrouillage redstone'), 'redstone_behavior.HAND_ONLY': ('Hand only', 'Manuellement seulement'),
    'frame_type': ('Frame type', 'Type de cadre'), 'top_material': ('Top block material', 'Matériau haut'),
    'bottom_material': ('Bottom block material', 'Matériau bas'), 'door_edit_slot': ('Door to modify', 'Porte à modifier'),
    'create_door': ('Create door', 'Créer la porte'), 'edit_door': ('Modify door', 'Modifier la porte'),
    'short_frame': ('Frame', 'Cadre'), 'short_top': ('Top', 'Haut'), 'short_bottom': ('Bottom', 'Bas'), 'short_door': ('Door', 'Porte')}
for k, (e, f) in gui.items():
    en['gui.door_factory.' + k] = e
    fr['gui.door_factory.' + k] = f
en['gui.malisisdoors.digicode'] = 'Digicode'
fr['gui.malisisdoors.digicode'] = 'Digicode'
en['tooltip.malisisdoors.digicode'] = 'Protected by a code'
fr['tooltip.malisisdoors.digicode'] = 'Protégée par un code'

# ---------------------------------------------------------------- door key and doorbell (textures : tools/gen_door_extras.js)
bell_face = lambda uv: {'uv': uv, 'texture': '#bell'}
write(os.path.join(ASSETS, 'models', 'block', 'doorbell.json'), {
    'parent': 'minecraft:block/block', 'textures': {'bell': md('block/doorbell'), 'particle': md('block/doorbell')}, 'elements': [
        {'from': [5.5, 4, 15], 'to': [10.5, 12, 16], 'faces': {'north': bell_face([0, 0, 5, 8]), 'east': bell_face([12, 0, 13, 8]),
                                                              'west': bell_face([13, 0, 14, 8]), 'up': bell_face([0, 8, 5, 9]),
                                                              'down': bell_face([0, 8, 5, 9])}},
        {'from': [7, 8, 14], 'to': [9, 10, 15], 'faces': {'north': bell_face([8, 0, 10, 2]), 'east': bell_face([8, 0, 9, 2]),
                                                          'west': bell_face([9, 0, 10, 2]), 'up': bell_face([8, 0, 10, 1]),
                                                          'down': bell_face([8, 1, 10, 2])}}]})
write(os.path.join(ASSETS, 'blockstates', 'doorbell.json'), {'variants': {
    'facing=north': {'model': md('block/doorbell')}, 'facing=east': {'model': md('block/doorbell'), 'y': 90},
    'facing=south': {'model': md('block/doorbell'), 'y': 180}, 'facing=west': {'model': md('block/doorbell'), 'y': 270}}})
generated('doorbell', md('item/doorbell'))
generated('door_key', md('item/door_key'))
for n, ing in [('door_key', ['iron_nugget', 'iron_nugget', 'gold_nugget']), ('doorbell', ['stone_button', 'redstone', 'gold_nugget'])]:
    write(os.path.join(REC, n + '.json'), {'type': 'minecraft:crafting_shapeless', 'ingredients': [{'item': mc(i)} for i in ing],
                                           'result': {'item': md(n)}})
extras = {
    "block.malisisdoors.doorbell": ("Doorbell", "Sonnette"),
    "item.malisisdoors.doorbell": ("Doorbell", "Sonnette"),
    "item.malisisdoors.door_key": ("Door Key", "Clé de porte"),
    "key.categories.malisisdoors": ("Malisis' Doors", "Malisis' Doors"),
    "key.malisisdoors.knock": ("Knock on a door", "Toquer à la porte"),
    "key.malisisdoors.lock": ("Lock / unlock a door (with its key)", "Verrouiller / déverrouiller la porte (avec sa clé)"),
    "tooltip.malisisdoors.key_blank": ("Blank: use it on a door to cut it", "Vierge : utilise-la sur une porte pour la tailler"),
    "tooltip.malisisdoors.key_door": ("Door at %s", "Porte en %s"),
    "tooltip.malisisdoors.key_use": ("Use it on the door to lock / unlock it", "Utilise-la sur la porte pour la verrouiller / déverrouiller"),
    "message.malisisdoors.locked": ("This door is locked", "Cette porte est verrouillée"),
    "message.malisisdoors.door_locked": ("Door locked", "Porte verrouillée"),
    "message.malisisdoors.door_unlocked": ("Door unlocked", "Porte déverrouillée"),
    "message.malisisdoors.key_cut": ("Key cut for this door", "Clé taillée pour cette porte"),
    "message.malisisdoors.key_copied": ("Copy of the key made", "Double de la clé fait"),
    "message.malisisdoors.already_keyed": ("This door already has a lock: you need its key to copy it", "Cette porte a déjà une serrure : il faut sa clé pour en faire un double"),
    "message.malisisdoors.wrong_key": ("This key doesn't fit this door", "Cette clé ne correspond pas à cette porte"),
    "message.malisisdoors.no_key": ("You don't have the key to this door", "Tu n'as pas la clé de cette porte"),
    "message.malisisdoors.no_lock": ("This door has no lock: use a blank key on it", "Cette porte n'a pas de serrure : utilise une clé vierge dessus"),
}
for k, (e, f) in extras.items():
    en[k] = e
    fr[k] = f

write(os.path.join(ASSETS, 'lang', 'en_us.json'), en)
write(os.path.join(ASSETS, 'lang', 'fr_fr.json'), fr)
print('blocks', len(blocks), 'lang', len(en))
