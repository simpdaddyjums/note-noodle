"""Draws the noodle-bowl logo options as SVGs plus a gallery page in build/logo-options/."""
import math, os, sys

SUN, CORAL, MINT, SKY, LILAC, GRAPE, TEAL = "#FFC93C", "#FF6B5E", "#4CC38A", "#4D9DF7", "#8B7FF0", "#5B4BDB", "#1FA8A2"
PINK, ORANGE, INK, WHITE = "#F67CC0", "#FF9F3C", "#1E1A3A", "#FFFFFF"

out = sys.argv[1] if len(sys.argv) > 1 else "build/logo-options"
os.makedirs(out, exist_ok=True)


def twist(cx, bottom, top, amp, w, uid, lean=0, sky=SKY, coral=CORAL, grape=GRAPE):
    """The twist logo stood up: two noodles crossing twice, grape where one passes over the other."""
    h = (bottom - top) / 2
    k = h * 0.45
    def strand(s):
        a, b = cx - s * amp, cx + s * amp
        return (f"M{a} {bottom} C{a} {bottom - k} {b} {bottom - h + k} {b} {bottom - h} "
                f"C{b} {bottom - h - k} {a} {top + k} {a} {top}")
    A, B = strand(1), strand(-1)
    st = f'fill="none" stroke-width="{w}" stroke-linecap="round"'
    g = f'<g transform="rotate({lean} {cx} {bottom})">'
    g += f'<mask id="m{uid}" maskUnits="userSpaceOnUse"><path d="{A}" stroke="#fff" {st}/></mask>'
    g += f'<path d="{A}" stroke="{sky}" {st}/><path d="{B}" stroke="{coral}" {st}/>'
    g += f'<path d="{B}" stroke="{grape}" {st} mask="url(#m{uid})"/></g>'
    return g


def wave(x0, y, x1, amp, colour, w=11, period=26, phase=0):
    """A wavy noodle across the bowl's mouth."""
    pts = []
    n = int((x1 - x0) / 2)
    for i in range(n + 1):
        x = x0 + (x1 - x0) * i / n
        pts.append(f"{x:.1f} {y - amp * math.sin((x - x0) / period * 2 * math.pi + phase):.1f}")
    return f'<path d="M{" L".join(pts)}" fill="none" stroke="{colour}" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round"/>'


def noodle(d, colour, w=11):
    return f'<path d="{d}" fill="none" stroke="{colour}" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round"/>'


def bowl(colour, rim=None, x0=30, x1=170, y=122, depth=58, foot=True, band=None):
    cx = (x0 + x1) / 2
    s = (f'<path d="M{x0 - 4} {y} H{x1 + 4} C{x1 + 2} {y + depth * 0.72} {cx + 44} {y + depth} {cx} {y + depth} '
         f'C{cx - 44} {y + depth} {x0 - 2} {y + depth * 0.72} {x0 - 4} {y} Z" fill="{colour}"/>')
    if band:
        s += (f'<path d="M{x0 + 3} {y + 18} H{x1 - 3}" stroke="{band}" stroke-width="5" stroke-linecap="round" opacity="0.9"/>')
    if rim:
        s += f'<rect x="{x0 - 8}" y="{y - 5}" width="{x1 - x0 + 16}" height="10" rx="5" fill="{rim}"/>'
    if foot:
        s += f'<rect x="{cx - 22}" y="{y + depth - 4}" width="44" height="10" rx="5" fill="{colour}"/>'
    return s


def tile(fill, shape="square"):
    if shape == "circle":
        return f'<circle cx="100" cy="100" r="100" fill="{fill}"/>'
    if shape == "none":
        return ""
    return f'<rect width="200" height="200" rx="45" fill="{fill}"/>'


RIM = 136


NOODLE = 14   # every noodle is as thick as the two in the twist


def mound(colour, bg, uid, style="rings"):
    """Noodles in the bowl as neat nested arches in one colour, as thick as the twist's, evenly spaced."""
    if style == "none":
        return ""
    st = f'fill="none" stroke="{colour}" stroke-width="{NOODLE}"'
    return "".join(f'<path d="M{100 - r} {RIM} A{r} {r} 0 0 1 {100 + r} {RIM}" {st}/>' for r in (34, 58))


def solid_bowl(colour, bg):
    """One flat colour, with a thin gap in the background colour between it and the noodles."""
    d = f"M28 {RIM} H172 C172 {RIM + 34} 140 {RIM + 48} 100 {RIM + 48} C60 {RIM + 48} 28 {RIM + 34} 28 {RIM} Z"
    return (f'<path d="{d}" fill="{colour}" stroke="{bg}" stroke-width="6" stroke-linejoin="round"/>'
            f'<rect x="78" y="{RIM + 44}" width="44" height="9" rx="4.5" fill="{colour}"/>')


def svg(body):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200" width="200" height="200">{body}</svg>'


def eighth_note(x, y, colour, s=1.0):
    return (f'<g transform="translate({x} {y}) scale({s}) rotate(-14)">'
            f'<ellipse cx="0" cy="0" rx="9" ry="7" fill="{colour}"/>'
            f'<rect x="6" y="-34" width="4" height="34" rx="2" fill="{colour}"/>'
            f'<path d="M8 -34 C18 -30 24 -22 20 -12 C18 -18 14 -22 8 -23 Z" fill="{colour}"/></g>')


options = []

def mark(tile_svg, bg, noodles, bowl_colour, uid, style="rings", **kw):
    """Tile, nested noodles, the twist rising out of the middle, a solid bowl in front."""
    return (tile_svg + mound(noodles, bg, uid, style)
            + twist(100, 150, 20, 15, NOODLE, uid, **kw) + solid_bowl(bowl_colour, bg))

options.append(("Sunshine and grape", "Sunshine tile, grape bowl, white noodles.",
    mark(tile(SUN), SUN, WHITE, GRAPE, 1)))
options.append(("White and grape", "White tile, grape bowl, sunshine noodles.",
    mark(tile(WHITE), WHITE, SUN, GRAPE, 2)))
options.append(("Sunshine and white", "Sunshine tile, white bowl, white noodles.",
    mark(tile(SUN), SUN, WHITE, WHITE, 3)))
options.append(("Night", "Ink tile, sunshine bowl, white noodles.",
    mark(tile(INK), INK, WHITE, SUN, 4, grape="#A99CFF")))
options.append(("Just the twist", "Sunshine tile and grape bowl, with only the twist rising out.",
    mark(tile(SUN), SUN, WHITE, GRAPE, 5, style="none")))
options.append(("Teal bowl", "White tile, teal bowl, with only the twist rising out.",
    mark(tile(WHITE), WHITE, WHITE, TEAL, 6, style="none")))

cards = ""
for i, (name, note, body) in enumerate(options, 1):
    s = svg(body)
    open(f"{out}/option-{i}.svg", "w").write(s)
    mini = s.replace("viewBox", "class='mini' viewBox")
    cards += (f'<figure><div class="art">{s}</div><div class="small">{s}{mini}</div>'
              f'<figcaption><b>{i} · {name}</b><span>{note}</span></figcaption></figure>')

page = f"""<!DOCTYPE html><html><head><meta charset="utf-8"><title>Note Noodle bowl logos</title>
<style>
body{{margin:0;background:#F3F0FF;font-family:-apple-system,system-ui,sans-serif;color:{INK};padding:32px}}
h1{{color:{GRAPE};margin:0 0 4px}} p.lede{{color:#6A6390;margin:0 0 28px}}
.grid{{display:grid;grid-template-columns:repeat(auto-fill,minmax(260px,1fr));gap:22px}}
figure{{margin:0;background:#fff;border-radius:28px;padding:20px;box-shadow:0 6px 24px #5B4BDB1a}}
.art svg{{width:100%;height:auto;display:block}}
.small{{display:flex;gap:12px;align-items:end;margin-top:14px}}
.small svg{{width:64px;height:64px}} .small svg.mini{{width:32px;height:32px}}
figcaption{{margin-top:12px;display:flex;flex-direction:column;gap:4px}}
figcaption span{{color:#6A6390;font-size:14px}}
</style></head><body><h1>Note Noodle in a bowl</h1>
<p class="lede">The twist stood upright, rising out of a bowl of noodles in the app's colors. Each also shown at icon sizes.</p>
<div class="grid">{cards}</div></body></html>"""
open(f"{out}/index.html", "w").write(page)
print(f"{len(options)} options in {out}")


# ---------------------------------------------------------------------------------------------
# Bowl shapes: the same colours each time (sunshine tile, grape bowl, white noodles), only the
# bowl changes. Written to bowls.html.
# ---------------------------------------------------------------------------------------------

RINGS = True


def shape_mark(uid, rim, hw, body, ring_y=None):
    """Noodle arches sized to the bowl's mouth (half-width hw at y=rim), the twist, then the bowl."""
    ry = rim if ring_y is None else ring_y
    st = f'fill="none" stroke="{WHITE}" stroke-width="{NOODLE}"'
    rings = "".join(f'<path d="M{100 - r:.1f} {ry} A{r:.1f} {r:.1f} 0 0 1 {100 + r:.1f} {ry}" {st}/>'
                    for r in (hw * 0.49, hw * 0.83)) if RINGS else ""
    gap = f'stroke="{SUN}" stroke-width="6" stroke-linejoin="round"'
    # with no arches, the twist is drawn at the original logo's proportions: 28 thick, swinging 22 each way
    tw = twist(100, rim + 14, 20, 15, NOODLE, uid) if RINGS else twist(100, rim + 14, 22, 22, 28, uid)
    art = rings + tw + body.replace("GAP", gap)
    if not RINGS:   # the thicker twist needs more room: shrink the mark into the middle of the tile
        art = f'<g transform="translate(100 104) scale(0.84) translate(-100 -104)">{art}</g>'
    return tile(SUN) + art


G = GRAPE
def make_shapes():
  return [
    ("Now", "Flat rim, curved sides and a small foot.",
     shape_mark(101, 136, 72, f'<path d="M28 136 H172 C172 170 140 184 100 184 C60 184 28 170 28 136 Z" fill="{G}" GAP/>'
                              f'<rect x="78" y="180" width="44" height="9" rx="4.5" fill="{G}"/>')),
    ("Half circle", "A plain half circle. The simplest shape, no foot.",
     shape_mark(102, 132, 70, f'<path d="M30 132 H170 A70 54 0 0 1 30 132 Z" fill="{G}" GAP/>')),
    ("Round and deep", "A narrower mouth and a full, round belly.",
     shape_mark(103, 126, 62, f'<path d="M38 126 H162 C164 168 136 182 100 182 C64 182 36 168 38 126 Z" fill="{G}" GAP/>'
                              f'<rect x="82" y="178" width="36" height="9" rx="4.5" fill="{G}"/>')),
    ("Wide and shallow", "Low and wide, like a pasta plate.",
     shape_mark(104, 146, 80, f'<path d="M20 146 H180 C176 168 146 180 100 180 C54 180 24 168 20 146 Z" fill="{G}" GAP/>'
                              f'<rect x="74" y="176" width="52" height="9" rx="4.5" fill="{G}"/>')),
    ("With a lip", "A rounded band along the rim, then the bowl.",
     shape_mark(105, 136, 70, f'<path d="M36 142 H164 C162 172 136 184 100 184 C64 184 38 172 36 142 Z" fill="{G}" GAP/>'
                              f'<rect x="24" y="130" width="152" height="16" rx="8" fill="{G}" GAP/>', ring_y=130)),
    ("Tapered", "Straight sloping sides with soft corners, like a cup.",
     shape_mark(106, 136, 70, f'<path d="M30 136 H170 L152 180 Q150 186 144 186 H56 Q50 186 48 180 Z" fill="{G}" GAP/>')),
    ("No foot", "Today's curve, but resting on its round bottom.",
     shape_mark(107, 136, 72, f'<path d="M28 136 H172 C172 172 140 188 100 188 C60 188 28 172 28 136 Z" fill="{G}" GAP/>')),
    ("Tall foot", "Sits up on a wider, taller foot.",
     shape_mark(108, 130, 70, f'<path d="M30 130 H170 C170 160 140 172 100 172 C60 172 30 160 30 130 Z" fill="{G}" GAP/>'
                              f'<path d="M80 168 H120 L126 186 Q127 190 122 190 H78 Q73 190 74 186 Z" fill="{G}"/>')),
]

for RINGS, suffix, lede in [(True, "", "Same colors each time; only the bowl changes."),
                            (False, "-twist", "Same colors each time, just the twist; only the bowl changes.")]:
  shapes = make_shapes()
  cards = ""
  for i, (name, note, body) in enumerate(shapes, 1):
    s = svg(body)
    open(f"{out}/bowl{suffix}-{i}.svg", "w").write(s)
    mini = s.replace("viewBox", "class='mini' viewBox")
    cards += (f'<figure><div class="art">{s}</div><div class="small">{s}{mini}</div>'
              f'<figcaption><b>{i} · {name}</b><span>{note}</span></figcaption></figure>')
  open(f"{out}/bowls{suffix}.html", "w").write(page.split('<div class="grid">')[0]
    .replace("Note Noodle in a bowl</h1>", "Bowl shapes</h1>")
    .replace("The twist stood upright, rising out of a bowl of noodles in the app's colors.", lede)
    + f'<div class="grid">{cards}</div></body></html>')
  print(f"{len(shapes)} bowl shapes in {out}/bowls{suffix}.html")


# ---------------------------------------------------------------------------------------------
# Bowl 7 (no foot) with the twist at its original thickness and arches of noodles as thick as it.
# Written to picked.html.
# ---------------------------------------------------------------------------------------------

def picked(uid, tile_fill, bowl_fill, noodle_fill, radii=(22, 58), w=28, tile_shape="square", grape=GRAPE):
    rim = 136
    st = f'fill="none" stroke="{noodle_fill}" stroke-width="{w}"'
    arches = "".join(f'<path d="M{100 - r} {rim} A{r} {r} 0 0 1 {100 + r} {rim}" {st}/>' for r in radii)
    body = (f'<path d="M28 {rim} H172 C172 172 140 188 100 188 C60 188 28 172 28 {rim} Z" fill="{bowl_fill}" '
            f'stroke="{tile_fill}" stroke-width="7" stroke-linejoin="round"/>')
    art = arches + twist(100, rim + 14, 22, 22, 28, uid, grape=grape) + body
    return tile(tile_fill, tile_shape) + f'<g transform="translate(100 104) scale(0.84) translate(-100 -104)">{art}</g>'


finals = [
    ("Two arches", "Sunshine tile, grape bowl, two white arches.", picked(201, SUN, GRAPE, WHITE)),
    ("One arch", "Just the outer arch, so the twist has more room.", picked(202, SUN, GRAPE, WHITE, radii=(58,))),
    ("White tile", "White tile, grape bowl, sunshine arches.", picked(203, WHITE, GRAPE, SUN)),
    ("White bowl", "Sunshine tile, white bowl, white arches.", picked(204, SUN, WHITE, WHITE)),
    ("Night", "Ink tile, sunshine bowl, white arches.", picked(205, INK, SUN, WHITE, grape="#A99CFF")),
    ("Round badge", "Lilac circle, grape bowl, white arches.", picked(206, "#E9E5FF", GRAPE, WHITE, tile_shape="circle")),
]
cards = ""
for i, (name, note, body) in enumerate(finals, 1):
    s = svg(body)
    open(f"{out}/picked-{i}.svg", "w").write(s)
    mini = s.replace("viewBox", "class='mini' viewBox")
    cards += (f'<figure><div class="art">{s}</div><div class="small">{s}{mini}</div>'
              f'<figcaption><b>{i} · {name}</b><span>{note}</span></figcaption></figure>')
open(f"{out}/picked.html", "w").write(page.split('<div class="grid">')[0]
    .replace("Note Noodle in a bowl</h1>", "Bowl 7 with noodles</h1>")
    .replace("The twist stood upright, rising out of a bowl of noodles in the app's colors.",
             "The rounded bowl with no foot, the twist at its original thickness, and arches of noodles just as thick.")
    + f'<div class="grid">{cards}</div></body></html>')
print(f"{len(finals)} in {out}/picked.html")


# ---------------------------------------------------------------------------------------------
# Night with steam: colourful noodle arches in a sunshine bowl, white noodles rising like steam.
# Every noodle is the same width; the arches stay inside the bowl's edges. Written to steam.html.
# ---------------------------------------------------------------------------------------------

W = 28   # every noodle, at the original logo's thickness
STEAM = 0.55   # how solid the rising white noodles are


def steam_twist(cx, bottom, top, amp, bg, opacity=None):
    """Two white noodles twisting upward; where they cross, the front one has a thin gap around it."""
    h = (bottom - top) / 2; k = h * 0.45
    def strand(s):   # exactly the logo's twist: the same curves, crossing twice
        a, b = cx - s * amp, cx + s * amp
        return (f"M{a} {bottom} C{a} {bottom - k} {b} {bottom - h + k} {b} {bottom - h} "
                f"C{b} {bottom - h - k} {a} {top + k} {a} {top}")
    A, B = strand(1), strand(-1)
    st = 'fill="none" stroke-linecap="round"'
    # see-through like steam; where the two cross the white doubles up and shows brighter
    o = STEAM if opacity is None else opacity
    return (f'<path d="{B}" stroke="{WHITE}" stroke-opacity="{o}" stroke-width="{W}" {st}/>'
            f'<path d="{A}" stroke="{WHITE}" stroke-opacity="{o}" stroke-width="{W}" {st}/>')


def steam_waves(cx, bottom, top, bg):
    """Two white wavy noodles rising side by side without crossing, like classic steam."""
    out = ""
    for dx in (-22, 22):
        x = cx + dx; h = bottom - top
        d = f"M{x} {bottom} C{x + 20} {bottom - h * 0.35} {x - 20} {top + h * 0.35} {x} {top}"
        out += f'<path d="{d}" fill="none" stroke="{WHITE}" stroke-opacity="{STEAM}" stroke-width="{W}" stroke-linecap="round"/>'
    return out


def night_steam(outer, inner, bg=INK, bowl_fill=SUN, waves=False, opacity=None):
    rim = 300
    arches = (f'<path d="M{100 - 48} {rim} A48 48 0 0 1 {100 + 48} {rim}" fill="none" stroke="{outer}" stroke-width="{W}"/>'
              f'<path d="M{100 - 14} {rim} A14 14 0 0 1 {100 + 14} {rim}" fill="none" stroke="{inner}" stroke-width="{W}"/>')
    bowl_svg = (f'<path d="M28 {rim} H172 C172 {rim + 36} 140 {rim + 52} 100 {rim + 52} C60 {rim + 52} 28 {rim + 36} 28 {rim} Z" '
                f'fill="{bowl_fill}" stroke="{bg}" stroke-width="7" stroke-linejoin="round"/>')
    s_bottom = rim - 62 - 10 - W / 2       # a clear gap between the noodles and the steam
    s_top = s_bottom - 128   # the logo's proportions: 128 long, swinging 22, 28 thick
    rising = steam_waves(100, s_bottom, s_top, bg) if waves else steam_twist(100, s_bottom, s_top, 22, bg, opacity)
    art = rising + arches + bowl_svg
    # the drawing runs from the steam's top cap to the bowl's bottom; fit it into the tile
    y0, y1 = s_top - W / 2, rim + 52
    sc = 172 / (y1 - y0)
    return tile(bg) + f'<g transform="translate(100 {100 - 172 / 2}) scale({sc:.3f}) translate(-100 {-y0})">{art}</g>'


steams = [
    ("Coral and mint", "A coral arch around a mint centre, the twist in see-through white above.", night_steam(CORAL, MINT)),
    ("Sky and coral", "A sky arch around a coral centre.", night_steam(SKY, CORAL)),
    ("Pink and mint", "A pink arch around a mint centre.", night_steam(PINK, MINT)),
    ("Lilac and sky", "A lilac arch around a sky centre.", night_steam(LILAC, SKY)),
    ("Fainter", "Coral and mint, with the twist more see-through.", night_steam(CORAL, MINT, opacity=0.4)),
    ("Grape tile", "The same, on a grape tile.", night_steam(CORAL, MINT, bg=GRAPE)),
]
cards = ""
for i, (name, note, body) in enumerate(steams, 1):
    s = svg(body)
    open(f"{out}/steam-{i}.svg", "w").write(s)
    mini = s.replace("viewBox", "class='mini' viewBox")
    cards += (f'<figure><div class="art">{s}</div><div class="small">{s}{mini}</div>'
              f'<figcaption><b>{i} · {name}</b><span>{note}</span></figcaption></figure>')
open(f"{out}/steam.html", "w").write(page.split('<div class="grid">')[0]
    .replace("Note Noodle in a bowl</h1>", "Night, with steam</h1>")
    .replace("The twist stood upright, rising out of a bowl of noodles in the app's colors.",
             "Colourful noodles in the bowl, the logo's twist rising above in see-through white. Every noodle the same width, none wider than the bowl.")
    + f'<div class="grid">{cards}</div></body></html>')
print(f"{len(steams)} in {out}/steam.html")
