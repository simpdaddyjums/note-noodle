"""Mock-ups of Home menu icon options on their cards, drawn as in the app: a card the menu's
height, the icon 1.2× that, nudged right and up, in a 120-unit square. Writes
build/logo-options/menu-icons.html.
"""
import os, sys

SUN, CORAL, MINT, SKY, LILAC, GRAPE, TEAL = "#FFC93C", "#FF6B5E", "#4CC38A", "#4D9DF7", "#8B7FF0", "#5B4BDB", "#1FA8A2"
PINK, ORANGE, WHITE, RASP = "#F57AC0", "#FF9B3D", "#FFFFFF", "#E5427D"
DEEP = {SUN: "#6E3A00", MINT: "#0B4A31"}

out = sys.argv[1] if len(sys.argv) > 1 else "build/logo-options"
os.makedirs(out, exist_ok=True)


def card(title, colour, icon, rot):
    h = 96; w = 360; size = h * 1.2
    x = w - size + 6; y = (h - size) / 2 - 6
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}">'
            f'<defs><clipPath id="c{abs(hash(icon)) % 10**8}"><rect width="{w}" height="{h}" rx="32"/></clipPath></defs>'
            f'<g clip-path="url(#c{abs(hash(icon)) % 10**8})"><rect width="{w}" height="{h}" fill="{colour}"/>'
            f'<text x="24" y="{h / 2 + 9}" font-family="Baloo 2, Poppins, system-ui" font-weight="800" font-size="26" fill="{DEEP[colour]}">{title}</text>'
            f'<g transform="translate({x} {y}) scale({size / 120}) rotate({rot} 60 60)">{icon}</g></g></svg>')


def play(cx=60, cy=64):
    return (f'<circle cx="{cx}" cy="{cy}" r="44" fill="{TEAL}"/>'
            f'<path d="M{cx - 10} {cy - 16} L{cx + 17} {cy} L{cx - 10} {cy + 16} Z" fill="{SUN}" stroke="{SUN}" stroke-width="14" stroke-linejoin="round"/>')


def auto(big, small, triangle=SUN, disc=TEAL):
    return (f'<circle cx="12" cy="34" r="13" fill="{big}"/><circle cx="8" cy="66" r="8" fill="{small}"/>'
            + play().replace(SUN, triangle).replace(TEAL, disc))


autos = [
    ("Now", "Pink and coral bubbles.", auto(PINK, CORAL)),
    ("Mint and sky", "Cool bubbles that sit with the teal.", auto(MINT, SKY)),
    ("Teal and orange", "One teal like the button, one warm orange.", auto(TEAL, ORANGE)),
    ("Grape and lilac", "The app's purples.", auto(GRAPE, LILAC)),
    ("Orange and coral", "Warm bubbles on the sunshine card.", auto(ORANGE, CORAL)),
    ("Sky and grape, grape button", "A grape button with a sunshine play, sky and lilac bubbles.", auto(SKY, LILAC, disc=GRAPE)),
]


def note_head(cx, cy, colour, rx=17, ry=13):
    return f'<ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry}" fill="{colour}" transform="rotate(-22 {cx} {cy})"/>'


melodies = [
    ("One big note", "A single chunky eighth note: grape stem and flag, pink head.",
     f'<rect x="64" y="22" width="11" height="66" rx="5.5" fill="{GRAPE}"/>'
     f'<path d="M69 22 C92 28 104 44 96 66 C92 54 84 46 70 44 Z" fill="{GRAPE}" stroke="{GRAPE}" stroke-width="6" stroke-linejoin="round"/>'
     + note_head(52, 88, PINK, 21, 16)),
    ("Soft pair", "Two beamed notes, rounder and chunkier, both grape with a pink beam.",
     f'<rect x="44" y="30" width="11" height="58" rx="5.5" fill="{GRAPE}"/><rect x="88" y="20" width="11" height="58" rx="5.5" fill="{GRAPE}"/>'
     f'<path d="M44 34 L99 22" stroke="{PINK}" stroke-width="18" stroke-linecap="round"/>'
     + note_head(36, 88, GRAPE) + note_head(80, 78, GRAPE)),
    ("Melody line", "A wavy noodle of a melody with three coloured notes riding it.",
     f'<g transform="translate(-14 4)"><path d="M14 82 C34 52 52 52 64 70 C76 88 92 84 106 56" fill="none" stroke="{GRAPE}" stroke-width="10" stroke-linecap="round"/>'
     f'<circle cx="31" cy="62" r="13" fill="{CORAL}"/><circle cx="64" cy="70" r="13" fill="{SUN}"/><circle cx="96" cy="68" r="13" fill="{PINK}"/></g>'),
    ("Rising notes", "Three little notes climbing, like a tune going up.",
     "".join(f'<rect x="{x + 10}" y="{y - 40}" width="8" height="42" rx="4" fill="{GRAPE}"/>' + note_head(x, y, c, 13, 10)
             for x, y, c in [(14, 92, CORAL), (44, 80, SUN), (74, 68, PINK)])),
    ("Note bubble", "A round grape bubble with a sunshine note, like the Auto mode button.",
     f'<circle cx="60" cy="64" r="44" fill="{GRAPE}"/>'
     f'<rect x="64" y="36" width="9" height="40" rx="4.5" fill="{SUN}"/>'
     f'<path d="M68 36 C82 40 90 50 84 64 C80 56 76 52 68 51 Z" fill="{SUN}" stroke="{SUN}" stroke-width="4" stroke-linejoin="round"/>'
     + note_head(56, 78, SUN, 14, 11)),
    ("Pair, two colours", "The beamed pair with chunky rounded parts: coral and pink heads, grape stems and beam.",
     f'<rect x="44" y="30" width="11" height="58" rx="5.5" fill="{GRAPE}"/><rect x="88" y="20" width="11" height="58" rx="5.5" fill="{GRAPE}"/>'
     f'<path d="M50 34 L94 24" stroke="{GRAPE}" stroke-width="18" stroke-linecap="round"/>'
     + note_head(36, 88, CORAL) + note_head(80, 78, PINK)),
]

def dots(*ds):
    return "".join(f'<circle cx="{x}" cy="{y}" r="{r}" fill="{c}"/>' for x, y, r, c in ds)


autos2 = [
    ("Now", "Grape and lilac, upper left.", dots((5, 32, 13, GRAPE), (8, 66, 8, LILAC)) + play()),
    ("Trail of three", "Three dots shrinking away to the left, like the button is rolling in.",
     dots((-2, 64, 9, GRAPE), (-24, 64, 6, LILAC), (-40, 64, 4, LILAC)) + play()),
    ("Rising bubbles", "Small to big, floating up from the bottom left.",
     dots((14, 98, 5, LILAC), (2, 76, 8, LILAC), (6, 46, 12, GRAPE)) + play()),
    ("One dot", "Just the one grape dot, upper left.", dots((4, 30, 14, GRAPE)) + play()),
    ("On the rim", "A lilac dot sitting on the button's edge, like it's orbiting.", play() + dots((22, 34, 11, LILAC), (14, 74, 6, GRAPE))),
    ("Flipped", "The big dot low and lilac, the small one high and grape.", dots((4, 90, 12, LILAC), (12, 42, 7, GRAPE)) + play()),
    ("Three in an arc", "Three same-size dots curving around the left of the button.",
     dots((14, 22, 7, GRAPE), (2, 46, 7, LILAC), (2, 72, 7, GRAPE)) + play()),
    ("Pink and grape", "The same two dots in pink and grape.", dots((5, 32, 13, PINK), (8, 66, 8, GRAPE)) + play()),
    ("Grape button", "Swap: a grape button with teal and mint dots.",
     dots((5, 32, 13, TEAL), (8, 66, 8, MINT)) + play().replace(TEAL, GRAPE)),
    ("Bigger and closer", "One big lilac dot tucked behind the button, a small grape one off to the side.",
     dots((20, 40, 20, LILAC), (-8, 70, 7, GRAPE)) + play()),
]


def grid(items, title, colour, rot):
    cells = "".join(f'<figure>{card(title, colour, icon, rot)}<figcaption><b>{i} · {name}</b><span>{note}</span></figcaption></figure>'
                    for i, (name, note, icon) in enumerate(items, 1))
    return f'<div class="grid">{cells}</div>'

page = f"""<!DOCTYPE html><html><head><meta charset="utf-8"><title>Menu icon options</title>
<style>
body{{margin:0;background:#F3F0FF;font-family:-apple-system,system-ui,sans-serif;color:#1E1A3A;padding:28px}}
h1{{color:#5B4BDB;margin:0 0 6px}} h2{{margin:28px 0 12px}}
.grid{{display:grid;grid-template-columns:repeat(auto-fill,minmax(360px,1fr));gap:18px}}
figure{{margin:0}} figure svg{{width:100%;height:auto;display:block}}
figcaption{{margin-top:8px;display:flex;flex-direction:column;gap:2px}} figcaption span{{color:#6A6390;font-size:14px}}
</style></head><body><h1>Menu icon options</h1>
<h2>Auto mode: dot variations</h2>{grid(autos2, "Auto mode", SUN, -10)}
<h2>Melodies</h2>{grid(melodies, "Melodies", MINT, -10)}</body></html>"""
open(f"{out}/menu-icons.html", "w").write(page)
print("written", f"{out}/menu-icons.html")
