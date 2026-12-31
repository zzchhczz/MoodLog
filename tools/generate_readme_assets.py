#!/usr/bin/env python3
"""Generate MoodLog README/SVG banners (English + Russian) with no third-party dependencies."""
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"
ASSETS.mkdir(exist_ok=True)

FONTS = "'Segoe UI', -apple-system, BlinkMacSystemFont, 'Helvetica Neue', Arial, sans-serif"
MONO = "ui-monospace, 'JetBrains Mono', 'SF Mono', Consolas, monospace"
TEAL = "#15B790"
LIME = "#8CCD2A"
BLUE = "#56A7D7"
ORANGE = "#F78C1E"
RED = "#F12039"
MOUTH_INK = "#6C1313"
MOUTH_FILL = "#FF916E"
TONGUE = "#DB172E"


def face(level: int, cx: float, cy: float, r: float, idx: str) -> str:
    """SVG for the reference 1:1 mood face, centred at (cx, cy) with radius r."""
    color = {5: TEAL, 4: LIME, 3: BLUE, 2: ORANGE, 1: RED}[level]
    d = 2 * r
    ox, oy = cx - r, cy - r

    def X(v: float) -> float:
        return ox + v * d

    def Y(v: float) -> float:
        return oy + v * d

    sw = 0.034 * d
    eye_r = 0.0515 * d
    parts = [f'<circle cx="{cx:.1f}" cy="{cy:.1f}" r="{r:.1f}" fill="{color}"/>']

    if level == 5:
        # Closed happy eyes.
        for sx, ex in ((0.155, 0.267), (0.845, 0.733)):
            ctrl_x = 0.211 if sx < 0.5 else 0.789
            ctrl_y = 0.506
            parts.append(
                f'<path d="M{X(sx):.1f} {Y(0.592):.1f} Q{X(ctrl_x):.1f} {Y(ctrl_y):.1f} {X(ex):.1f} {Y(0.592):.1f}" '
                f'fill="none" stroke="#000" stroke-width="{sw:.2f}" stroke-linecap="round"/>'
            )
        # Open laughing mouth.
        clip = f"m{idx}"
        outer = (
            f"M{X(0.322):.1f} {Y(0.640):.1f} "
            f"C{X(0.365):.1f} {Y(0.632):.1f} {X(0.635):.1f} {Y(0.632):.1f} {X(0.678):.1f} {Y(0.640):.1f} "
            f"C{X(0.710):.1f} {Y(0.700):.1f} {X(0.660):.1f} {Y(0.842):.1f} {X(0.500):.1f} {Y(0.842):.1f} "
            f"C{X(0.340):.1f} {Y(0.842):.1f} {X(0.290):.1f} {Y(0.700):.1f} {X(0.322):.1f} {Y(0.640):.1f} Z"
        )
        inner = (
            f"M{X(0.350):.1f} {Y(0.668):.1f} "
            f"C{X(0.390):.1f} {Y(0.660):.1f} {X(0.610):.1f} {Y(0.660):.1f} {X(0.650):.1f} {Y(0.668):.1f} "
            f"C{X(0.678):.1f} {Y(0.716):.1f} {X(0.640):.1f} {Y(0.812):.1f} {X(0.500):.1f} {Y(0.812):.1f} "
            f"C{X(0.360):.1f} {Y(0.812):.1f} {X(0.322):.1f} {Y(0.716):.1f} {X(0.350):.1f} {Y(0.668):.1f} Z"
        )
        parts.append(f'<clipPath id="{clip}"><path d="{inner}"/></clipPath>')
        parts.append(f'<path d="{outer}" fill="{MOUTH_INK}"/>')
        parts.append(f'<path d="{inner}" fill="{MOUTH_FILL}"/>')
        parts.append(
            f'<ellipse cx="{X(0.5):.1f}" cy="{Y(0.809):.1f}" rx="{0.145 * d:.1f}" ry="{0.0675 * d:.1f}" '
            f'fill="{TONGUE}" clip-path="url(#{clip})"/>'
        )
    elif level == 1:
        # Scrunched > < eyes and little stress ticks.
        eye_sw = 0.038 * d
        for p in (
            ((0.20, 0.53), (0.30, 0.59)), ((0.20, 0.62), (0.30, 0.59)),
            ((0.80, 0.53), (0.70, 0.59)), ((0.80, 0.62), (0.70, 0.59)),
        ):
            parts.append(
                f'<line x1="{X(p[0][0]):.1f}" y1="{Y(p[0][1]):.1f}" x2="{X(p[1][0]):.1f}" y2="{Y(p[1][1]):.1f}" '
                f'stroke="#000" stroke-width="{eye_sw:.2f}" stroke-linecap="round"/>'
            )
        parts.append(
            f'<path d="M{X(0.236):.1f} {Y(0.382):.1f} Q{X(0.170):.1f} {Y(0.370):.1f} {X(0.171):.1f} {Y(0.438):.1f}" '
            f'fill="none" stroke="#000" stroke-width="{sw:.2f}" stroke-linecap="round"/>'
        )
        parts.append(
            f'<path d="M{X(0.764):.1f} {Y(0.382):.1f} Q{X(0.830):.1f} {Y(0.370):.1f} {X(0.829):.1f} {Y(0.438):.1f}" '
            f'fill="none" stroke="#000" stroke-width="{sw:.2f}" stroke-linecap="round"/>'
        )
        parts.append(
            f'<path d="M{X(0.372):.1f} {Y(0.756):.1f} Q{X(0.500):.1f} {Y(0.550):.1f} {X(0.628):.1f} {Y(0.756):.1f}" '
            f'fill="none" stroke="{MOUTH_INK}" stroke-width="{sw:.2f}" stroke-linecap="round"/>'
        )
    else:
        # Dot eyes.
        for ex in (0.237, 0.763):
            parts.append(f'<circle cx="{X(ex):.1f}" cy="{Y(0.5865):.1f}" r="{eye_r:.1f}" fill="#000"/>')
        if level == 4:
            parts.append(
                f'<path d="M{X(0.400):.1f} {Y(0.673):.1f} Q{X(0.500):.1f} {Y(0.734):.1f} {X(0.600):.1f} {Y(0.673):.1f}" '
                f'fill="none" stroke="{MOUTH_INK}" stroke-width="{sw:.2f}" stroke-linecap="round"/>'
            )
        elif level == 3:
            parts.append(
                f'<line x1="{X(0.365):.1f}" y1="{Y(0.689):.1f}" x2="{X(0.635):.1f}" y2="{Y(0.689):.1f}" '
                f'stroke="{MOUTH_INK}" stroke-width="{sw:.2f}" stroke-linecap="round"/>'
            )
        else:  # level 2 worried
            for sx, ex in ((0.160, 0.242), (0.840, 0.758)):
                cx_ = 0.201 if sx < 0.5 else 0.799
                parts.append(
                    f'<path d="M{X(sx):.1f} {Y(0.419):.1f} Q{X(cx_):.1f} {Y(0.359):.1f} {X(ex):.1f} {Y(0.419):.1f}" '
                    f'fill="none" stroke="#000" stroke-width="{sw:.2f}" stroke-linecap="round"/>'
                )
            parts.append(
                f'<path d="M{X(0.372):.1f} {Y(0.756):.1f} Q{X(0.500):.1f} {Y(0.550):.1f} {X(0.628):.1f} {Y(0.756):.1f}" '
                f'fill="none" stroke="{MOUTH_INK}" stroke-width="{sw:.2f}" stroke-linecap="round"/>'
            )
    return "\n".join(parts)


def build_hero(lang: str) -> str:
    ru = lang == "ru"
    aria = ("MoodLog — личный дневник настроения в стилях Минимализм, Liquid Glass и Frosted Glass" if ru
            else "MoodLog — a private mood diary with Minimalism, Liquid Glass and Frosted Glass styles")
    label = "ANDROID · ДНЕВНИК НАСТРОЕНИЯ · GPLv3" if ru else "ANDROID · MOOD DIARY · GPLv3"
    tagline1 = "Три стиля. Десять палитр." if ru else "Three styles. Ten palettes."
    tagline2 = "Смайлики 1:1. Максимум настроек." if ru else "1:1 mood faces. Maximum customization."
    style_pill = "Минимализм · Liquid Glass · Frosted Glass" if ru else "Minimalism · Liquid Glass · Frosted Glass"
    faces_caption = "СМАЙЛИКИ НАСТРОЕНИЯ · 1:1" if ru else "MOOD FACES · 1:1"
    mini_labels = ("Минимализм", "Liquid", "Frosted") if ru else ("Minimalism", "Liquid", "Frosted")

    # Right card.
    cx0, cy0, cw, ch = 812, 64, 414, 472
    card = (
        f'<g filter="url(#hdrop)" clip-path="url(#hround)">'
        f'<rect x="{cx0}" y="{cy0}" width="{cw}" height="{ch}" rx="42" fill="#0B0F1F" fill-opacity=".64" '
        f'stroke="url(#gglassStroke)" stroke-width="1.4"/>'
        f'<rect x="{cx0}" y="{cy0}" width="{cw}" height="{ch}" rx="42" fill="url(#gglass)"/>'
        f'</g>'
    )
    # Five faces across the top of the card.
    faces = []
    fc_y = cy0 + 100
    xs = [cx0 + 60 + i * 73.5 for i in range(5)]
    for i, (lvl, x) in enumerate(zip((5, 4, 3, 2, 1), xs)):
        faces.append(face(lvl, x, fc_y, 29, f"h{i}"))
    faces_svg = "\n".join(faces)
    caption = (
        f'<text x="{cx0 + 30}" y="{cy0 + 178}" font-family="{MONO}" font-size="15" letter-spacing="1.5" '
        f'fill="#8D99B8">{faces_caption}</text>'
    )

    # Three mini style tiles.
    tiles = []
    tile_y = cy0 + 208
    tile_w, tile_h = 110, 170
    tile_xs = [cx0 + 30, cx0 + 152, cx0 + 274]
    previews = [
        # minimal
        f'<rect x="{tile_xs[0]}" y="{tile_y}" width="{tile_w}" height="{tile_h}" rx="20" fill="#0A0A0F" stroke="#FFFFFF" stroke-opacity=".16"/>'
        f'<text x="{tile_xs[0] + 14}" y="{tile_y + 34}" font-family="Georgia, serif" font-size="18" font-weight="600" fill="#F5F5F7">07:00</text>'
        f'<circle cx="{tile_xs[0] + 88}" cy="{tile_y + 27}" r="7" fill="#FF3B5C"/>'
        f'<rect x="{tile_xs[0] + 14}" y="{tile_y + 56}" width="70" height="4" rx="2" fill="#FFFFFF" fill-opacity=".15"/>'
        f'<rect x="{tile_xs[0] + 14}" y="{tile_y + 68}" width="48" height="4" rx="2" fill="#FFFFFF" fill-opacity=".09"/>'
        f'<rect x="{tile_xs[0] + 14}" y="{tile_y + 128}" width="20" height="22" rx="7" fill="#FF3B5C"/>'
        + "".join(
            f'<rect x="{tile_xs[0] + 40 + i * 17}" y="{tile_y + 128}" width="11" height="22" rx="5" fill="#FFFFFF" fill-opacity=".1"/>'
            for i in range(3)
        ),
        # liquid
        f'<rect x="{tile_xs[1]}" y="{tile_y}" width="{tile_w}" height="{tile_h}" rx="20" fill="url(#lqbg)" stroke="#FFFFFF" stroke-opacity=".3"/>'
        f'<circle cx="{tile_xs[1] + 86}" cy="{tile_y + 20}" r="48" fill="#5FD8FF" fill-opacity=".35"/>'
        f'<circle cx="{tile_xs[1] + 16}" cy="{tile_y + 156}" r="44" fill="#A78BFA" fill-opacity=".38"/>'
        f'<rect x="{tile_xs[1] + 12}" y="{tile_y + 46}" width="86" height="92" rx="16" fill="#FFFFFF" fill-opacity=".12" stroke="#FFFFFF" stroke-opacity=".4"/>'
        f'<text x="{tile_xs[1] + 22}" y="{tile_y + 76}" font-family="Georgia, serif" font-size="16" font-weight="600" fill="#FFFFFF">07:00</text>'
        f'<rect x="{tile_xs[1] + 22}" y="{tile_y + 102}" width="18" height="8" rx="4" fill="#FFFFFF" fill-opacity=".35"/>'
        f'<rect x="{tile_xs[1] + 45}" y="{tile_y + 102}" width="18" height="8" rx="4" fill="#FFFFFF" fill-opacity=".28"/>'
        f'<rect x="{tile_xs[1] + 68}" y="{tile_y + 102}" width="18" height="8" rx="4" fill="#FFFFFF" fill-opacity=".21"/>',
        # frost
        f'<rect x="{tile_xs[2]}" y="{tile_y}" width="{tile_w}" height="{tile_h}" rx="20" fill="url(#frbg)" stroke="#FFFFFF" stroke-opacity=".9"/>'
        f'<circle cx="{tile_xs[2] + 84}" cy="{tile_y + 20}" r="48" fill="#BFD3FF" fill-opacity=".6"/>'
        f'<circle cx="{tile_xs[2] + 16}" cy="{tile_y + 156}" r="44" fill="#D9C6FF" fill-opacity=".55"/>'
        f'<rect x="{tile_xs[2] + 12}" y="{tile_y + 46}" width="86" height="92" rx="16" fill="#FFFFFF" fill-opacity=".6" stroke="#FFFFFF" stroke-width="1.4"/>'
        f'<text x="{tile_xs[2] + 22}" y="{tile_y + 76}" font-family="{FONTS}" font-size="16" font-weight="600" fill="#0F1320">07:00</text>'
        f'<rect x="{tile_xs[2] + 22}" y="{tile_y + 102}" width="18" height="8" rx="4" fill="#0F1320" fill-opacity=".16"/>'
        f'<rect x="{tile_xs[2] + 45}" y="{tile_y + 102}" width="18" height="8" rx="4" fill="#0F1320" fill-opacity=".11"/>'
        f'<rect x="{tile_xs[2] + 68}" y="{tile_y + 102}" width="18" height="8" rx="4" fill="#0F1320" fill-opacity=".06"/>',
    ]
    tile_labels = "".join(
        f'<text x="{tile_xs[i] + tile_w / 2:.1f}" y="{tile_y + tile_h + 24}" text-anchor="middle" '
        f'font-family="{FONTS}" font-size="14" font-weight="600" fill="#C6D0E8">{mini_labels[i]}</text>'
        for i in range(3)
    )

    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="1280" height="600" viewBox="0 0 1280 600" fill="none" role="img" aria-label="{aria}">
<defs>
<linearGradient id="hbg" x1="0" y1="0" x2="1" y2="1">
  <stop offset="0" stop-color="#0B1026"/><stop offset=".52" stop-color="#070A16"/><stop offset="1" stop-color="#04050B"/>
</linearGradient>
<linearGradient id="gglass" x1="0" y1="0" x2="0" y2="1">
  <stop offset="0" stop-color="#fff" stop-opacity=".10"/><stop offset="1" stop-color="#fff" stop-opacity=".025"/>
</linearGradient>
<linearGradient id="gglassStroke" x1="0" y1="0" x2="0" y2="1">
  <stop offset="0" stop-color="#fff" stop-opacity=".55"/><stop offset=".32" stop-color="#fff" stop-opacity=".10"/><stop offset="1" stop-color="#fff" stop-opacity=".22"/>
</linearGradient>
<linearGradient id="htitle" gradientUnits="userSpaceOnUse" x1="60" y1="150" x2="560" y2="260">
  <stop offset="0" stop-color="#fff"/><stop offset=".6" stop-color="#F8FAFF"/><stop offset="1" stop-color="#FF8A9A"/>
</linearGradient>
<linearGradient id="lqbg" x1="0" y1="0" x2="1" y2="1">
  <stop offset="0" stop-color="#0A1028"/><stop offset=".55" stop-color="#1B2454"/><stop offset="1" stop-color="#3A2A6A"/>
</linearGradient>
<linearGradient id="frbg" x1="0" y1="0" x2="1" y2="1">
  <stop offset="0" stop-color="#F6F8FE"/><stop offset="1" stop-color="#D7E2F5"/>
</linearGradient>
<filter id="hblur" x="-80%" y="-80%" width="260%" height="260%"><feGaussianBlur stdDeviation="78"/></filter>
<filter id="hdrop" x="-25%" y="-25%" width="150%" height="165%">
  <feGaussianBlur in="SourceAlpha" stdDeviation="9" result="b"/>
  <feOffset in="b" dx="0" dy="12" result="o"/>
  <feFlood flood-color="#000" flood-opacity=".55" result="c"/>
  <feComposite in="c" in2="o" operator="in" result="s"/>
  <feMerge><feMergeNode in="s"/><feMergeNode in="SourceGraphic"/></feMerge>
</filter>
<clipPath id="hround"><rect x="0" y="0" width="1280" height="600" rx="28"/></clipPath>
</defs>
<rect width="1280" height="600" rx="28" fill="url(#hbg)"/>
<g clip-path="url(#hround)">
  <circle cx="1110" cy="40" r="260" fill="#FF3B5C" opacity=".28" filter="url(#hblur)"><animate attributeName="opacity" values=".24;.38;.24" dur="8s" repeatCount="indefinite"/></circle>
  <circle cx="80" cy="520" r="230" fill="#7C3AED" opacity=".24" filter="url(#hblur)"><animate attributeName="opacity" values=".20;.34;.20" dur="10s" begin="1s" repeatCount="indefinite"/></circle>
  <circle cx="720" cy="620" r="240" fill="#22D3EE" opacity=".16" filter="url(#hblur)"/>
  <rect x="16" y="16" width="1248" height="568" rx="24" fill="url(#gglass)" stroke="url(#gglassStroke)" stroke-width="1.4"/>
  <rect x="58" y="17.5" width="480" height="1.4" rx=".7" fill="#fff" opacity=".38"/>
</g>
<text x="64" y="100" font-family="{MONO}" font-size="21" letter-spacing="2.4" fill="#FF8A9A">{label}</text>
<g filter="url(#hdrop)">
  <text x="58" y="226" font-family="{FONTS}" font-size="108" font-weight="800" letter-spacing="-2.5" fill="url(#htitle)">MoodLog</text>
</g>
<circle cx="622" cy="184" r="10" fill="#FF3B5C"/>
<text x="64" y="300" font-family="{FONTS}" font-size="39" fill="#C6D0E8">{tagline1}</text>
<text x="64" y="348" font-family="{FONTS}" font-size="39" fill="#C6D0E8">{tagline2}</text>
<rect x="64" y="390" width="126" height="46" rx="23" fill="#FF3B5C" fill-opacity=".16" stroke="#FF3B5C" stroke-opacity=".55" stroke-width="1.2"/>
<text x="127" y="421" text-anchor="middle" font-family="{FONTS}" font-size="22" font-weight="600" fill="#FFB3C1">v2.0.0</text>
<rect x="202" y="390" width="154" height="46" rx="23" fill="#fff" fill-opacity=".055" stroke="#fff" stroke-opacity=".14" stroke-width="1.2"/>
<circle cx="224" cy="413" r="5" fill="#15B790"/>
<text x="240" y="421" font-family="{FONTS}" font-size="21" fill="#F8FAFF">1:1 faces</text>
<rect x="368" y="390" width="188" height="46" rx="23" fill="#fff" fill-opacity=".055" stroke="#fff" stroke-opacity=".14" stroke-width="1.2"/>
<circle cx="390" cy="413" r="5" fill="#F78C1E"/>
<text x="406" y="421" font-family="{FONTS}" font-size="21" fill="#F8FAFF">10 palettes</text>
<rect x="64" y="452" width="590" height="52" rx="26" fill="#fff" fill-opacity=".055" stroke="#fff" stroke-opacity=".14" stroke-width="1.2"/>
<circle cx="90" cy="478" r="6" fill="#FF3B5C"/>
<circle cx="110" cy="478" r="6" fill="#A78BFA"/>
<circle cx="130" cy="478" r="6" fill="#22D3EE"/>
<text x="150" y="485" font-family="{FONTS}" font-size="21" fill="#F8FAFF">{style_pill}</text>
<text x="64" y="546" font-family="{MONO}" font-size="16" letter-spacing="1.6" fill="#8D99B8">KOTLIN 2.0.21 · JETPACK COMPOSE · ANDROID 8.0+ · GPL-3.0</text>
{card}
{faces_svg}
{caption}
{''.join(previews)}
{tile_labels}
</svg>
'''


DIVIDER = '''<svg xmlns="http://www.w3.org/2000/svg" width="1280" height="28" viewBox="0 0 1280 28" fill="none" role="img" aria-label="Divider">
<defs>
  <linearGradient id="dline" x1="0" y1="0" x2="1" y2="0">
    <stop offset="0" stop-color="#FF3B5C" stop-opacity="0"/>
    <stop offset=".18" stop-color="#FF3B5C" stop-opacity=".75"/>
    <stop offset=".5" stop-color="#A78BFA" stop-opacity=".85"/>
    <stop offset=".82" stop-color="#22D3EE" stop-opacity=".75"/>
    <stop offset="1" stop-color="#22D3EE" stop-opacity="0"/>
  </linearGradient>
</defs>
<rect x="0" y="13" width="1280" height="2" rx="1" fill="url(#dline)"/>
<circle cx="640" cy="14" r="5" fill="#FF3B5C"/>
<circle cx="640" cy="14" r="11" stroke="#FF8A9A" stroke-opacity=".35" stroke-width="1.2"/>
</svg>
'''

(ASSETS / "hero-en.svg").write_text(build_hero("en"), encoding="utf-8")
(ASSETS / "hero-ru.svg").write_text(build_hero("ru"), encoding="utf-8")
(ASSETS / "divider.svg").write_text(DIVIDER, encoding="utf-8")
print("Generated:", *(p.name for p in sorted(ASSETS.glob("*.svg"))))
