import json, os, urllib.request, subprocess
from PIL import Image, ImageDraw

R = "src/main/resources"
os.makedirs(R + "/assets/minecraft/font", exist_ok=True)
os.makedirs(R + "/assets/chatemoji/textures/font", exist_ok=True)

items = """gold_ingot gold_nugget raw_gold golden_apple golden_sword golden_pickaxe diamond emerald coal
iron_ingot raw_iron copper_ingot raw_copper redstone lapis_lazuli quartz netherite_ingot netherite_scrap
amethyst_shard brewing_stand cauldron""".split()

ores = "coal iron copper gold redstone emerald lapis diamond".split()
blocks = {"gold_block": "gold_block", "nether_gold_ore": "nether_gold_ore",
          "nether_quartz_ore": "nether_quartz_ore", "ancient_debris": "ancient_debris_side"}
for o in ores:
    blocks[o + "_ore"] = o + "_ore"
    blocks["deepslate_" + o + "_ore"] = "deepslate_" + o + "_ore"
for n in "crafting_table furnace blast_furnace smoker smithing_table fletching_table loom lectern".split():
    blocks[n] = n + "_front"
blocks.update(cartography_table="cartography_table_side3", grindstone="grindstone_side",
              stonecutter="stonecutter_side", enchanting_table="enchanting_table_top",
              composter="composter_side", barrel="barrel_side")

providers, codes, code = [], {}, 0xE000
def add(name, file):
    global code
    providers.append({"type": "bitmap", "file": file, "height": 8, "ascent": 7, "chars": [chr(code)]})
    codes[name] = chr(code)
    code += 1

for n in items: add(n, f"minecraft:item/{n}.png")
for n, t in blocks.items(): add(n, f"minecraft:block/{t}.png")

anvil = Image.new("RGBA", (16, 16))
d = ImageDraw.Draw(anvil)
for box in [(1,3,14,6), (5,7,10,8), (6,9,9,10), (3,11,12,13)]:
    d.rectangle(box, fill=(75,75,80,255))
d.line((1,3,14,3), fill=(140,140,148,255))
anvil.save(R + "/assets/chatemoji/textures/font/anvil.png")
add("anvil", "chatemoji:font/anvil.png")

# Discord-style emojis (Twemoji art, CC-BY 4.0; names from gemoji)
subprocess.run(["git","clone","--depth","1",
                "https://github.com/jdecked/twemoji","build-twemoji"], check=True)
data = json.load(urllib.request.urlopen(
    "https://raw.githubusercontent.com/github/gemoji/master/db/emoji.json"))

def find(seq):
    key = seq if "\u200d" in seq else seq.replace("\ufe0f", "")
    path = "build-twemoji/assets/72x72/" + "-".join(f"{ord(x):x}" for x in key) + ".png"
    return path if os.path.exists(path) else None

found, used = [], set()
def emoji(names, seq):
    global code
    path = find(seq)
    if not path: return
    c = seq.replace("\ufe0f", "")
    if len(c) != 1:  # combined emoji: needs its own private codepoint
        c = chr(code)
        code += 1
    for n in names:
        codes.setdefault(n, c)
    if c not in used:
        used.add(c)
        found.append((c, path))

PEOPLE = "\U0001F468\U0001F469\U0001F9D1"
for e in data:
    seq = e["emoji"]
    emoji(e["aliases"], seq)
    if not e.get("skin_tones"): continue
    for i in range(5):
        tone = chr(0x1F3FB + i)
        first = seq[0] + tone + seq[1:].lstrip("\ufe0f")
        parts = seq.split("\u200d")
        every = "\u200d".join(x[0] + tone + x[1:].lstrip("\ufe0f") if x[0] in PEOPLE else x
                              for x in parts)
        variant = every if len(parts) > 1 and find(every) else first
        emoji([f"{n}_tone{i+1}" for n in e["aliases"]], variant)

# Logos: each project's own GitHub profile picture, fetched at build time
import io
LOGOS = {"meteor": "MeteorDevelopment", "wurst": "Wurst-Imperium", "liquidbounce": "CCBlueX",
         "lunar": "LunarClient", "fabric": "FabricMC", "sodium": "CaffeineMC", "iris": "IrisShaders",
         "paper": "PaperMC", "neoforge": "neoforged", "modrinth": "modrinth"}
for name, org in LOGOS.items():
    try:
        raw = urllib.request.urlopen(f"https://github.com/{org}.png?size=64", timeout=30).read()
        img = Image.open(io.BytesIO(raw)).convert("RGBA").resize((64, 64), Image.LANCZOS)
    except Exception as ex:
        print("skipped logo", name, ex)
        continue
    img.save(R + f"/assets/chatemoji/textures/font/logo_{name}.png")
    add(name + "_logo", f"chatemoji:font/logo_{name}.png")

# Your own server emojis: put name.png files in the custom folder
if os.path.isdir("custom"):
    for file in sorted(os.listdir("custom")):
        if file.endswith(".png"):
            # own provider per file, so wide badges keep their shape
            img = Image.open("custom/" + file).convert("RGBA")
            img.save(R + "/assets/chatemoji/textures/font/custom_" + file.lower())
            add(file[:-4].lower(), "chatemoji:font/custom_" + file.lower())

COLS, S = 40, 32
rows = (len(found) + COLS - 1) // COLS
sheet = Image.new("RGBA", (COLS * S, rows * S))
for i, (c, path) in enumerate(found):
    img = Image.open(path).convert("RGBA").resize((S, S), Image.LANCZOS)
    sheet.paste(img, (i % COLS * S, i // COLS * S))
sheet.save(R + "/assets/chatemoji/textures/font/emoji.png")
chars = "".join(c for c, _ in found).ljust(rows * COLS, "\0")
providers.append({"type": "bitmap", "file": "chatemoji:font/emoji.png", "height": 8, "ascent": 7,
                  "chars": [chars[i:i+COLS] for i in range(0, len(chars), COLS)]})

# Bigger copies of every icon, on private codepoints in planes 15 and 16
sizes, extra = {}, []
for level, (height, ascent, base) in enumerate([(12, 9, 0xF0000), (24, 15, 0x100000), (100, 90, 0xF8000)]):
    n = 0
    for p in providers:
        rows_out = []
        for row in p["chars"]:
            out = ""
            for c in row:
                if c == "\0":
                    out += c
                    continue
                big = chr(base + n)
                n += 1
                sizes.setdefault(c, {})[level] = big
                out += big
            rows_out.append(out)
        extra.append(dict(p, height=height, ascent=ascent, chars=rows_out))
providers += extra
with open(R + "/chatemoji_sizes.tsv", "w", encoding="utf-8") as f:
    for c, v in sizes.items():
        f.write(f"{c}\t{v[0]}\t{v[1]}\t{v[2]}\n")

json.dump({"providers": providers}, open(R + "/assets/minecraft/font/default.json", "w"))
with open(R + "/chatemoji_codes.tsv", "w", encoding="utf-8") as f:
    for name, c in codes.items():
        f.write(f"{name}\t{c}\n")
