# Copie les assets de MalisisDoors 1.12.2 (Sources de reference/MalisisDoors-1.12) vers le projet 1.20.1.
# - textures/blocks -> textures/block, textures/items -> textures/item (atlas 1.20)
# - modeles OBJ -> assets/malisisdoors/obj/
# - sons .ogg, police digital-7
# Lancer : python -I tools/import_assets.py  (depuis le dossier du projet)
import os, shutil, sys

HERE = os.path.dirname(os.path.abspath(__file__))
PROJ = os.path.dirname(HERE)
SRC = os.path.join(PROJ, '..', '..', 'Sources de reference', 'MalisisDoors-1.12', 'src', 'main', 'resources', 'assets', 'malisisdoors')
DST = os.path.join(PROJ, 'src', 'main', 'resources', 'assets', 'malisisdoors')


def copytree(src, dst, exts):
    for root, _, files in os.walk(src):
        for f in files:
            if not f.lower().endswith(exts):
                continue
            rel = os.path.relpath(os.path.join(root, f), src)
            out = os.path.join(dst, rel)
            os.makedirs(os.path.dirname(out), exist_ok=True)
            shutil.copyfile(os.path.join(root, f), out)


copytree(os.path.join(SRC, 'textures', 'blocks'), os.path.join(DST, 'textures', 'block'), ('.png',))
copytree(os.path.join(SRC, 'textures', 'items'), os.path.join(DST, 'textures', 'item'), ('.png',))
copytree(os.path.join(SRC, 'textures', 'gui'), os.path.join(DST, 'textures', 'gui'), ('.png',))
copytree(os.path.join(SRC, 'models'), os.path.join(DST, 'obj'), ('.obj',))
copytree(os.path.join(SRC, 'sounds'), os.path.join(DST, 'sounds'), ('.ogg',))
os.makedirs(os.path.join(DST, 'font'), exist_ok=True)
shutil.copyfile(os.path.join(SRC, 'fonts', 'digital-7 (mono).ttf'), os.path.join(DST, 'font', 'digital7.ttf'))
print('ok')
