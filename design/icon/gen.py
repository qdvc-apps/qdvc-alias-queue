"""Generates ghost-with-@ app icon concepts as SVGs on Android's adaptive-icon
grid (108 x 108, with the safe zone a 66-unit circle in the middle), plus a
monochrome layer for each (Android 13+ themed icons use only its alpha).

Writes out/<id>.svg (full colour) and out/<id>-mono.svg, and a preview PNG.
"""
import os

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "out")
os.makedirs(OUT, exist_ok=True)

# Material Icons "alternate_email" (Apache 2.0), drawn in a 24-unit box.
AT = ("M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10h5v-2h-5c-4.34 0-8-3.66-8-8s3.66-8 8-8 "
      "8 3.66 8 8v1.43c0 .79-.71 1.57-1.5 1.57s-1.5-.78-1.5-1.57V12c0-2.76-2.24-5-5-5"
      "s-5 2.24-5 5 2.24 5 5 5c1.38 0 2.64-.56 3.54-1.47.65.89 1.77 1.47 2.96 1.47 "
      "1.97 0 3.5-1.6 3.5-3.57V12c0-5.52-4.48-10-10-10zm0 13c-1.66 0-3-1.34-3-3s1.34-3 "
      "3-3 3 1.34 3 3-1.34 3-3 3z")


def at(cx, cy, size, fill, extra=""):
    s = size / 24
    return (f'<path d="{AT}" fill="{fill}" {extra} '
            f'transform="translate({cx - 12 * s:.2f},{cy - 12 * s:.2f}) scale({s:.4f})"/>')


def ghost_d(cx, top, w, h, waves=3, amp=4.5):
    r = w / 2
    x0, x1, bot = cx - r, cx + r, top + h
    seg = w / (2 * waves)
    hem = f"q{-seg / 2:.2f},{amp} {-seg:.2f},0 " + f"t{-seg:.2f},0 " * (2 * waves - 1)
    return f"M{x0:.2f},{top + r:.2f} A{r:.2f},{r:.2f} 0 0 1 {x1:.2f},{top + r:.2f} V{bot:.2f} {hem}Z"


def ellipse_d(cx, cy, rx, ry):
    # An ellipse as a path, so it can join an even-odd cut-out.
    return (f"M{cx - rx:.2f},{cy:.2f} a{rx},{ry} 0 1 0 {2 * rx},0 a{rx},{ry} 0 1 0 {-2 * rx},0Z")


def at_d(cx, cy, size):
    """The @ as path data placed at (cx, cy), for even-odd cut-outs."""
    import re
    s = size / 24
    ox, oy = cx - 12 * s, cy - 12 * s
    # Only absolute M/C/V/H... appear at the start; the glyph uses relative
    # commands after its first point, so scaling numbers and offsetting the
    # absolute ones is enough. Done properly: tokenise and transform.
    tokens = re.findall(r"[A-Za-z]|-?\d*\.?\d+", AT)
    out, cmd, args = [], None, []

    def flush():
        if cmd is None:
            return
        n = {"M": 2, "m": 2, "C": 6, "c": 6, "S": 4, "s": 4, "H": 1, "h": 1,
             "V": 1, "v": 1, "L": 2, "l": 2, "Z": 0, "z": 0}[cmd]
        if n == 0:
            out.append(cmd)
            return
        for i in range(0, len(args), n):
            chunk = args[i:i + n]
            vals = []
            for j, v in enumerate(chunk):
                v *= s
                if cmd.isupper():
                    if cmd == "H":
                        v += ox
                    elif cmd == "V":
                        v += oy
                    else:
                        v += ox if j % 2 == 0 else oy
                vals.append(f"{v:.3f}")
            out.append(cmd + " ".join(vals))

    for t in tokens:
        if t.isalpha():
            flush()
            cmd, args = t, []
        else:
            args.append(float(t))
    flush()
    return " ".join(out)


SCALE = 0.8  # keeps the character inside the launcher's 66-unit safe circle


def svg(body, defs=""):
    # The first element is the full-bleed background (if any); everything after
    # it is the character, scaled about the centre.
    if body.startswith("<rect width=\"108\""):
        cut = body.index("/>") + 2
        bg, fg = body[:cut], body[cut:]
    else:
        bg, fg = "", body
    g = f'<g transform="translate(54 54) scale({SCALE}) translate(-54 -54)">{fg}</g>'
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="108" height="108">'
            f"<defs>{defs}</defs>{bg}{g}</svg>")


def sparkle(x, y, r, fill, op=1.0):
    return (f'<path d="M{x},{y - r} Q{x},{y} {x + r},{y} Q{x},{y} {x},{y + r} '
            f'Q{x},{y} {x - r},{y} Q{x},{y} {x},{y - r}Z" fill="{fill}" opacity="{op}"/>')


concepts = []

# --- A: Boo ------------------------------------------------------------------ #
g = ghost_d(54, 24, 46, 54)
A = svg(
    '<rect width="108" height="108" fill="#2E5E9E"/>'
    + sparkle(28, 30, 4, "#FFFFFF", .7) + sparkle(82, 76, 3, "#FFFFFF", .5)
    + f'<path d="{g}" fill="#FFFFFF"/>'
    + '<ellipse cx="45" cy="44" rx="3.2" ry="4.2" fill="#1A2340"/>'
    + '<ellipse cx="63" cy="44" rx="3.2" ry="4.2" fill="#1A2340"/>'
    + '<circle cx="46" cy="42.5" r="1.1" fill="#FFFFFF"/><circle cx="64" cy="42.5" r="1.1" fill="#FFFFFF"/>'
    + '<ellipse cx="39.5" cy="51.5" rx="3.6" ry="2" fill="#FF9BB0" opacity=".85"/>'
    + '<ellipse cx="68.5" cy="51.5" rx="3.6" ry="2" fill="#FF9BB0" opacity=".85"/>'
    + at(54, 63, 18, "#2E5E9E")
)
A_mono = svg(f'<path fill-rule="evenodd" fill="#000" d="{g} {ellipse_d(45, 44, 3.2, 4.2)} '
             f'{ellipse_d(63, 44, 3.2, 4.2)} {at_d(54, 63, 18)}"/>')
concepts.append(("a-boo", "Boo", A, A_mono, "#2E5E9E"))

# --- B: Peekaboo ------------------------------------------------------------- #
g = ghost_d(54, 21, 40, 52)
B = svg(
    '<rect width="108" height="108" fill="#5B4BC4"/>'
    + sparkle(30, 28, 3.5, "#FFE08A", .9) + sparkle(80, 34, 2.5, "#FFFFFF", .6)
    + '<rect x="28" y="54" width="52" height="30" rx="3" fill="#D9A93F"/>'
    + f'<path d="{g}" fill="#FFFFFF"/>'
    + '<ellipse cx="47" cy="38" rx="2.8" ry="3.7" fill="#2A2160"/>'
    + '<ellipse cx="61" cy="38" rx="2.8" ry="3.7" fill="#2A2160"/>'
    + '<circle cx="47.9" cy="36.7" r="1" fill="#FFFFFF"/><circle cx="61.9" cy="36.7" r="1" fill="#FFFFFF"/>'
    + '<ellipse cx="42" cy="44" rx="3" ry="1.7" fill="#FF9BB0" opacity=".85"/>'
    + '<ellipse cx="66" cy="44" rx="3" ry="1.7" fill="#FF9BB0" opacity=".85"/>'
    + at(54, 51.5, 13, "#5B4BC4")
    + '<path d="M28,58 L54,72 L80,58 V81 a3,3 0 0 1 -3,3 H31 a3,3 0 0 1 -3,-3 Z" fill="#FFE08A"/>'
    + '<ellipse cx="36.5" cy="62" rx="3.4" ry="2.3" fill="#FFFFFF" transform="rotate(28 36.5 62)"/>'
    + '<ellipse cx="71.5" cy="62" rx="3.4" ry="2.3" fill="#FFFFFF" transform="rotate(-28 71.5 62)"/>'
)
B_mono = svg(
    f'<path fill-rule="evenodd" fill="#000" d="{ghost_d(54, 21, 40, 33.5, waves=3, amp=0)} '
    f'{ellipse_d(47, 38, 2.8, 3.7)} {ellipse_d(61, 38, 2.8, 3.7)} {at_d(54, 51.5, 13)}"/>'
    '<path d="M28,58 L54,72 L80,58 V81 a3,3 0 0 1 -3,3 H31 a3,3 0 0 1 -3,-3 Z" fill="#000"/>'
)
concepts.append(("b-peekaboo", "Peekaboo", B, B_mono, "#5B4BC4"))

# --- C: The queue ------------------------------------------------------------ #
g3, g2, g1 = ghost_d(73, 36, 24, 30, amp=3), ghost_d(64, 30, 32, 40, amp=3.6), ghost_d(47, 24, 40, 52)
C = svg(
    '<rect width="108" height="108" fill="#0F766E"/>'
    + f'<path d="{g3}" fill="#FFFFFF" opacity=".35"/>'
    + '<circle cx="70" cy="46" r="1.3" fill="#0F766E"/><circle cx="77" cy="46" r="1.3" fill="#0F766E"/>'
    + f'<path d="{g2}" fill="#FFFFFF" opacity=".62"/>'
    + '<circle cx="66" cy="43" r="1.7" fill="#0B4F4A"/><circle cx="74" cy="43" r="1.7" fill="#0B4F4A"/>'
    + f'<path d="{g1}" fill="#FFFFFF"/>'
    + '<ellipse cx="40" cy="43" rx="2.9" ry="3.8" fill="#0B3B37"/>'
    + '<ellipse cx="54" cy="43" rx="2.9" ry="3.8" fill="#0B3B37"/>'
    + '<circle cx="40.9" cy="41.6" r="1" fill="#FFFFFF"/><circle cx="54.9" cy="41.6" r="1" fill="#FFFFFF"/>'
    + '<ellipse cx="35" cy="50" rx="3.2" ry="1.8" fill="#FF9BB0" opacity=".85"/>'
    + '<ellipse cx="59" cy="50" rx="3.2" ry="1.8" fill="#FF9BB0" opacity=".85"/>'
    + at(47, 61, 16, "#0F766E")
)
C_mono = svg(
    f'<path d="{g3}" fill="#000" opacity=".35"/><path d="{g2}" fill="#000" opacity=".6"/>'
    f'<path fill-rule="evenodd" fill="#000" d="{g1} {ellipse_d(40, 43, 2.9, 3.8)} '
    f'{ellipse_d(54, 43, 2.9, 3.8)} {at_d(47, 61, 16)}"/>'
)
concepts.append(("c-queue", "The queue", C, C_mono, "#0F766E"))

# --- D: Incognito ------------------------------------------------------------ #
g = ghost_d(54, 24, 46, 54)
D = svg(
    '<rect width="108" height="108" fill="#F59E0B"/>'
    + f'<path d="{g}" fill="#FFFFFF"/>'
    + '<path d="M31,41 l-6,-4 l1,9 Z M77,41 l6,-4 l-1,9 Z" fill="#1F2937"/>'
    + '<rect x="31" y="37" width="46" height="13" rx="6.5" fill="#1F2937"/>'
    + '<ellipse cx="45" cy="43.5" rx="4.6" ry="3.4" fill="#FFFFFF"/>'
    + '<ellipse cx="63" cy="43.5" rx="4.6" ry="3.4" fill="#FFFFFF"/>'
    + '<circle cx="45.8" cy="44" r="1.9" fill="#1F2937"/><circle cx="63.8" cy="44" r="1.9" fill="#1F2937"/>'
    + '<path d="M49,57 q5,3.5 10,0" stroke="#1F2937" stroke-width="1.8" fill="none" stroke-linecap="round"/>'
    + at(54, 67, 14, "#F59E0B")
)
D_mono = svg(
    f'<path fill-rule="evenodd" fill="#000" d="{g} {ellipse_d(45, 43.5, 4.6, 3.4)} '
    f'{ellipse_d(63, 43.5, 4.6, 3.4)} {at_d(54, 67, 14)}"/>'
    '<path d="M31,41 l-6,-4 l1,9 Z M77,41 l6,-4 l-1,9 Z" fill="#000"/>'
    '<circle cx="45.8" cy="44" r="1.9" fill="#000"/><circle cx="63.8" cy="44" r="1.9" fill="#000"/>'
)
concepts.append(("d-incognito", "Incognito", D, D_mono, "#F59E0B"))

# --- E: Big @ cut-out -------------------------------------------------------- #
g = ghost_d(54, 21, 50, 62, amp=5)
cut = f"{g} {at_d(54, 60, 26)}"
E = svg(
    '<rect width="108" height="108" fill="url(#eg)"/>'
    + f'<path fill-rule="evenodd" d="{cut}" fill="#FFFFFF"/>'
    + '<ellipse cx="47" cy="37" rx="2.7" ry="3.5" fill="#312E81"/>'
    + '<ellipse cx="61" cy="37" rx="2.7" ry="3.5" fill="#312E81"/>',
    defs='<linearGradient id="eg" x1="0" y1="0" x2="1" y2="1">'
         '<stop offset="0" stop-color="#4F46E5"/><stop offset="1" stop-color="#9333EA"/></linearGradient>'
)
E_mono = svg(f'<path fill-rule="evenodd" fill="#000" d="{cut} {ellipse_d(47, 37, 2.7, 3.5)} '
             f'{ellipse_d(61, 37, 2.7, 3.5)}"/>')
concepts.append(("e-cutout", "Cut-out", E, E_mono, "#4F46E5"))

# --- F: Night glow ----------------------------------------------------------- #
g = ghost_d(54, 25, 44, 52)
F = svg(
    '<rect width="108" height="108" fill="#111318"/>'
    + '<circle cx="54" cy="52" r="36" fill="url(#fg)"/>'
    + sparkle(29, 31, 3.5, "#A8C8FF", .9) + sparkle(80, 28, 2.4, "#FFFFFF", .7)
    + sparkle(82, 74, 3, "#A8C8FF", .6)
    + f'<path d="{g}" fill="#EAF1FF"/>'
    + '<ellipse cx="46" cy="45" rx="3" ry="4" fill="#111318"/>'
    + '<ellipse cx="62" cy="45" rx="3" ry="4" fill="#111318"/>'
    + '<circle cx="46.9" cy="43.6" r="1.1" fill="#FFFFFF"/><circle cx="62.9" cy="43.6" r="1.1" fill="#FFFFFF"/>'
    + '<ellipse cx="54" cy="53" rx="2" ry="1.4" fill="#111318"/>'
    + at(54, 64, 15, "#2E5E9E"),
    defs='<radialGradient id="fg"><stop offset="0" stop-color="#A8C8FF" stop-opacity=".55"/>'
         '<stop offset="1" stop-color="#A8C8FF" stop-opacity="0"/></radialGradient>'
)
F_mono = svg(f'<path fill-rule="evenodd" fill="#000" d="{g} {ellipse_d(46, 45, 3, 4)} '
             f'{ellipse_d(62, 45, 3, 4)} {ellipse_d(54, 53, 2, 1.4)} {at_d(54, 64, 15)}"/>')
concepts.append(("f-glow", "Night glow", F, F_mono, "#111318"))

for cid, name, full, mono, _ in concepts:
    open(os.path.join(OUT, f"{cid}.svg"), "w").write(full)
    open(os.path.join(OUT, f"{cid}-mono.svg"), "w").write(mono)

if __name__ == "__main__":
    # Preview sheet: each concept masked to a circle at 192px and 48px, plus its
    # monochrome layer tinted as Android's themed icons would.
    import cairosvg
    from PIL import Image, ImageDraw
    cell = 230
    sheet = Image.new("RGB", (cell * len(concepts), 330), "#F4F4F6")
    for i, (cid, name, full, mono, _) in enumerate(concepts):
        for size, (x, y) in ((192, (19, 10)), (48, (19, 214))):
            png = cairosvg.svg2png(bytestring=full.encode(), output_width=size, output_height=size)
            im = Image.open(__import__("io").BytesIO(png)).convert("RGBA")
            # Launchers show the middle ~72/108 of the canvas, masked.
            crop = int(size * 18 / 108)
            im = im.crop((crop, crop, size - crop, size - crop)).resize((size, size))
            m = Image.new("L", (size, size), 0)
            ImageDraw.Draw(m).ellipse((0, 0, size - 1, size - 1), fill=255)
            sheet.paste(im, (i * cell + x, y), m)
        png = cairosvg.svg2png(bytestring=mono.replace('#000', '#2E4A7A').encode(), output_width=96, output_height=96)
        im = Image.open(__import__("io").BytesIO(png)).convert("RGBA")
        crop = 16
        im = im.crop((crop, crop, 96 - crop, 96 - crop)).resize((96, 96))
        bg = Image.new("RGBA", (96, 96), "#DCE6F5")
        bg.alpha_composite(im)
        m = Image.new("L", (96, 96), 0)
        ImageDraw.Draw(m).ellipse((0, 0, 95, 95), fill=255)
        sheet.paste(bg, (i * cell + 100, 214), m)
    sheet.save(os.path.join(OUT, "preview.png"))
    print("wrote", OUT)
