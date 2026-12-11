"""The twist logo in every combination of the app's colours, on one big page.

Every tile colour, with every pair of two other colours for the noodles. Where one noodle passes over
the other, the overlap is the two colours multiplied together, the way the original's sky and coral
meet in a darker shade. Writes build/logo-options/all-colors.html.
"""
import itertools, os, sys

COLOURS = [
    ("Sunshine", "#FFC93C"), ("Coral", "#FF6B5E"), ("Orange", "#FF9B3D"), ("Pink", "#F57AC0"),
    ("Mint", "#4CC38A"), ("Teal", "#1FA8A2"), ("Sky", "#4D9DF7"), ("Lilac", "#8B7FF0"),
    ("Grape", "#5B4BDB"), ("Ink", "#1E1A3A"), ("White", "#FFFFFF"),
]

out = sys.argv[1] if len(sys.argv) > 1 else "build/logo-options"
os.makedirs(out, exist_ok=True)

TOP = "M18 40 C32 40 36 62 50 62 C64 62 68 40 82 40"
BOTTOM = "M18 62 C32 62 36 40 50 40 C64 40 68 62 82 62"


def multiply(a, b):
    ca = [int(a[i:i + 2], 16) for i in (1, 3, 5)]
    cb = [int(b[i:i + 2], 16) for i in (1, 3, 5)]
    return "#" + "".join(f"{x * y // 255:02X}" for x, y in zip(ca, cb))


def logo(uid, tile, a, b, size=96):
    """The twist exactly as drawn in the app: a over b, rotated -35° on the tile."""
    st = 'fill="none" stroke-width="14" stroke-linecap="round"'
    over = multiply(a, b)
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" width="{size}" height="{size}">'
            f'<rect width="100" height="100" rx="22.4" fill="{tile}"/>'
            f'<g transform="rotate(-35 50 51)">'
            f'<mask id="m{uid}" maskUnits="userSpaceOnUse"><path d="{TOP}" stroke="#fff" {st}/></mask>'
            f'<path d="{TOP}" stroke="{a}" {st}/><path d="{BOTTOM}" stroke="{b}" {st}/>'
            f'<path d="{BOTTOM}" stroke="{over}" {st} mask="url(#m{uid})"/></g></svg>')


sections = ""
uid = 0
total = 0
for tname, tile in COLOURS:
    others = [c for c in COLOURS if c[1] != tile]
    cells = ""
    for (an, a), (bn, b) in itertools.combinations(others, 2):
        uid += 1; total += 1
        cells += f'<figure>{logo(uid, tile, a, b)}<figcaption>{an} + {bn}</figcaption></figure>'
    sections += f'<h2><span style="background:{tile}"></span>{tname} tile <small>{len(others) * (len(others) - 1) // 2}</small></h2><div class="grid">{cells}</div>'

page = f"""<!DOCTYPE html><html><head><meta charset="utf-8"><title>Note Noodle logo in every colour</title>
<style>
body{{margin:0;background:#F3F0FF;font-family:-apple-system,system-ui,sans-serif;color:#1E1A3A;padding:28px}}
h1{{color:#5B4BDB;margin:0 0 4px}} p{{color:#6A6390;margin:0 0 20px}}
h2{{display:flex;align-items:center;gap:10px;margin:28px 0 12px;font-size:20px}}
h2 span{{width:22px;height:22px;border-radius:7px;display:inline-block;box-shadow:0 0 0 1px #0002}}
h2 small{{color:#6A6390;font-weight:500}}
.grid{{display:grid;grid-template-columns:repeat(auto-fill,minmax(104px,1fr));gap:10px}}
figure{{margin:0;display:flex;flex-direction:column;align-items:center;gap:4px}}
figcaption{{font-size:11px;color:#6A6390;text-align:center}}
</style></head><body><h1>The logo in every colour</h1>
<p>{total} combinations: each of our {len(COLOURS)} colours as the tile, with every pair of the others as the two noodles.
Where they cross is the two noodle colours multiplied, as in the original.</p>{sections}</body></html>"""
open(f"{out}/all-colors.html", "w").write(page)
print(f"{total} combinations in {out}/all-colors.html")
