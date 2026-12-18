#!/usr/bin/env python3
"""Generuje paczkę tekstur KoloFortuny (modele 3D koła + bon).
Użycie:  python3 build_pack.py [katalog_wyjściowy]
Wymaga:  pip install pillow
"""
import json, math, os, random, sys, zipfile, hashlib
from PIL import Image, ImageDraw, ImageFont

OUT = sys.argv[1] if len(sys.argv) > 1 else "KoloFortuny-ResourcePack"
ROOT = os.path.join(OUT, "assets", "kolo")
TEX = os.path.join(ROOT, "textures", "item")
MOD = os.path.join(ROOT, "models", "item")
ITM = os.path.join(ROOT, "items")
for d in (TEX, MOD, ITM):
    os.makedirs(d, exist_ok=True)
rnd = random.Random(1337)


def clamp(v):
    return max(0, min(255, int(v)))


def shade(c, f):
    return (clamp(c[0] * f), clamp(c[1] * f), clamp(c[2] * f), 255)


def save(im, name):
    im.save(os.path.join(TEX, name + ".png"))


def font(sz):
    for p in ("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
              "/usr/share/fonts/dejavu/DejaVuSans-Bold.ttf",
              "DejaVuSans-Bold.ttf", "arialbd.ttf"):
        try:
            return ImageFont.truetype(p, sz)
        except Exception:
            pass
    return ImageFont.load_default()


# ---------------------------------------------------------------- tekstury
def tex_gold():
    im = Image.new("RGBA", (32, 32)); px = im.load()
    for y in range(32):
        for x in range(32):
            off = ((y // 8) % 2) * 8
            edge = (y % 8 == 0) or ((x + off) % 16 == 0)
            f = 0.70 if edge else 1.0 + rnd.uniform(-.06, .06)
            if y % 8 == 1 and not edge:
                f *= 1.15
            px[x, y] = shade((226, 172, 48), f)
    save(im, "gold")


def tex_wood():
    im = Image.new("RGBA", (32, 32)); px = im.load()
    for y in range(32):
        for x in range(32):
            plank = x // 8
            f = 0.62 if x % 8 == 0 else 1.0 + 0.12 * math.sin(y * 0.9 + plank * 2.1) + rnd.uniform(-.05, .05)
            px[x, y] = shade((96, 56, 32), f)
    save(im, "wood")


def tex_gem():
    im = Image.new("RGBA", (16, 16), (40, 200, 230, 255)); d = ImageDraw.Draw(im)
    d.polygon([(0, 0), (15, 0), (8, 8)], fill=(190, 250, 255, 255))
    d.polygon([(0, 15), (15, 15), (8, 8)], fill=(20, 110, 170, 255))
    d.polygon([(0, 0), (0, 15), (8, 8)], fill=(70, 175, 220, 255))
    d.polygon([(15, 0), (15, 15), (8, 8)], fill=(30, 140, 200, 255))
    d.rectangle([0, 0, 15, 15], outline=(10, 60, 100, 255))
    save(im, "gem")


GOLD = (236, 184, 52)
SECTORS = [(222, 150, 24), (196, 38, 62), (24, 148, 96), (44, 92, 210),
           (138, 58, 196), (44, 92, 210), (24, 148, 96), (196, 38, 62)]  # symetryczne względem pionu


def tex_disc():
    S = 256; R = 127; c = S / 2 - 0.5
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0)); px = im.load()
    sp = random.Random(5)
    for y in range(S):
        for x in range(S):
            dx = x - c; dy = c - y; r = math.hypot(dx, dy)
            if r > R:
                continue
            ang = math.atan2(dx, dy) % (2 * math.pi)
            i = int((ang + math.pi / 8) // (math.pi / 4)) % 8
            f = 0.62 + 0.38 * (r / R) ** 0.7
            col = shade(SECTORS[i], f)
            if sp.random() < 0.004:
                col = (255, 255, 255, 255)
            a_in = (ang + math.pi / 8) % (math.pi / 4)
            bd = min(a_in, math.pi / 4 - a_in)
            if r * math.sin(bd) < 1.8:
                col = shade(GOLD, 0.95)
            if r > R - 7:
                col = shade(GOLD, 0.8 + 0.3 * math.sin((r - (R - 7)) / 7 * math.pi))
            if r < 20:
                col = shade((120, 80, 20), 1.0)
            px[x, y] = col
    d = ImageDraw.Draw(im)
    for i in range(8):
        a = i * math.pi / 4
        mx = c + 77 * math.sin(a); my = c - 77 * math.cos(a)
        d.ellipse([mx - 31, my - 31, mx + 31, my + 31], fill=shade(GOLD, 0.7))
        d.ellipse([mx - 28, my - 28, mx + 28, my + 28], fill=shade(GOLD, 1.05))
        d.ellipse([mx - 24, my - 24, mx + 24, my + 24], fill=(244, 234, 210, 255))
        d.ellipse([mx - 24, my - 24, mx + 24, my + 24], outline=(190, 170, 130, 255))
    save(im, "disc")
    return im


def tex_ring():
    S = 256; c = S / 2 - 0.5
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0)); px = im.load()
    r0, r1 = 106, 127
    for y in range(S):
        for x in range(S):
            r = math.hypot(x - c, y - c)
            if r0 <= r <= r1:
                t = (r - r0) / (r1 - r0)
                f = 0.65 + 0.45 * math.sin(math.pi * t)
                if r < r0 + 2 or r > r1 - 2:
                    f = 0.55
                px[x, y] = shade(GOLD, f)
    d = ImageDraw.Draw(im)
    for i in range(24):
        a = i * 2 * math.pi / 24
        bx = c + 116.5 * math.sin(a); by = c - 116.5 * math.cos(a)
        col = (255, 244, 170, 255) if i % 2 == 0 else (255, 110, 70, 255)
        d.ellipse([bx - 7, by - 7, bx + 7, by + 7], fill=(60, 35, 10, 255))
        d.ellipse([bx - 5.5, by - 5.5, bx + 5.5, by + 5.5], fill=col)
        d.ellipse([bx - 3, by - 4, bx - 0.5, by - 1.5], fill=(255, 255, 255, 255))
    save(im, "ring")


def tex_hub():
    S = 64; c = S / 2 - 0.5
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.ellipse([1, 1, 62, 62], fill=(70, 45, 10, 255))
    d.ellipse([4, 4, 59, 59], fill=shade(GOLD, 1.0))
    d.ellipse([10, 10, 53, 53], fill=shade(GOLD, 0.7))
    d.ellipse([15, 15, 48, 48], fill=(200, 30, 45, 255))
    d.ellipse([20, 19, 29, 28], fill=(255, 190, 190, 255))
    save(im, "hub")


def tex_pointer():
    S = 64
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon([(2, 2), (61, 2), (32, 62)], fill=(70, 45, 10, 255))
    d.polygon([(6, 5), (57, 5), (32, 55)], fill=shade(GOLD, 1.0))
    d.polygon([(13, 9), (50, 9), (32, 45)], fill=(205, 30, 45, 255))
    d.polygon([(16, 11), (30, 11), (26, 24)], fill=(255, 150, 150, 255))
    save(im, "pointer")


def tex_bon():
    S = 32
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rounded_rectangle([1, 6, 30, 25], radius=3, fill=(70, 45, 10, 255))
    d.rounded_rectangle([2, 7, 29, 24], radius=3, fill=shade(GOLD, 1.0))
    d.rounded_rectangle([4, 9, 27, 22], radius=2, fill=(150, 25, 40, 255))
    for yy in (6, 25):
        d.ellipse([14, yy - 2, 17, yy + 1], fill=(0, 0, 0, 0))
    f = font(10); d.fontmode = "1"
    bb = d.textbbox((0, 0), "BON", font=f)
    d.text(((S - (bb[2] - bb[0])) / 2 - bb[0], 15 - (bb[3] - bb[1]) / 2 - bb[1]), "BON", font=f, fill=(255, 220, 110, 255))
    save(im, "bon")


# ---------------------------------------------------------------- modele
def uvs(f, t, face):
    w = t[0] - f[0]; h = t[1] - f[1]; dd = t[2] - f[2]
    if face in ("north", "south"):
        u, v = w, h
    elif face in ("east", "west"):
        u, v = dd, h
    else:
        u, v = w, dd
    return [0, 0, round(min(16, u), 3), round(min(16, v), 3)]


def cube(f, t, tex):
    faces = {fc: {"uv": uvs(f, t, fc), "texture": "#" + tex}
             for fc in ("north", "south", "east", "west", "up", "down")}
    return {"from": f, "to": t, "faces": faces}


def flat(f, t, tex, edge="gold"):
    faces = {fc: {"uv": [0, 0, 16, 16], "texture": "#" + tex} for fc in ("north", "south")}
    for fc in ("east", "west", "up", "down"):
        faces[fc] = {"uv": uvs(f, t, fc), "texture": "#" + edge}
    return {"from": f, "to": t, "faces": faces}


def write_model(name, textures, elements):
    tex = {k: "kolo:item/" + v for k, v in textures.items()}
    tex["particle"] = next(iter(tex.values()))
    with open(os.path.join(MOD, name + ".json"), "w", encoding="utf-8") as fh:
        json.dump({"textures": tex, "elements": elements}, fh, indent=1)
    with open(os.path.join(ITM, name + ".json"), "w", encoding="utf-8") as fh:
        json.dump({"model": {"type": "minecraft:model", "model": "kolo:item/" + name}}, fh)


def models():
    # Stojak: postument, słupki z zakończeniami, rama z lampkami, piasta i wskaźnik.
    # Wszystko jest symetryczne przód/tył, więc wygląda dobrze z obu stron.
    E = [
        cube([-2, 0, 2], [18, 1.5, 14], "wood"),
        cube([0, 1.5, 3.5], [16, 3, 12.5], "gold"),
        cube([-1, 3, 6.5], [1, 12, 9.5], "wood"),
        cube([15, 3, 6.5], [17, 12, 9.5], "wood"),
        cube([-1.5, 12, 6], [1.5, 13.5, 10], "gold"),
        cube([14.5, 12, 6], [17.5, 13.5, 10], "gold"),
        cube([-0.6, 13.5, 7.4], [0.6, 14.7, 8.6], "gem"),
        cube([15.4, 13.5, 7.4], [16.6, 14.7, 8.6], "gem"),
        cube([7, 9, 4.5], [9, 11, 7.2], "gold"),
        flat([0.5, 2.5, 7.2], [15.5, 17.5, 8.8], "ring"),
        flat([6.2, 8.2, 7.4], [9.8, 11.8, 8.7], "hub"),
        flat([6, 15, 7.0], [10, 19, 9.0], "pointer"),
    ]
    write_model("wheel_stand", {"gold": "gold", "wood": "wood", "gem": "gem",
                                "ring": "ring", "hub": "hub", "pointer": "pointer"}, E)
    write_model("wheel_disc", {"disc": "disc", "gold": "gold"},
                [flat([0, 0, 7.7], [16, 16, 8.3], "disc")])
    with open(os.path.join(MOD, "bon.json"), "w", encoding="utf-8") as fh:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "kolo:item/bon"}}, fh)
    with open(os.path.join(ITM, "bon.json"), "w", encoding="utf-8") as fh:
        json.dump({"model": {"type": "minecraft:model", "model": "kolo:item/bon"}}, fh)


def meta(disc_img):
    with open(os.path.join(OUT, "pack.mcmeta"), "w", encoding="utf-8") as fh:
        json.dump({"pack": {
            "pack_format": 46,
            "supported_formats": {"min_inclusive": 46, "max_inclusive": 999},
            "min_format": 46, "max_format": 999,
            "description": "§6Koło Fortuny §7- modele 3D"}}, fh, ensure_ascii=False, indent=1)
    disc_img.resize((64, 64), Image.NEAREST).save(os.path.join(OUT, "pack.png"))


def zip_pack():
    zp = OUT.rstrip("/\\") + ".zip"
    with zipfile.ZipFile(zp, "w", zipfile.ZIP_DEFLATED) as z:
        for base, _, files in os.walk(OUT):
            for fn in files:
                full = os.path.join(base, fn)
                z.write(full, os.path.relpath(full, OUT))
    sha = hashlib.sha1(open(zp, "rb").read()).hexdigest()
    print("ZIP:", zp)
    print("SHA1:", sha)


if __name__ == "__main__":
    tex_gold(); tex_wood(); tex_gem(); tex_ring(); tex_hub(); tex_pointer(); tex_bon()
    disc = tex_disc()
    models()
    meta(disc)
    zip_pack()
