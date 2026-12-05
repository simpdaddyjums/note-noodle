"""Builds the Google Play listing art in store/ from the launcher icon and the raw screenshots.

    python3 tools/make_store_art.py

Writes store/icon-512.png, store/feature-graphic.png and store/screenshots/*.png (1080x1920).
Pages are laid out in HTML with the app's Poppins font and rendered by headless Google Chrome,
so nothing needs installing. Raw screenshots come from the emulator (store/raw/, 1080x2400).
"""
import pathlib, subprocess, tempfile, xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "composeApp/src/androidMain/res/drawable"
FONT = ROOT / "composeApp/src/commonMain/composeResources/font"
STORE = ROOT / "store"
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
A = "{http://schemas.android.com/apk/res/android}"

INK, HEAD, CANVAS = "#1E1A3A", "#4335B8", "#F3F0FF"
SUNSHINE, CORAL, MINT, SKY, LILAC, ORANGE, PINK, GRAPE = "#FFC93C", "#FF6B5E", "#4CC38A", "#4D9DF7", "#8B7FF0", "#FF9B3D", "#F57AC0", "#5B4BDB"

# (raw screenshot, caption, background, caption colour)
SHOTS = [
    ("1_home", "Train your ear,<br>one interval at a time", SUNSHINE, INK),
    ("2b_verdict", "Hear two notes.<br>Find the second one.", CORAL, INK),
    ("3_levels", "Five levels, from<br>C major to all twelve notes", SKY, INK),
    ("2c_chromatic", "Then every note,<br>black keys too", MINT, INK),
    ("4b_melody", "Find the notes of<br>real melodies", LILAC, "#FFFFFF"),
    ("5a_auto", "Auto mode:<br>practice hands-free", ORANGE, INK),
    ("6_piano", "A full 88-key piano<br>to play with", PINK, INK),
]

FONT_CSS = "".join(
    f"@font-face{{font-family:Poppins;font-weight:{w};src:url('{(FONT / f).as_uri()}')}}"
    for w, f in [(400, "poppins_regular.ttf"), (500, "poppins_medium.ttf"), (600, "poppins_semibold.ttf"), (700, "poppins_bold.ttf")]
)


def noodle_svg(size: int, background: bool = True) -> str:
    """The launcher icon as SVG, cropped to the 72-unit part a launcher shows."""
    fg = ET.parse(RES / "ic_launcher_foreground.xml").getroot()
    parts, defs = [], []
    for el in fg:
        if el.tag == "path":
            parts.append(f'<path d="{el.get(A+"pathData")}" stroke="{el.get(A+"strokeColor")}" stroke-width="{el.get(A+"strokeWidth")}" stroke-linecap="round" fill="none"/>')
        elif el.tag == "group":
            clip = el.find("clip-path").get(A + "pathData")
            p = el.find("path")
            defs.append(f'<clipPath id="c"><path d="{clip}"/></clipPath>')
            parts.append(f'<g clip-path="url(#c)"><path d="{p.get(A+"pathData")}" stroke="{p.get(A+"strokeColor")}" stroke-width="{p.get(A+"strokeWidth")}" stroke-linecap="round" fill="none"/></g>')
    bg = f'<rect x="0" y="0" width="108" height="108" fill="{SUNSHINE}"/>' if background else ""
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="18 18 72 72"><defs>{"".join(defs)}</defs>{bg}{"".join(parts)}</svg>'


def render(html: str, out: pathlib.Path, w: int, h: int) -> None:
    out.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile("w", suffix=".html", delete=False) as f:
        f.write(f"<!DOCTYPE html><html><head><meta charset='utf-8'><style>{FONT_CSS}html,body{{margin:0;width:{w}px;height:{h}px;overflow:hidden}}</style></head><body>{html}</body></html>")
    subprocess.run([CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1",
                    f"--window-size={w},{h}", f"--screenshot={out}", pathlib.Path(f.name).as_uri()],
                   check=True, capture_output=True)
    print("wrote", out.relative_to(ROOT))


def bars(n: int, w: int, h: int, gap: int) -> str:
    cols = [CORAL, SUNSHINE, MINT, SKY, LILAC, ORANGE, PINK, CORAL]
    return "".join(f'<div style="width:{w}px;height:{h}px;border-radius:{w//3}px;background:{cols[i % 8]};margin-right:{gap}px"></div>' for i in range(n))


def main() -> None:
    render(noodle_svg(512), STORE / "icon-512.png", 512, 512)

    render(f"""
<div style="width:1024px;height:500px;background:{SUNSHINE};position:relative;font-family:Poppins">
  <div style="position:absolute;left:40px;top:90px;width:320px;height:320px">{noodle_svg(320, background=False)}</div>
  <div style="position:absolute;left:380px;top:120px;color:{INK}">
    <div style="font-weight:700;font-size:92px;line-height:100px;letter-spacing:-2px">Note Noodle</div>
    <div style="font-weight:500;font-size:36px;line-height:48px;margin-top:6px">Interval ear training</div>
    <div style="display:flex;margin-top:34px;padding:16px;border-radius:28px;background:{GRAPE};width:max-content">{bars(8, 52, 92, 10)}</div>
  </div>
</div>""", STORE / "feature-graphic.png", 1024, 500)

    for i, (raw, caption, bg, fg) in enumerate(SHOTS, 1):
        img = (STORE / "raw" / f"{raw}.png").as_uri()
        render(f"""
<div style="width:1080px;height:1920px;background:{bg};position:relative;font-family:Poppins;overflow:hidden">
  <div style="position:absolute;top:110px;left:0;right:0;text-align:center;color:{fg};font-weight:700;font-size:72px;line-height:88px;letter-spacing:-1px">{caption}</div>
  <img src="{img}" style="position:absolute;left:180px;top:420px;width:720px;height:1600px;border-radius:56px;border:14px solid {INK};box-sizing:content-box;background:{CANVAS}">
</div>""", STORE / "screenshots" / f"{i:02d}-{raw.split('_', 1)[1]}.png", 1080, 1920)


if __name__ == "__main__":
    main()
