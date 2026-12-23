"""Generate 1.2 first-hour assets: unique E/D dungeon rooms, prop textures, village guild hall.

Run from the repo root: python3 tools/gen_first_hour_assets.py
"""
import gzip
import io
import json
import os
import random
import struct
import zlib

ROOT = os.path.join(os.path.dirname(__file__), "..")
RES = os.path.join(ROOT, "src", "main", "resources")
DATA = os.path.join(RES, "data", "khaosnexus")
ASSETS = os.path.join(RES, "assets", "khaosnexus")
TPL = os.path.join(DATA, "structure", "dungeon")
POOL = os.path.join(DATA, "worldgen", "template_pool", "dungeon")


# --- PNG writer ---------------------------------------------------------------------------
def write_png(path, pixels):
    h = len(pixels)
    w = len(pixels[0])

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    raw = b"".join(b"\x00" + bytes(c for px in row for c in px) for row in pixels)
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)


def fill_tex(w, h, color):
    return [[color for _ in range(w)] for _ in range(h)]


def put(px, x, y, color):
    if 0 <= y < len(px) and 0 <= x < len(px[0]):
        px[y][x] = color


def rect(px, x0, y0, x1, y1, color):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(px, x, y, color)


def noise_fill(px, base, alt, seed, chance=0.18):
    r = random.Random(seed)
    for y in range(len(px)):
        for x in range(len(px[0])):
            px[y][x] = alt if r.random() < chance else base


def textures():
    # Raid altar: dark stone with a crimson bowl, gold rim. No occult marks.
    altar = fill_tex(16, 16, (48, 42, 46, 255))
    noise_fill(altar, (48, 42, 46, 255), (62, 54, 58, 255), 11)
    rect(altar, 2, 2, 13, 13, (92, 28, 32, 255))
    rect(altar, 4, 4, 11, 11, (168, 42, 38, 255))
    rect(altar, 6, 6, 9, 9, (232, 168, 64, 255))
    write_png(os.path.join(ASSETS, "textures", "block", "raid_altar.png"), altar)

    altar_top = fill_tex(16, 16, (56, 48, 50, 255))
    rect(altar_top, 1, 1, 14, 14, (120, 32, 36, 255))
    rect(altar_top, 3, 3, 12, 12, (196, 54, 42, 255))
    rect(altar_top, 6, 6, 9, 9, (244, 196, 86, 255))
    write_png(os.path.join(ASSETS, "textures", "block", "raid_altar_top.png"), altar_top)

    # Personal loot chest: oak body, brass bands, hunter-gold latch.
    chest = fill_tex(16, 16, (122, 82, 42, 255))
    noise_fill(chest, (122, 82, 42, 255), (104, 68, 34, 255), 21, 0.22)
    rect(chest, 0, 0, 15, 1, (168, 132, 58, 255))
    rect(chest, 0, 14, 15, 15, (168, 132, 58, 255))
    rect(chest, 0, 7, 15, 8, (168, 132, 58, 255))
    rect(chest, 7, 6, 8, 10, (220, 184, 72, 255))
    write_png(os.path.join(ASSETS, "textures", "block", "personal_loot.png"), chest)

    chest_top = fill_tex(16, 16, (138, 94, 48, 255))
    rect(chest_top, 0, 0, 15, 15, (138, 94, 48, 255))
    rect(chest_top, 1, 1, 14, 14, (156, 108, 54, 255))
    rect(chest_top, 0, 7, 15, 8, (176, 138, 62, 255))
    write_png(os.path.join(ASSETS, "textures", "block", "personal_loot_top.png"), chest_top)

    # Spire Gate: deep blue stone, silver frame, cyan core.
    gate = fill_tex(16, 16, (28, 42, 78, 255))
    noise_fill(gate, (28, 42, 78, 255), (36, 54, 96, 255), 31)
    rect(gate, 0, 0, 15, 0, (186, 198, 214, 255))
    rect(gate, 0, 15, 15, 15, (186, 198, 214, 255))
    rect(gate, 0, 0, 0, 15, (186, 198, 214, 255))
    rect(gate, 15, 0, 15, 15, (186, 198, 214, 255))
    rect(gate, 5, 3, 10, 12, (64, 196, 214, 255))
    rect(gate, 6, 4, 9, 11, (168, 236, 244, 255))
    write_png(os.path.join(ASSETS, "textures", "block", "spire_gate.png"), gate)

    gate_top = fill_tex(16, 16, (24, 36, 68, 255))
    rect(gate_top, 2, 2, 13, 13, (48, 92, 140, 255))
    rect(gate_top, 5, 5, 10, 10, (96, 214, 226, 255))
    write_png(os.path.join(ASSETS, "textures", "block", "spire_gate_top.png"), gate_top)

    portal = fill_tex(16, 16, (18, 28, 52, 180))
    rect(portal, 2, 1, 13, 14, (42, 168, 196, 200))
    rect(portal, 4, 3, 11, 12, (120, 226, 236, 220))
    write_png(os.path.join(ASSETS, "textures", "block", "spire_portal.png"), portal)


# --- NBT writer (same format as gen_dungeon_pieces.py) ------------------------------------
class L(list):
    def __init__(self, tag, items):
        super().__init__(items)
        self.tag = tag


def _w(out, tag, v):
    if tag == "c":
        for k, (t, x) in v.items():
            out.write(bytes([TAGS[t]]))
            _s(out, k)
            _w(out, t, x)
        out.write(b"\0")
    elif tag == "l":
        out.write(bytes([TAGS[v.tag]]))
        out.write(struct.pack(">i", len(v)))
        for x in v:
            _w(out, v.tag, x)
    elif tag == "i":
        out.write(struct.pack(">i", v))
    elif tag == "s":
        _s(out, v)
    elif tag == "b":
        out.write(struct.pack(">b", v))


def _s(out, s):
    b = s.encode()
    out.write(struct.pack(">H", len(b)))
    out.write(b)


TAGS = {"b": 1, "i": 3, "s": 8, "l": 9, "c": 10}


def comp(**kw):
    return kw


FACING = {"n": "north", "s": "south", "w": "west", "e": "east"}


class Piece:
    def __init__(self, name, w, h, d, seed):
        self.name, self.w, self.h, self.d = name, w, h, d
        self.b = {}
        self.nbt = {}
        self.r = random.Random(seed)

    def set(self, x, y, z, state, nbt=None):
        if 0 <= x < self.w and 0 <= y < self.h and 0 <= z < self.d:
            self.b[(x, y, z)] = state
            if nbt:
                self.nbt[(x, y, z)] = nbt
            else:
                self.nbt.pop((x, y, z), None)

    def fill(self, x0, y0, z0, x1, y1, z1, state):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    self.set(x, y, z, state() if callable(state) else state)

    def save(self):
        palette, idx, blocks = [], {}, []
        for pos in sorted(self.b):
            st = self.b[pos]
            if st not in idx:
                idx[st] = len(palette)
                name, _, props = st.partition("[")
                entry = {"Name": ("s", name)}
                if props:
                    entry["Properties"] = ("c", {k: ("s", v) for k, v in (p.split("=") for p in props[:-1].split(","))})
                palette.append(entry)
            blk = {"pos": ("l", L("i", list(pos))), "state": ("i", idx[st])}
            if pos in self.nbt:
                blk["nbt"] = ("c", self.nbt[pos])
            blocks.append(blk)
        root = {
            "DataVersion": ("i", 3955),
            "size": ("l", L("i", [self.w, self.h, self.d])),
            "palette": ("l", L("c", palette)),
            "blocks": ("l", L("c", blocks)),
            "entities": ("l", L("c", [])),
        }
        buf = io.BytesIO()
        buf.write(b"\x0a")
        _s(buf, "")
        _w(buf, "c", root)
        path = os.path.join(TPL, self.name + ".nbt")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with gzip.open(path, "wb") as f:
            f.write(buf.getvalue())


THEMES = {
    "rift_bastion": {
        "wall": ["minecraft:polished_blackstone_bricks"] * 6 + ["minecraft:cracked_polished_blackstone_bricks"],
        "floor": ["minecraft:deepslate_tiles"] * 6 + ["minecraft:cracked_deepslate_tiles"],
        "ceil": "minecraft:deepslate_bricks",
        "pillar": "minecraft:obsidian",
        "accent": "minecraft:crying_obsidian",
        "light": "minecraft:soul_lantern[hanging=true]",
        "trim": "minecraft:gilded_blackstone",
        "seed": 10,
    },
    "frostbound_crypt": {
        "wall": ["minecraft:packed_ice"] * 5 + ["minecraft:blue_ice", "minecraft:snow_block"],
        "floor": ["minecraft:polished_diorite"] * 5 + ["minecraft:calcite"],
        "ceil": "minecraft:snow_block",
        "pillar": "minecraft:blue_ice",
        "accent": "minecraft:packed_ice",
        "light": "minecraft:soul_lantern[hanging=true]",
        "trim": "minecraft:smooth_quartz",
        "seed": 20,
    },
    "overgrown_ruin": {
        "wall": ["minecraft:mossy_stone_bricks"] * 5 + ["minecraft:mossy_cobblestone", "minecraft:cracked_stone_bricks"],
        "floor": ["minecraft:mud_bricks"] * 4 + ["minecraft:moss_block"],
        "ceil": "minecraft:mossy_cobblestone",
        "pillar": "minecraft:jungle_log",
        "accent": "minecraft:rooted_dirt",
        "light": "minecraft:lantern[hanging=true]",
        "trim": "minecraft:moss_block",
        "seed": 30,
    },
    "scorched_forge": {
        "wall": ["minecraft:nether_bricks"] * 5 + ["minecraft:cracked_nether_bricks", "minecraft:red_nether_bricks"],
        "floor": ["minecraft:polished_basalt"] * 5 + ["minecraft:smooth_basalt"],
        "ceil": "minecraft:nether_bricks",
        "pillar": "minecraft:magma_block",
        "accent": "minecraft:gilded_blackstone",
        "light": "minecraft:lantern[hanging=true]",
        "trim": "minecraft:raw_gold_block",
        "seed": 40,
    },
    "sunken_temple": {
        "wall": ["minecraft:prismarine_bricks"] * 5 + ["minecraft:prismarine", "minecraft:dark_prismarine"],
        "floor": ["minecraft:prismarine_bricks"] * 4 + ["minecraft:mossy_stone_bricks"],
        "ceil": "minecraft:dark_prismarine",
        "pillar": "minecraft:dark_prismarine",
        "accent": "minecraft:sea_lantern",
        "light": "minecraft:lantern[hanging=true]",
        "trim": "minecraft:sea_lantern",
        "seed": 50,
    },
    "void_sanctum": {
        "wall": ["minecraft:end_stone_bricks"] * 5 + ["minecraft:end_stone", "minecraft:purpur_block"],
        "floor": ["minecraft:obsidian"] * 4 + ["minecraft:crying_obsidian"],
        "ceil": "minecraft:end_stone_bricks",
        "pillar": "minecraft:purpur_pillar",
        "accent": "minecraft:end_rod",
        "light": "minecraft:end_rod",
        "trim": "minecraft:amethyst_block",
        "seed": 60,
    },
    "sculk_hollow": {
        "wall": ["minecraft:deepslate_bricks"] * 5 + ["minecraft:cracked_deepslate_bricks", "minecraft:sculk"],
        "floor": ["minecraft:sculk"] * 4 + ["minecraft:cracked_deepslate_tiles"],
        "ceil": "minecraft:polished_deepslate",
        "pillar": "minecraft:sculk",
        "accent": "minecraft:sculk_catalyst",
        "light": "minecraft:soul_lantern[hanging=true]",
        "trim": "minecraft:ochre_froglight",
        "seed": 70,
    },
}


def shell(p, theme):
    r = p.r
    wall = lambda: r.choice(theme["wall"])
    floor = lambda: r.choice(theme["floor"])
    p.fill(0, 0, 0, p.w - 1, p.h - 1, p.d - 1, wall)
    p.fill(1, 1, 1, p.w - 2, p.h - 2, p.d - 2, "minecraft:air")
    p.fill(1, 0, 1, p.w - 2, 0, p.d - 2, floor)
    p.fill(1, p.h - 1, 1, p.w - 2, p.h - 1, p.d - 2, theme["ceil"])
    for x, z in [(1, 1), (1, p.d - 2), (p.w - 2, 1), (p.w - 2, p.d - 2)]:
        p.fill(x, 1, z, x, p.h - 2, z, theme["pillar"])


def door(p, side, pool, theme):
    cx, cz = p.w // 2, p.d // 2
    x, z = {"n": (cx, 0), "s": (cx, p.d - 1), "w": (0, cz), "e": (p.w - 1, cz)}[side]
    for dx in (-1, 0, 1):
        for y in (1, 2, 3):
            if side in "ns":
                p.set(x + dx, y, z, "minecraft:air")
            else:
                p.set(x, y, z + dx, "minecraft:air")
    p.set(
        x,
        1,
        z,
        "minecraft:jigsaw[orientation=%s_up]" % FACING[side],
        comp(
            id=("s", "minecraft:jigsaw"),
            name=("s", "khaosnexus:door"),
            target=("s", "khaosnexus:door"),
            pool=("s", pool),
            final_state=("s", "minecraft:air"),
            joint=("s", "rollable"),
            placement_priority=("i", 0),
            selection_priority=("i", 0),
        ),
    )
    for dy in (1, 2, 3, 4):
        for off in (-2, 2):
            pt = (x + off, dy, z) if side in "ns" else (x, dy, z + off)
            if pt in p.b and dy < p.h - 1:
                p.set(*pt, theme["accent"])


def marker(p, x, y, z, level):
    p.set(x, y, z, "minecraft:light[level=%d]" % level)


def lantern(p, x, z, theme):
    p.set(x, p.h - 2, z, theme["light"])


def hall(theme_id, theme, name, w, d, doors, seed):
    p = Piece(f"{theme_id}/linear/{name}", w, 6, d, seed)
    shell(p, theme)
    for s in doors:
        door(p, s, f"khaosnexus:dungeon/{theme_id}/linear/rooms", theme)
    lantern(p, w // 2, d // 2, theme)
    p.save()


def entrance(theme_id, theme, seed):
    p = Piece(f"{theme_id}/linear/entrance", 13, 8, 13, seed)
    shell(p, theme)
    door(p, "n", f"khaosnexus:dungeon/{theme_id}/linear/halls", theme)
    # Raised arrival dais and a pair of braziers so the room reads as an entry hall.
    p.fill(5, 0, 7, 7, 0, 9, theme["trim"])
    p.fill(4, 1, 8, 4, 2, 8, theme["pillar"])
    p.fill(8, 1, 8, 8, 2, 8, theme["pillar"])
    p.set(4, 3, 8, theme["light"].replace("[hanging=true]", "[hanging=false]"))
    p.set(8, 3, 8, theme["light"].replace("[hanging=true]", "[hanging=false]"))
    marker(p, 6, 1, 8, 4)
    lantern(p, 6, 6, theme)
    p.save()


def combat(theme_id, theme, seed):
    p = Piece(f"{theme_id}/linear/combat_room", 17, 8, 17, seed)
    shell(p, theme)
    door(p, "s", f"khaosnexus:dungeon/{theme_id}/linear/halls", theme)
    door(p, "n", f"khaosnexus:dungeon/{theme_id}/linear/halls", theme)
    # Offset cover blocks, not a shared central pillar.
    p.fill(4, 1, 4, 5, 2, 5, theme["trim"])
    p.fill(11, 1, 11, 12, 2, 12, theme["trim"])
    p.fill(11, 1, 4, 12, 1, 5, theme["accent"])
    p.fill(4, 1, 11, 5, 1, 12, theme["accent"])
    for x, z in [(3, 8), (13, 8), (8, 3), (8, 13)]:
        marker(p, x, 1, z, 1)
        lantern(p, x, z, theme)
    p.save()


def vault(theme_id, theme, seed):
    p = Piece(f"{theme_id}/linear/loot_vault", 11, 7, 11, seed)
    shell(p, theme)
    door(p, "s", f"khaosnexus:dungeon/{theme_id}/linear/halls", theme)
    p.fill(3, 0, 3, 7, 0, 7, theme["trim"])
    p.fill(2, 1, 2, 2, 3, 2, theme["pillar"])
    p.fill(8, 1, 2, 8, 3, 2, theme["pillar"])
    marker(p, 5, 1, 5, 2)
    lantern(p, 5, 5, theme)
    p.save()


def boss(theme_id, theme, seed):
    p = Piece(f"{theme_id}/linear/boss_chamber", 23, 12, 23, seed)
    shell(p, theme)
    door(p, "s", f"khaosnexus:dungeon/{theme_id}/linear/halls", theme)
    # Square dais and corner galleries, distinct from the default circular rift ring.
    p.fill(8, 0, 8, 14, 0, 14, theme["accent"])
    p.fill(10, 0, 10, 12, 0, 12, theme["trim"])
    for x, z in [(3, 3), (19, 3), (3, 19), (19, 19)]:
        p.fill(x, 1, z, x, 8, z, theme["pillar"])
        p.set(x, 9, z, theme["trim"])
    for x, z in [(6, 6), (16, 6), (6, 16), (16, 16)]:
        lantern(p, x, z, theme)
    marker(p, 11, 1, 11, 3)
    p.save()


def cap(theme_id, theme, seed):
    p = Piece(f"{theme_id}/linear/dead_end", 5, 6, 4, seed)
    shell(p, theme)
    door(p, "s", "minecraft:empty", theme)
    p.set(2, 1, 1, theme["trim"])
    p.save()


def pool(theme_id, name, entries, fallback):
    data = {
        "fallback": fallback,
        "elements": [
            {
                "weight": w,
                "element": {
                    "element_type": "minecraft:single_pool_element",
                    "location": f"khaosnexus:dungeon/{theme_id}/linear/{loc}",
                    "projection": "rigid",
                    "processors": "minecraft:empty",
                },
            }
            for loc, w in entries
        ],
    }
    path = os.path.join(POOL, theme_id, "linear", name + ".json")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def dungeons():
    for theme_id, theme in THEMES.items():
        s = theme["seed"]
        entrance(theme_id, theme, s + 1)
        cap(theme_id, theme, s + 2)
        hall(theme_id, theme, "hall_straight", 5, 9, "ns", s + 3)
        hall(theme_id, theme, "hall_corner", 5, 5, "se", s + 4)
        hall(theme_id, theme, "hall_long", 5, 15, "ns", s + 5)
        combat(theme_id, theme, s + 6)
        vault(theme_id, theme, s + 7)
        boss(theme_id, theme, s + 8)
        fb = f"khaosnexus:dungeon/{theme_id}/linear/caps"
        pool(theme_id, "start", [("entrance", 1)], "minecraft:empty")
        pool(theme_id, "halls", [("hall_straight", 4), ("hall_corner", 3), ("hall_long", 2)], fb)
        pool(theme_id, "rooms", [("combat_room", 5), ("loot_vault", 2), ("boss_chamber", 1)], fb)
        pool(theme_id, "caps", [("dead_end", 1)], "minecraft:empty")


def village_hall():
    """Small plains guild hall with a Guild Desk. Connected by a south building_entrance jigsaw."""
    p = Piece("../village/plains_guild_hall", 9, 6, 9, 77)
    # path is relative to dungeon tpl; write explicitly
    p.name = "village/plains_guild_hall"
    wall = "minecraft:oak_planks"
    p.fill(0, 0, 0, 8, 5, 8, wall)
    p.fill(1, 1, 1, 7, 4, 7, "minecraft:air")
    p.fill(1, 0, 1, 7, 0, 7, "minecraft:oak_planks")
    p.fill(0, 5, 0, 8, 5, 8, "minecraft:oak_slab[type=bottom,waterlogged=false]")
    # door
    p.set(4, 1, 8, "minecraft:air")
    p.set(4, 2, 8, "minecraft:air")
    p.set(
        4,
        1,
        8,
        "minecraft:jigsaw[orientation=south_up]",
        comp(
            id=("s", "minecraft:jigsaw"),
            name=("s", "minecraft:building_entrance"),
            target=("s", "minecraft:building_entrance"),
            pool=("s", "minecraft:village/plains/terminators"),
            final_state=("s", "minecraft:oak_door[facing=south,half=lower,hinge=left,open=false,powered=false]"),
            joint=("s", "aligned"),
            placement_priority=("i", 0),
            selection_priority=("i", 0),
        ),
    )
    p.set(3, 1, 4, "khaosnexus:guild_desk")
    p.set(5, 1, 4, "minecraft:bookshelf")
    p.set(4, 1, 2, "minecraft:lectern[facing=south,has_book=false,powered=false]")
    p.set(1, 3, 1, "minecraft:lantern[hanging=true]")
    path = os.path.join(DATA, "structure", "village", "plains_guild_hall.nbt")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    # reuse save by temporarily pointing TPL... Piece.save writes under TPL/self.name
    p.save()
    # Piece.save uses TPL which is dungeon/; village path is dungeon/../village. Fix by moving.
    src = os.path.join(TPL, "village", "plains_guild_hall.nbt")
    dst = os.path.join(DATA, "structure", "village", "plains_guild_hall.nbt")
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    if os.path.exists(src):
        os.replace(src, dst)
        village_dir = os.path.join(TPL, "village")
        if os.path.isdir(village_dir) and not os.listdir(village_dir):
            os.rmdir(village_dir)


def models():
    def faces(tex):
        return {side: {"texture": tex, "uv": [0, 0, 16, 16]} for side in ("north", "south", "east", "west", "up", "down")}

    altar = {
        "parent": "minecraft:block/block",
        "textures": {
            "particle": "khaosnexus:block/raid_altar",
            "side": "khaosnexus:block/raid_altar",
            "top": "khaosnexus:block/raid_altar_top",
        },
        "elements": [
            {"from": [1, 0, 1], "to": [15, 3, 15], "faces": {**faces("#side"), "up": {"texture": "#top"}, "down": {"texture": "#side"}}},
            {"from": [3, 3, 3], "to": [13, 8, 13], "faces": {**faces("#side"), "up": {"texture": "#top"}}},
            {"from": [5, 8, 5], "to": [11, 12, 11], "faces": {**faces("#side"), "up": {"texture": "#top"}}},
        ],
    }
    chest = {
        "parent": "minecraft:block/block",
        "textures": {
            "particle": "khaosnexus:block/personal_loot",
            "side": "khaosnexus:block/personal_loot",
            "top": "khaosnexus:block/personal_loot_top",
        },
        "elements": [
            {"from": [1, 0, 1], "to": [15, 10, 15], "faces": {**faces("#side"), "up": {"texture": "#top"}, "down": {"texture": "#side"}}},
            {"from": [1, 10, 1], "to": [15, 14, 15], "faces": {**faces("#side"), "up": {"texture": "#top"}}},
            {"from": [7, 8, 0], "to": [9, 11, 1], "faces": faces("#side")},
        ],
    }
    gate = {
        "parent": "minecraft:block/block",
        "textures": {
            "particle": "khaosnexus:block/spire_gate",
            "side": "khaosnexus:block/spire_gate",
            "top": "khaosnexus:block/spire_gate_top",
        },
        "elements": [
            {"from": [0, 0, 0], "to": [16, 2, 16], "faces": {**faces("#side"), "up": {"texture": "#top"}, "down": {"texture": "#side"}}},
            {"from": [0, 2, 0], "to": [3, 16, 16], "faces": faces("#side")},
            {"from": [13, 2, 0], "to": [16, 16, 16], "faces": faces("#side")},
            {"from": [3, 13, 0], "to": [13, 16, 16], "faces": {**faces("#side"), "up": {"texture": "#top"}}},
            {"from": [3, 2, 6], "to": [13, 13, 10], "faces": faces("#side")},
        ],
    }
    portal = {
        "parent": "minecraft:block/block",
        "textures": {"particle": "khaosnexus:block/spire_portal", "all": "khaosnexus:block/spire_portal"},
        "elements": [
            {"from": [1, 0, 6], "to": [15, 16, 10], "faces": faces("#all")},
        ],
    }
    mapping = {
        os.path.join(ASSETS, "models", "block", "raid_altar.json"): altar,
        os.path.join(ASSETS, "models", "block", "personal_loot.json"): chest,
        os.path.join(ASSETS, "models", "block", "spire_gate.json"): gate,
        os.path.join(ASSETS, "models", "block", "spire_portal.json"): portal,
        os.path.join(ASSETS, "models", "item", "spire_portal.json"): {"parent": "khaosnexus:block/spire_portal"},
        os.path.join(ASSETS, "models", "item", "raid_altar.json"): {"parent": "khaosnexus:block/raid_altar"},
        os.path.join(ASSETS, "models", "item", "personal_loot.json"): {"parent": "khaosnexus:block/personal_loot"},
        os.path.join(ASSETS, "models", "item", "spire_gate.json"): {"parent": "khaosnexus:block/spire_gate"},
    }
    for path, data in mapping.items():
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w") as f:
            json.dump(data, f, indent=2)
            f.write("\n")


if __name__ == "__main__":
    textures()
    models()
    dungeons()
    village_hall()
    print("ok")
