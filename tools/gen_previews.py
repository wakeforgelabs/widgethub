#!/usr/bin/env python3
"""
Generate every widget's previewImage PNG from the SAME rendering rules as
the live widget code (WidgetUtils draw functions + provider refresh() +
layout text sizes/colours), on a fully transparent background.

Why this exists: the old previews were hand-made images with a pastel
watercolour background baked in, a single clock hand, a fake song title,
etc. The picker showed those; the home screen showed the real (transparent)
widget — "kuch widgets dikhte kuch aur hain, aur jab add karo to dusri
tarah ke aate hain". These previews are generated from the real code, so
picker preview == home-screen widget. If the widget code changes, re-run
this script and the previews follow.

Fixed sample values (same for every preview, like a screenshot at 10:09):
  time 10:09:00, weather 28 deg Clear sky New Delhi, battery 85%,
  steps 4321 / 10000, countdown "Birthday" 42 days left, notes empty state,
  music empty state ("Tap to open your music app"), calendar December 2026.

Usage: python3 tools/gen_previews.py
Writes to app/src/main/res/drawable/preview_*.png (max 512px) and copies
the same files into previews/ for reference.
"""
import json
import math
import os
import shutil
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app/src/main/res/drawable")
PREVIEWS_DIR = os.path.join(ROOT, "previews")

ACCENT = (0xF2, 0x50, 0x0E, 255)      # WidgetHubPrefs.DEFAULT_ACCENT
INK = (0, 0, 0, 255)                   # WidgetUtils.inkColor()
INK2 = (0x55, 0x55, 0x55, 255)         # WidgetUtils.inkSecondary()
WHITE = (255, 255, 255, 255)
TRACK = (0, 0, 0, 51)                  # #33000000 ring track
ACCENT_LIGHT = (0xFF, 0x7A, 0x3D, 255)  # lighter orange (3D key gloss)
GREY_DISC = (0xBD, 0xBD, 0xBD, 255)     # off-state tool disc
DARK_DISC = (0x22, 0x22, 0x22, 255)     # dark tool disc (torch ON)
AMBER = (0xFF, 0xB3, 0x00, 255)         # vibrate / warning amber

REG = "/usr/share/fonts/truetype/noto/NotoSans-Regular.ttf"
BOLD = "/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf"
LIGHT = "/usr/share/fonts/truetype/noto/NotoSans-Light.ttf"
COND_BOLD = "/usr/share/fonts/truetype/noto/NotoSans-CondensedBold.ttf"
SERIF = "/usr/share/fonts/truetype/noto/NotoSerif-Regular.ttf"

# AOD palette (v1.4, v1.5): transparent faces, thin white, red accent
# only. (The old opaque-black canvas and navy blob fill are gone — v1.5
# removed every black background.)
AOD_RED = (0xE5, 0x39, 0x35, 255)
AOD_GREY = (0xAA, 0xAA, 0xAA, 255)
AOD_BLUE_GREY = (0x9F, 0xB3, 0xC0, 255)  # bold-condensed minute digits
AOD_CREAM = (0xFF, 0xF6, 0xE0, 255)      # hand-drawn digits
AOD_PILL = (0xC9, 0xD6, 0xE0, 255)       # hand-drawn pill / DECEMBER
AOD_BEIGE = (0xE8, 0xD8, 0xD0, 255)      # serif minute digits
AOD_NUM_GREY = (0xC9, 0xD2, 0xDC, 255)   # chunky numerals
AOD_DIM = (0x2E, 0x2E, 0x2E, 255)        # word-clock inactive words

# Glyph sheets (v1.8): the digit/word art for the hand-drawn, chunky and
# sage faces lives in app/src/main/assets/glyphs/ as sprite sheets plus
# glyph_index.json. These helpers are the PIL mirror of GlyphSheet.kt —
# same sheets, same rects, same top-left placement — so the preview PNGs
# are exactly what the live widget draws. Sheets are loaded at full
# resolution here (previews are the sharp reference); the Kotlin side
# decodes them at inSampleSize 2, which is still supersampled at live
# widget sizes.
GLYPH_DIR = os.path.join(ROOT, "app/src/main/assets/glyphs")
_glyph_index = None
_glyph_sheets = {}


def glyph_index():
    global _glyph_index
    if _glyph_index is None:
        with open(os.path.join(GLYPH_DIR, "glyph_index.json")) as f:
            _glyph_index = json.load(f)
    return _glyph_index


def glyph_img(sheet, name):
    """Cropped glyph bitmap from the sprite sheet (full resolution)."""
    idx = glyph_index()
    entry = idx[sheet]
    x, y, w, h = entry["glyphs"][name]
    if sheet not in _glyph_sheets:
        _glyph_sheets[sheet] = Image.open(
            os.path.join(GLYPH_DIR, entry["sheet"])).convert("RGBA")
    return _glyph_sheets[sheet].crop((x, y, x + w, y + h))


def glyph_width(sheet, name, height):
    idx = glyph_index()
    x, y, w, h = idx[sheet]["glyphs"][name]
    return height * w / h


def glyph_digits_width(sheet, text, height, gap=0):
    w = 0
    for ch in text:
        if ch.isdigit():
            w += glyph_width(sheet, "digit_" + ch, height) + gap
    return w - gap if text else 0


def draw_glyph_digits(img, sheet, text, height, x, y, gap=0):
    """Mirror of GlyphSheet.drawDigits: glyphs top-left at (x, y), each
    `height` tall. Returns the x just after the last glyph."""
    cx = x
    for ch in text:
        if not ch.isdigit():
            continue
        name = "digit_" + ch
        w = glyph_width(sheet, name, height)
        g = glyph_img(sheet, name)
        img.alpha_composite(
            g.resize((max(1, int(round(w))), int(round(height))), Image.LANCZOS),
            (int(round(cx)), int(round(y))))
        cx += w + gap
    return cx - gap


def draw_glyph_word(img, sheet, word, height, x, y):
    """Mirror of GlyphSheet.drawWord. Returns the x just after the word."""
    w = glyph_width(sheet, word, height)
    g = glyph_img(sheet, word)
    img.alpha_composite(
        g.resize((max(1, int(round(w))), int(round(height))), Image.LANCZOS),
        (int(round(x)), int(round(y))))
    return x + w


def draw_glyph_date_label(img, d, word_sheet, digit_sheet, day_short,
                          day_num, month_short, s, color, digit_color):
    """Mirror of WidgetUtils.drawDateLabelTopLeft: SAT, 5 Dec top left."""
    label_h = s * 0.054
    lx = s * 0.056
    lx = draw_glyph_word(img, word_sheet, day_short, label_h, lx, s * 0.056)
    comma_cx = lx + s * 0.008
    d.ellipse([comma_cx - s * 0.006, s * 0.094 - s * 0.006,
               comma_cx + s * 0.006, s * 0.094 + s * 0.006], fill=color)
    lx = comma_cx + s * 0.006 + s * 0.017
    lx = draw_glyph_digits(img, digit_sheet, day_num, s * 0.057, lx, s * 0.054)
    draw_glyph_word(img, word_sheet, month_short, label_h, lx + s * 0.017, s * 0.056)


def draw_glyph_date_line(img, d, sheet, day_short, day_num, month_short,
                         s, color):
    """Mirror of WidgetUtils.drawDateLineCentered: centred SAT . 5 DEC."""
    word_h = s * 0.0574
    digit_h = s * 0.0611
    gap = s * 0.0130
    dot_r = s * 0.0056
    total_w = (glyph_width(sheet, day_short, word_h) + gap +
               dot_r * 2 + gap +
               glyph_digits_width(sheet, day_num, digit_h) + gap +
               glyph_width(sheet, month_short, word_h))
    x = (s - total_w) / 2
    x = draw_glyph_word(img, sheet, day_short, word_h, x, s * 0.7685)
    x += gap
    d.ellipse([x, s * 0.8037 - dot_r, x + 2 * dot_r, s * 0.8037 + dot_r],
              fill=color)
    x += dot_r * 2 + gap
    x = draw_glyph_digits(img, sheet, day_num, digit_h, x, s * 0.7667)
    x += gap
    draw_glyph_word(img, sheet, month_short, word_h, x, s * 0.7685)


def draw_glyph_time(img, d, sheet, hour, minute, height, top_y, s, gap,
                    color, colon_color):
    """Mirror of WidgetUtils.drawDigitalTime: centred HH:MM row, the
    colon drawn as two solid dots."""
    dot_r = height / 16
    colon_w = height / 8 + height / 10
    total_w = (glyph_digits_width(sheet, hour, height, gap) + gap +
               colon_w + gap +
               glyph_digits_width(sheet, minute, height, gap))
    x = (s - total_w) / 2
    x = draw_glyph_digits(img, sheet, hour, height, x, top_y, gap=gap)
    x += gap
    d.ellipse([x, top_y + height * 0.25 - dot_r,
               x + 2 * dot_r, top_y + height * 0.25 + dot_r], fill=colon_color)
    d.ellipse([x, top_y + height * 0.75 - dot_r,
               x + 2 * dot_r, top_y + height * 0.75 + dot_r], fill=colon_color)
    x += colon_w + gap
    draw_glyph_digits(img, sheet, minute, height, x, top_y, gap=gap)


def font(px, bold=False):
    return ImageFont.truetype(BOLD if bold else REG, int(px))


def font_light(px):
    return ImageFont.truetype(LIGHT, int(px))


def font_cond(px):
    return ImageFont.truetype(COND_BOLD, int(px))


def font_serif(px):
    return ImageFont.truetype(SERIF, int(px))


def condensed_text(img, x, y, text, px, fill):
    """Draw condensed-bold text squeezed 0.72x horizontally (same as the
    Kotlin textScaleX = 0.72f in drawAodBoldCondensedDate). Returns the
    x position just after the drawn text, so the next word can follow it.
    (x, y) is the top-left; y is the text top, like anchor 'la'."""
    f = font_cond(px)
    w = int(img_draw_text_length(f, text) * 1.05) + 4
    h = int(px * 1.5)
    tmp = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    td = ImageDraw.Draw(tmp)
    # Soft dark shadow under condensed text (mirror of the Kotlin
    # setShadowLayer in the condensed() paint): dark copy composited
    # offset down-right first, then the real text on top.
    sh = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    sd = ImageDraw.Draw(sh)
    sd.text((0, 0), text, font=f, fill=(0, 0, 0, 170), anchor="la")
    sh = sh.resize((int(w * 0.72), h), Image.LANCZOS)
    img.alpha_composite(sh, (int(x) + 4, int(y) + 5))
    td.text((0, 0), text, font=f, fill=fill, anchor="la")
    tmp = tmp.resize((int(w * 0.72), h), Image.LANCZOS)
    img.alpha_composite(tmp, (int(x), int(y)))
    return x + int(w * 0.72)


def img_draw_text_length(f, text):
    """PIL textlength helper (draw.textlength needs a Draw object)."""
    probe = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
    return ImageDraw.Draw(probe).textlength(text, font=f)


def canvas(w, h):
    return Image.new("RGBA", (w, h), (0, 0, 0, 0))


def save(img, name):
    path = os.path.join(OUT, name)
    img.save(path, "PNG")
    shutil.copy(path, os.path.join(PREVIEWS_DIR, name))
    print(f"wrote {name} {img.size} RGBA")


def line(draw, x1, y1, x2, y2, fill, width):
    draw.line([(x1, y1), (x2, y2)], fill=fill, width=int(round(width)))


def hand(draw, cx, cy, angle_deg, length, width, color):
    a = math.radians(angle_deg)
    line(draw, cx, cy, cx + length * math.sin(a), cy - length * math.cos(a), color, width)


def analog_hands(draw, cx, cy, radius, hour_c, min_c, sec_c, hw, mw, sw,
                 hour=10, minute=9, second=0):
    """Same math as WidgetUtils.analogHands / drawLineClock at 10:09:00."""
    hand(draw, cx, cy, (hour % 12 + minute / 60.0) * 30.0, radius * 0.52, hw, hour_c)
    hand(draw, cx, cy, (minute + second / 60.0) * 6.0, radius * 0.78, mw, min_c)
    if sec_c is not None:
        hand(draw, cx, cy, second * 6.0, radius * 0.82, sw, sec_c)


def face_numbers(draw, cx, cy, radius, size, color):
    f = font(size, bold=True)
    for label, deg in (("12", 0), ("3", 90), ("6", 180), ("9", 270)):
        a = math.radians(deg)
        draw.text((cx + radius * math.sin(a), cy - radius * math.cos(a) + size * 0.35),
                  label, font=f, fill=color, anchor="mm")


def scallop_points(cx, cy, radius, bumps, depth, steps=360):
    pts = []
    for i in range(steps + 1):
        a = math.radians(i)
        wobble = 0.5 + 0.5 * math.cos(bumps * a)
        r = radius - depth * wobble
        pts.append((cx + r * math.sin(a), cy - r * math.cos(a)))
    return pts


def text_c(draw, x, y, s, f, fill, anchor="mm"):
    draw.text((x, y), s, font=f, fill=fill, anchor=anchor)


def aod_text(d, x, y, s, f, fill, anchor="mm"):
    """AOD text with a soft dark shadow underneath — PIL mirror of the
    Kotlin setShadowLayer in aodTextPaint (v1.5): translucent black copy
    offset down-right, then the real text on top."""
    d.text((x + 6, y + 6), s, font=f, fill=(0, 0, 0, 170), anchor=anchor)
    d.text((x, y), s, font=f, fill=fill, anchor=anchor)


# ------------------------------------------------------------------ clocks
def line_clock():
    s = 512
    img, d = canvas(s, s), None
    d = ImageDraw.Draw(img)
    cx = cy = s / 2
    radius = s * 0.44
    thin = s * 0.012
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius],
              outline=INK, width=int(round(thin * 1.4)))
    for i in range(12):
        a = math.radians(i * 30)
        long = i % 3 == 0
        r1 = radius - (s * 0.055 if long else s * 0.035)
        r2 = radius - s * 0.008
        line(d, cx + r1 * math.sin(a), cy - r1 * math.cos(a),
             cx + r2 * math.sin(a), cy - r2 * math.cos(a),
             INK, thin * 1.6 if long else thin)
    analog_hands(d, cx, cy, radius, INK, INK, ACCENT, thin * 2.2, thin * 1.6, thin * 0.9)
    d.ellipse([cx - thin * 1.6, cy - thin * 1.6, cx + thin * 1.6, cy + thin * 1.6], fill=INK)
    save(img, "preview_clock_line.png")


def date_day():
    """v1.3: 3D style draws a dark translucent shadow layer offset
    down-right behind each text (DateDayWidget.refresh)."""
    img = canvas(512, 256)
    d = ImageDraw.Draw(img)
    shadow = (0, 0, 0, 110)
    text_c(d, 259, 96, "Friday", font(90), shadow)
    text_c(d, 259, 196, "5 December 2026", font(42), shadow)
    text_c(d, 256, 92, "Friday", font(90), INK)
    text_c(d, 256, 192, "5 December 2026", font(42), INK2)
    save(img, "preview_date_day.png")


def pixel_signature():
    """v1.3: 3D style = real extrusion via drawExtrudedText. The old
    TextViews are gone — PixelSignatureWidget now draws a bitmap."""
    img = canvas(512, 512)
    f = font(204, bold=True)
    extruded_text(img, "10", 256, 140, f, ACCENT, anchor="mm", size_px=512)
    extruded_text(img, "09", 256, 372, f, ACCENT, anchor="mm", size_px=512)
    save(img, "preview_clock_pixel_signature.png")


def pixel_sig(name, fill, outline=None):
    """drawPixelSignature 3D: real extrusion (drawExtrudedText) — stacked
    darker layers down-right, soft shadow, gradient top face, white top
    highlight. The white outline (blue variant) is dropped in 3D, exactly
    like the Kotlin 3D branch, so `outline` is ignored here."""
    s = 512
    img = canvas(s, s)
    f = font(s * 0.40, bold=True)
    for text, y in (("10", s * 0.44), ("09", s * 0.86)):
        extruded_text(img, text, s / 2, y, f, fill, anchor="ms", size_px=s)
    save(img, name)


def pixel_sig_blue():
    pixel_sig("preview_pixel_sig_blue.png", (0x8A, 0xB8, 0xF5, 255), WHITE)


def pixel_sig_pink():
    pixel_sig("preview_pixel_sig_pink.png", (0xF2, 0xA9, 0xB8, 255))


def pixel_sig_white():
    pixel_sig("preview_pixel_sig_white.png", WHITE)


def pixel_sig_mint():
    pixel_sig("preview_pixel_sig_mint.png", (0x7F, 0xE0, 0xAE, 255))


def retro_pixel():
    """drawRetroPixelClock: stacked HH/MM as chunky square pixels from the
    5x7 DOT_FONT grid, amber phosphor, 3 darker extrusion layers (v1.3).
    Sample 10:09."""
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    glyphs = {
        "0": ["01110", "10001", "10011", "10101", "11001", "10001", "01110"],
        "1": ["00100", "01100", "00100", "00100", "00100", "00100", "01110"],
        "9": ["01110", "10001", "10001", "01111", "00001", "00010", "01100"],
    }
    amber = (0xFF, 0xB0, 0x00, 255)
    pitch = s * 0.062
    dot = pitch * 0.82
    half = dot / 2
    start_x = (s - 11 * pitch) / 2
    top_hour = s * 0.06
    top_min = top_hour + 7 * pitch + s * 0.05

    def draw_line(text, top_y, color, dx=0.0, dy=0.0):
        x = start_x + dx
        for ch in text:
            g = glyphs[ch]
            for row in range(7):
                for col in range(5):
                    if g[row][col] == "1":
                        cx = x + col * pitch
                        cy = top_y + row * pitch + dy
                        d.rectangle([cx - half, cy - half, cx + half, cy + half],
                                    fill=color)
            x += 6 * pitch

    # v1.3: 3 extrusion layers in darker amber, offset down-right
    # (drawRetroPixelClock), then the bright amber top face.
    def darker(factor):
        return (int(amber[0] * factor), int(amber[1] * factor),
                int(amber[2] * factor), 255)
    for i, factor in ((3, 0.45), (2, 0.62), (1, 0.78)):
        draw_line("10", top_hour, darker(factor), s * 0.006 * i, s * 0.006 * i)
        draw_line("09", top_min, darker(factor), s * 0.006 * i, s * 0.006 * i)
    draw_line("10", top_hour, amber)
    draw_line("09", top_min, amber)
    save(img, "preview_retro_pixel.png")


def activity():
    """Sample values: 4321/10000 steps = 43% ring, 4321 steps,
    4321 x 0.762 m = 3.29 km, 4321 x 0.04 = 173 kcal.
    Layout mirrors widget_activity.xml: ring on top, texts below."""
    s = 512
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Ring: same geometry as WidgetUtils.drawRing (stroke 0.045*512 = 23),
    # scaled to the top half like the live layout's fixed 200dp ring.
    cx, cy, radius, w = 256, 155, 125, 23
    box = [cx - radius, cy - radius, cx + radius, cy + radius]
    d.ellipse(box, outline=TRACK, width=w)
    d.arc(box, start=-90, end=-90 + 360 * (4321 / 10000), fill=ACCENT, width=w)
    d.text((256, 330), "4321 steps", font=font(62, bold=True), fill=INK, anchor="mm")
    d.text((256, 392), "3.29 km", font=font(44), fill=INK2, anchor="mm")
    d.text((256, 446), "173 kcal", font=font(44), fill=INK2, anchor="mm")
    save(img, "preview_activity.png")



def water_intake():
    img = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    ring(d, 256, 256, 200, 5 / 8, ACCENT)
    text_c(d, 256, 190, "5 / 8 glasses", font(44, bold=True), INK, anchor="mt")
    text_c(d, 256, 250, "1,250 ml", font(30), INK2, anchor="mt")
    # "+1 glass" orange pill
    label = "+1 glass"
    f = font(30, bold=True)
    w = d.textlength(label, font=f)
    x0, y0, x1, y1 = 256 - w / 2 - 34, 318, 256 + w / 2 + 34, 366
    d.rounded_rectangle([x0, y0, x1, y1], radius=20, fill=ACCENT)
    d.text((256 - w / 2, y0 + 8), label, font=f, fill=(255, 255, 255, 255))
    save(img, "preview_water_intake.png")


def screen_time():
    img = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # v2.0: Classic value is 36sp now (was 30sp) — bigger bold number.
    text_c(d, 256, 200, "3h 24m", font(96, bold=True), INK, anchor="mt")
    text_c(d, 256, 310, "screen time today", font(32), INK2, anchor="mt")
    save(img, "preview_screen_time.png")


def quick_dial():
    img = Image.new("RGBA", (512, 128), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Simple handset: thick arc + ear/mouth pieces, in accent, inside a circle
    cx, cy, r = 64, 64, 34
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=ACCENT)
    d.arc([cx - 20, cy - 20, cx + 20, cy + 20], 200, 340, fill=(255, 255, 255, 255), width=7)
    d.ellipse([cx - 24, cy + 2, cx - 10, cy + 16], fill=(255, 255, 255, 255))
    d.ellipse([cx + 8, cy - 18, cx + 22, cy - 4], fill=(255, 255, 255, 255))
    d.text((128, 22), "Aarav Sharma", font=font(36, bold=True), fill=INK)
    d.text((128, 72), "Tap to call", font=font(24), fill=INK2)
    save(img, "preview_quick_dial.png")


def today_schedule():
    img = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.text((48, 48), "Today", font=font(44, bold=True), fill=INK)
    d.text((48, 140), "10:00  Team standup", font=font(34), fill=INK2)
    d.text((48, 200), "13:30  Lunch with Meera", font=font(34), fill=INK2)
    save(img, "preview_today_schedule.png")


def habit_streak():
    img = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    text_c(d, 256, 120, "Workout", font(40, bold=True), INK, anchor="mt")
    text_c(d, 256, 190, "12", font(120, bold=True), INK, anchor="mt")
    text_c(d, 256, 340, "day streak", font(32), INK2, anchor="mt")
    save(img, "preview_habit_streak.png")


def pixel_outline():
    """v1.3: 3D style extrudes the OUTLINE itself — the stroke paint goes
    through drawExtrudedText, so darker outline layers stack down-right."""
    s = 512
    img = canvas(s, s)
    f = font(s * 0.40, bold=True)
    sw = int(round(s * 0.022))
    for text, y in (("10", s * 0.44), ("09", s * 0.86)):
        extruded_text(img, text, s / 2, y, f, (0, 0, 0, 0), anchor="ms",
                      size_px=s, stroke_width=sw, stroke_fill=ACCENT)
    save(img, "preview_clock_pixel_outline.png")


def analog_white():
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    cx = cy = s / 2
    radius = s * 0.44
    thin = s * 0.012
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius], fill=WHITE)
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius],
              outline=(0, 0, 0, 34), width=int(round(thin)))
    face_numbers(d, cx, cy, radius * 0.72, s * 0.13, ACCENT)
    analog_hands(d, cx, cy, radius, INK, INK, ACCENT, thin * 2.4, thin * 1.8, thin)
    d.ellipse([cx - thin * 1.6, cy - thin * 1.6, cx + thin * 1.6, cy + thin * 1.6], fill=INK)
    save(img, "preview_clock_analog_white.png")


def analog_dark():
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    cx = cy = s / 2
    radius = s * 0.44
    thin = s * 0.012
    face = (0x1F, 0x2A, 0x24, 255)
    light = (0xC9, 0xD6, 0xCC, 255)
    mint = (0x8F, 0xE3, 0xB0, 255)
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius], fill=face)
    face_numbers(d, cx, cy, radius * 0.70, s * 0.16, light)
    analog_hands(d, cx, cy, radius, light, light, mint, thin * 2.6, thin * 2.0, thin * 1.1)
    d.ellipse([cx - thin * 1.6, cy - thin * 1.6, cx + thin * 1.6, cy + thin * 1.6], fill=mint)
    save(img, "preview_clock_analog_dark.png")


def analog_scalloped_dark():
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    cx = cy = s / 2
    radius = s * 0.44
    thin = s * 0.012
    rim = (0x6E, 0x6E, 0x7E, 255)
    lavender = (0xDC, 0xDC, 0xF2, 255)
    hour_grey = (0x9A, 0x9A, 0xB0, 255)
    pink = (0xF2, 0xA0, 0xB5, 255)
    pts = scallop_points(cx, cy, radius, 12, s * 0.035)
    d.polygon(pts, fill=(0x2A, 0x2A, 0x32, 255))
    d.line(pts, fill=rim, width=int(round(thin * 1.6)), joint="curve")
    analog_hands(d, cx, cy, radius * 0.92, hour_grey, lavender, None,
                 thin * 2.6, thin * 2.2, thin)
    d.ellipse([cx - thin * 1.6, cy - thin * 1.6, cx + thin * 1.6, cy + thin * 1.6], fill=lavender)
    d.ellipse([cx - radius * 0.72 - s * 0.035, cy - s * 0.035,
               cx - radius * 0.72 + s * 0.035, cy + s * 0.035], fill=pink)
    save(img, "preview_clock_analog_scalloped_dark.png")


def analog_scalloped_mint():
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    cx = cy = s / 2
    radius = s * 0.44
    thin = s * 0.012
    mint = (0x6F, 0xAF, 0x7E, 255)
    pale = (0xD9, 0xED, 0xDC, 255)
    pts = scallop_points(cx, cy, radius, 12, s * 0.035)
    d.polygon(pts, fill=pale)
    d.line(pts, fill=mint, width=int(round(thin * 2.2)), joint="curve")

    def hand2(angle_deg, length, width):
        a = math.radians(angle_deg)
        x2, y2 = cx + length * math.sin(a), cy - length * math.cos(a)
        line(d, cx, cy, x2, y2, mint, width + thin * 1.2)
        line(d, cx, cy, x2, y2, WHITE, width)

    hand2((10 + 9 / 60.0) * 30.0, radius * 0.45, thin * 2.2)
    hand2(9 * 6.0, radius * 0.62, thin * 1.8)
    d.ellipse([cx - thin * 1.6, cy - thin * 1.6, cx + thin * 1.6, cy + thin * 1.6], fill=WHITE)
    d.ellipse([cx - thin * 1.6, cy - thin * 1.6, cx + thin * 1.6, cy + thin * 1.6],
              outline=mint, width=int(round(thin * 0.8)))
    dot_r = s * 0.03
    d.ellipse([cx - dot_r, cy + radius * 0.72 - dot_r,
               cx + dot_r, cy + radius * 0.72 + dot_r], fill=WHITE)
    d.ellipse([cx - dot_r, cy + radius * 0.72 - dot_r,
               cx + dot_r, cy + radius * 0.72 + dot_r],
              outline=mint, width=int(round(thin * 0.9)))
    save(img, "preview_clock_analog_scalloped_mint.png")


def analog_date():
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    # Line-clock face scaled into the top ~88% (ImageView weight 1) + date line.
    face = canvas(s, s)
    fd = ImageDraw.Draw(face)
    cx = cy = s / 2
    radius = s * 0.44
    thin = s * 0.012
    fd.ellipse([cx - radius, cy - radius, cx + radius, cy + radius],
               outline=INK, width=int(round(thin * 1.4)))
    for i in range(12):
        a = math.radians(i * 30)
        long = i % 3 == 0
        r1 = radius - (s * 0.055 if long else s * 0.035)
        r2 = radius - s * 0.008
        line(fd, cx + r1 * math.sin(a), cy - r1 * math.cos(a),
             cx + r2 * math.sin(a), cy - r2 * math.cos(a),
             INK, thin * 1.6 if long else thin)
    analog_hands(fd, cx, cy, radius, INK, INK, ACCENT, thin * 2.2, thin * 1.6, thin * 0.9)
    fd.ellipse([cx - thin * 1.6, cy - thin * 1.6, cx + thin * 1.6, cy + thin * 1.6], fill=INK)
    face = face.resize((460, 460), Image.LANCZOS)
    img.paste(face, (26, 0), face)
    text_c(d, 256, 488, "Friday, 5 December", font(39), INK2)
    save(img, "preview_clock_analog_date.png")


# ------------------------------------------------------------------ other widgets
def ring(draw, cx, cy, radius, fraction, accent):
    w = 23
    draw.ellipse([cx - radius, cy - radius, cx + radius, cy + radius],
                 outline=TRACK, width=w)
    if fraction > 0:
        draw.arc([cx - radius, cy - radius, cx + radius, cy + radius],
                 start=-90, end=-90 + 360 * fraction, fill=accent, width=w)


def donut3d(d, cx, cy, r, fraction, color, center_text, center_subtext=""):
    """Same math as WidgetUtils.drawDonut3D: shadow ring, track, used arc
    with round caps, white gloss over the top of the arc, centre value."""
    w = r * 0.17
    box = [cx - r, cy - r, cx + r, cy + r]
    # Soft drop shadow (whole ring, offset down a hair).
    d.arc([box[0], box[1] + 4, box[2], box[3] + 4], 0, 360,
          fill=(0, 0, 0, 70), width=int(round(w)))
    # Track.
    d.arc(box, 0, 360, fill=(0, 0, 0, 34), width=int(round(w)))
    if fraction > 0:
        end = -90 + 360 * fraction
        d.arc(box, -90, end, fill=color, width=int(round(w)))
        # Round caps: filled circles at both arc ends.
        for ang in (-90, end):
            a = math.radians(ang)
            ex, ey = cx + r * math.cos(a), cy + r * math.sin(a)
            d.ellipse([ex - w / 2, ey - w / 2, ex + w / 2, ey + w / 2], fill=color)
        # Glossy highlight: thin white arc over the top of the used arc.
        gloss_end = -90 + min(360 * fraction, 120)
        d.arc([box[0], box[1] - w * 0.28, box[2], box[3] - w * 0.28],
              -90, gloss_end, fill=(255, 255, 255, 90), width=max(2, int(round(w * 0.32))))
    # Centre value + sub-label (same sizes as drawDonut3D).
    cy_val = cy - (r * 0.02 if center_subtext else -r * 0.13)
    text_c(d, cx, cy_val, center_text, font(r * 0.45, bold=True), INK)
    if center_subtext:
        text_c(d, cx, cy + r * 0.42, center_subtext, font(r * 0.17), (0x66, 0x66, 0x66, 255))

def glossy_disc(d, img, cx, cy, r, color):
    """Same as WidgetUtils.drawGlossyButton: shadow, solid disc, white
    gloss across the top (clipped to the disc)."""
    d.ellipse([cx - r, cy - r + r * 0.07, cx + r, cy + r + r * 0.07],
              fill=(0, 0, 0, 80))
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=color)
    # Gloss: white ellipse over the top, masked to the disc circle.
    gloss = Image.new("RGBA", img.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(gloss)
    gd.ellipse([cx - r * 0.85, cy - r * 1.15, cx + r * 0.85, cy + r * 0.25],
               fill=(255, 255, 255, 70))
    mask = Image.new("L", img.size, 0)
    md = ImageDraw.Draw(mask)
    md.ellipse([cx - r, cy - r, cx + r, cy + r], fill=255)
    # Only the top half of the disc gets the gloss.
    top = Image.new("L", img.size, 0)
    td = ImageDraw.Draw(top)
    td.rectangle([0, 0, img.size[0], cy], fill=255)
    from PIL import ImageChops
    mask = ImageChops.multiply(mask, top)
    img.paste(gloss, (0, 0), mask)

def frosted_card(d, x0, y0, x1, y1, radius=16):
    """Raised frosted card: shadow + translucent white face."""
    d.rounded_rectangle([x0, y0 + 3, x1, y1 + 3], radius=radius, fill=(0, 0, 0, 38))
    d.rounded_rectangle([x0, y0, x1, y1], radius=radius, fill=(255, 255, 255, 217))

def button3d(d, x, y, w, h, label, accent=False):
    """Raised 3D key: shadow + top-light face (orange for the primary key)."""
    d.rounded_rectangle([x, y + 3, x + w, y + h + 3], radius=10, fill=(0, 0, 0, 51))
    if accent:
        d.rounded_rectangle([x, y, x + w, y + h], radius=10, fill=ACCENT)
        d.rounded_rectangle([x, y, x + w, y + h * 0.55], radius=10, fill=ACCENT_LIGHT)
        # Cover the gloss band's rounded bottom corners with accent.
        d.rectangle([x, y + h * 0.55 - 10, x + w, y + h * 0.55], fill=ACCENT)
    else:
        d.rounded_rectangle([x, y, x + w, y + h], radius=10, fill=(0xEF, 0xEF, 0xEF, 255))
        d.rounded_rectangle([x, y, x + w, y + h * 0.55], radius=10,
                            fill=(255, 255, 255, 110))
        d.rectangle([x, y + h * 0.55 - 10, x + w, y + h * 0.55],
                    fill=(0xEF, 0xEF, 0xEF, 255))
    text_c(d, x + w / 2, y + h / 2, label, font(26),
           WHITE if accent else INK)

def chip3d(d, x0, y0, x1, y1, radius=14):
    d.rounded_rectangle([x0, y0 + 3, x1, y1 + 3], radius=radius, fill=(0, 0, 0, 46))
    d.rounded_rectangle([x0, y0, x1, y1], radius=radius, fill=(255, 255, 255, 242))

def storage_icon(d, x, y, s, color=(0x22, 0x22, 0x22, 255)):
    d.rounded_rectangle([x, y, x + s, y + s * 0.66], radius=s * 0.12,
                        outline=color, width=max(2, int(s * 0.08)))
    d.line([(x, y + s * 0.33), (x + s, y + s * 0.33)], fill=color, width=max(2, int(s * 0.08)))
    d.ellipse([x + s * 0.16, y + s * 0.44, x + s * 0.28, y + s * 0.56], fill=color)

def note_outline_icon(d, x, y, s, color=(0x22, 0x22, 0x22, 255)):
    w = max(2, int(s * 0.08))
    d.rounded_rectangle([x, y, x + s * 0.8, y + s], radius=s * 0.1, outline=color, width=w)
    d.line([(x + s * 0.8, y), (x + s * 0.8, y + s * 0.3)], fill=color, width=w)
    d.line([(x + s * 0.8, y + s * 0.3), (x + s * 0.55, y + s * 0.3)], fill=color, width=w)
    d.line([(x + s * 0.16, y + s * 0.5), (x + s * 0.64, y + s * 0.5)], fill=color, width=w)
    d.line([(x + s * 0.16, y + s * 0.72), (x + s * 0.64, y + s * 0.72)], fill=color, width=w)

def clock_icon(d, cx, cy, r, color=INK):
    d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=color, width=3)
    line(d, cx, cy, cx, cy - r * 0.55, color, 3)
    line(d, cx, cy, cx + r * 0.4, cy + r * 0.3, color, 3)

def wifi_glyph(d, cx, cy, s, color=(0x22, 0x22, 0x22, 255)):
    for r0, r1 in ((s * 0.55, s * 0.75), (s * 0.36, s * 0.56)):
        d.arc([cx - r0, cy - r1 + s * 0.1, cx + r0, cy + r1 + s * 0.1], 200, 340,
              fill=color, width=max(3, int(s * 0.07)))
    d.ellipse([cx - s * 0.07, cy + s * 0.18, cx + s * 0.07, cy + s * 0.32], fill=color)

def bt_glyph(d, cx, cy, s, color=(0x22, 0x22, 0x22, 255)):
    w = max(3, int(s * 0.07))
    h = s * 0.4
    line(d, cx - s * 0.2, cy - h, cx + s * 0.2, cy + h, color, w)
    line(d, cx + s * 0.2, cy - h, cx - s * 0.2, cy + h, color, w)
    line(d, cx - s * 0.2, cy - h, cx - s * 0.2, cy - h - s * 0.18, color, w)
    line(d, cx - s * 0.2, cy - h - s * 0.18, cx + s * 0.2, cy, color, w)
    line(d, cx - s * 0.2, cy + h, cx - s * 0.2, cy + h + s * 0.18, color, w)
    line(d, cx - s * 0.2, cy + h + s * 0.18, cx + s * 0.2, cy, color, w)

def bolt_glyph(d, cx, cy, s, color=(0x22, 0x22, 0x22, 255)):
    d.polygon([(cx + s * 0.1, cy - s * 0.5), (cx - s * 0.35, cy + s * 0.05),
               (cx - s * 0.05, cy + s * 0.05), (cx - s * 0.1, cy + s * 0.5),
               (cx + s * 0.35, cy - s * 0.05), (cx + s * 0.05, cy - s * 0.05)],
              fill=color)

def speaker_glyph(d, cx, cy, s, color=(0x22, 0x22, 0x22, 255)):
    d.polygon([(cx - s * 0.4, cy - s * 0.15), (cx - s * 0.4, cy + s * 0.15),
               (cx - s * 0.15, cy + s * 0.15), (cx + s * 0.2, cy + s * 0.45),
               (cx + s * 0.2, cy - s * 0.45), (cx - s * 0.15, cy - s * 0.15)],
              fill=color)
    d.arc([cx + s * 0.25, cy - s * 0.3, cx + s * 0.65, cy + s * 0.3], -50, 50,
          fill=color, width=max(3, int(s * 0.08)))

def sun_glyph(d, cx, cy, s, color=(0x22, 0x22, 0x22, 255)):
    d.ellipse([cx - s * 0.2, cy - s * 0.2, cx + s * 0.2, cy + s * 0.2], fill=color)
    for k in range(8):
        a = math.radians(k * 45)
        line(d, cx + s * 0.28 * math.sin(a), cy - s * 0.28 * math.cos(a),
             cx + s * 0.38 * math.sin(a), cy - s * 0.38 * math.cos(a), color, max(3, int(s * 0.06)))


def battery_ring():
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    donut3d(d, 256, 256, 190, 0.85, ACCENT, "85%", "battery")
    save(img, "preview_battery_ring.png")


def steps_ring():
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    donut3d(d, 256, 256, 190, 4321 / 10000, ACCENT, "4321", "of 10000 steps")
    save(img, "preview_steps_ring.png")


def weather():
    img = canvas(512, 256)
    d = ImageDraw.Draw(img)
    # Real widget: temp + condition + city only. NO sun icon (the old preview
    # wrongly drew one; the layout has no icon view at all).
    text_c(d, 256, 76, "28°", font(96), INK)
    text_c(d, 256, 158, "Clear sky", font(42), INK2)
    text_c(d, 256, 208, "New Delhi", font(36), INK2)
    save(img, "preview_weather_minimal.png")


def wind_compass():
    # v1.2 bold compass (same as WidgetUtils.drawWindCompassFull):
    # frosted white face, thick ring, degree ticks, big bold N/E/S/W,
    # filled triangle arrowhead, speed + direction text below.
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    s = 512
    face = 368  # top ~72%
    cx = 256
    cy = face // 2
    radius = int(face * 0.42)
    thin = face * 0.012
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius],
              fill=(255, 255, 255, 230))
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius],
              outline=INK, width=int(round(thin * 2.6)))
    d.ellipse([cx - radius * 0.86, cy - radius * 0.86,
               cx + radius * 0.86, cy + radius * 0.86],
              outline=(0, 0, 0, 51), width=int(round(thin * 0.8)))
    for i in range(36):
        a = math.radians(i * 10)
        long = i % 9 == 0
        r1 = radius - (face * 0.075 if long else face * 0.045)
        r2 = radius - face * 0.012
        line(d, cx + r1 * math.sin(a), cy - r1 * math.cos(a),
             cx + r2 * math.sin(a), cy - r2 * math.cos(a),
             INK, thin * 1.8 if long else thin)
    f = font(face * 0.115, bold=True)
    for label, deg in (("N", 0), ("E", 90), ("S", 180), ("W", 270)):
        a = math.radians(deg)
        r = radius * 0.70
        d.text((cx + r * math.sin(a), cy - r * math.cos(a) + face * 0.115 * 0.35),
               label, font=f, fill=INK, anchor="mm")
    # Needle: wind from 90 deg (E) -> points to 270 deg (W), accent shaft
    # + filled triangle arrowhead.
    to_deg = 270
    a = math.radians(to_deg)
    tip = (cx + radius * 0.78 * math.sin(a), cy - radius * 0.78 * math.cos(a))
    tail = (cx - radius * 0.38 * math.sin(a), cy + radius * 0.38 * math.cos(a))
    line(d, tip[0], tip[1], tail[0], tail[1], ACCENT, thin * 3.4)
    head_len, head_half = face * 0.11, face * 0.045
    pa = math.radians(to_deg + 90)
    back = (tip[0] - head_len * math.sin(a), tip[1] + head_len * math.cos(a))
    d.polygon([tip,
               (back[0] + head_half * math.sin(pa), back[1] - head_half * math.cos(pa)),
               (back[0] - head_half * math.sin(pa), back[1] + head_half * math.cos(pa))],
              fill=ACCENT)
    d.ellipse([tail[0] - thin * 1.8, tail[1] - thin * 1.8,
               tail[0] + thin * 1.8, tail[1] + thin * 1.8], fill=WHITE)
    d.ellipse([tail[0] - thin * 1.8, tail[1] - thin * 1.8,
               tail[0] + thin * 1.8, tail[1] + thin * 1.8],
              outline=ACCENT, width=int(round(thin * 0.9)))
    d.ellipse([cx - thin * 2.6, cy - thin * 2.6, cx + thin * 2.6, cy + thin * 2.6], fill=INK)
    d.ellipse([cx - thin * 1.2, cy - thin * 1.2, cx + thin * 1.2, cy + thin * 1.2], fill=WHITE)
    text_c(d, 256, 420, "12 km/h", font(44, bold=True), INK)
    text_c(d, 256, 476, "Wind E · 90°", font(30), INK2)
    save(img, "preview_wind_compass.png")


def countdown():
    img = canvas(512, 256)
    d = ImageDraw.Draw(img)
    clock_icon(d, 190, 40, 13)
    text_c(d, 212, 40, "Birthday", font(26), INK2, anchor="lm")
    text_c(d, 256, 118, "42", font(64, bold=True), INK)
    text_c(d, 256, 180, "days left", font(24), INK2)
    d.rounded_rectangle([232, 208, 280, 214], radius=2, fill=ACCENT)
    save(img, "preview_countdown.png")


def calendar():
    img = canvas(512, 341)
    d = ImageDraw.Draw(img)
    text_c(d, 36, 30, "December 2026", font(48, bold=True), INK, anchor="lm")
    # Weekday header row (new in v1.2).
    col_w = 512 / 7
    for i, wd in enumerate("SMTWTFS"):
        text_c(d, i * col_w + col_w / 2, 82, wd, font(22, bold=True), (0x88, 0x88, 0x88, 255))
    # December 2026: 1st is a Tuesday; Sunday-first grid, today = 5th.
    row_h = (341 - 112) / 6
    for cell in range(42):
        day = cell - 2 + 1
        if 1 <= day <= 31:
            x = (cell % 7) * col_w + col_w / 2
            y = 112 + (cell // 7) * row_h + row_h / 2
            if day == 5:
                # Today: white bold number on a raised orange pill.
                d.rounded_rectangle([x - 24, y - 17, x + 24, y + 17], radius=10,
                                    fill=(0, 0, 0, 51))
                d.rounded_rectangle([x - 24, y - 19, x + 24, y + 15], radius=10, fill=ACCENT)
                text_c(d, x, y, str(day), font(24, bold=True), WHITE)
            else:
                text_c(d, x, y, str(day), font(24), INK)
    save(img, "preview_calendar_mini.png")


def music():
    # Old Music Player 4x1, now with the 56dp album-art thumbnail left.
    img = canvas(512, 128)
    d = ImageDraw.Draw(img)
    d.rectangle([16, 28, 88, 100], fill=ACCENT)
    note_icon(d, 52, 64, 1.0, WHITE)
    title = fit_text(d, MUSIC_TITLE, 210, font(28, bold=True))
    text_c(d, 104, 34, title, font(28, bold=True), INK, anchor="lm")
    text_c(d, 104, 76, MUSIC_ARTIST, font(22), INK2, anchor="lm")
    music_controls(d, 330, 52, INK)
    d.line([(16, 112), (496, 112)], fill=(0, 0, 0, 77), width=4)
    save(img, "preview_music_player.png")


def search():
    img = canvas(512, 128)
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([12, 30, 500, 98], radius=34, fill=(0, 0, 0, 46))
    d.rounded_rectangle([12, 26, 500, 94], radius=34, fill=(255, 255, 255, 242))
    d.ellipse([40, 44, 76, 80], outline=INK, width=5)
    line(d, 68, 72, 88, 92, INK, 5)
    text_c(d, 104, 60, "Search Google…", font(32), INK, anchor="lm")
    save(img, "preview_search_bar.png")


def notes():
    """v1.3: Sketch is the default style for Notes — the frosted card is
    now sketch paper (bg_sketch_paper) with a doodle underline
    (ic_sketch_underline) under the title."""
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    note_outline_icon(d, 36, 36, 36)
    text_c(d, 84, 54, "NOTES", font(24), INK2, anchor="lm")
    sketch_paper(img, d, 36, 92, 476, 300)
    # Real empty state: note_0 = "Tap to add notes", others "—".
    text_c(d, 60, 128, "Tap to add notes", font(30), INK, anchor="lm")
    sketch_underline(img, d, 60, 158, 200)
    text_c(d, 60, 180, "—", font(30), INK, anchor="lm")
    text_c(d, 60, 232, "—", font(30), INK, anchor="lm")
    save(img, "preview_notes_todo.png")


# ------------------------------------------------------------------ Nothing
# Dot-matrix font: the SAME 5x7 glyphs as WidgetUtils.DOT_FONT, drawn as
# circles (radius pitch * 0.32). If the Kotlin glyphs change, change these
# too — the previews must stay identical to the live widgets.
DOT_FONT = {
    '0': ["01110", "10001", "10011", "10101", "11001", "10001", "01110"],
    '1': ["00100", "01100", "00100", "00100", "00100", "00100", "01110"],
    '2': ["01110", "10001", "00001", "00110", "01000", "10000", "11111"],
    '3': ["11111", "00010", "00100", "00010", "00001", "10001", "01110"],
    '4': ["00010", "00110", "01010", "10010", "11111", "00010", "00010"],
    '5': ["11111", "10000", "11110", "00001", "00001", "10001", "01110"],
    '6': ["00110", "01000", "10000", "11110", "10001", "10001", "01110"],
    '7': ["11111", "00001", "00010", "00100", "01000", "01000", "01000"],
    '8': ["01110", "10001", "10001", "01110", "10001", "10001", "01110"],
    '9': ["01110", "10001", "10001", "01111", "00001", "00010", "01100"],
    ':': ["00000", "00100", "00000", "00000", "00000", "00100", "00000"],
    '%': ["11001", "11010", "00010", "00100", "01000", "01011", "10011"],
    '.': ["00000", "00000", "00000", "00000", "00000", "01100", "01100"],
    '-': ["00000", "00000", "00000", "01110", "00000", "00000", "00000"],
    '/': ["00001", "00010", "00010", "00100", "01000", "01000", "10000"],
    '+': ["00000", "00100", "00100", "01110", "00100", "00100", "00000"],
    '°': ["01100", "10010", "10010", "01100", "00000", "00000", "00000"],
    'A': ["01110", "10001", "10001", "11111", "10001", "10001", "10001"],
    'B': ["11110", "10001", "10001", "11110", "10001", "10001", "11110"],
    'C': ["01110", "10001", "10000", "10000", "10000", "10001", "01110"],
    'D': ["11100", "10010", "10001", "10001", "10001", "10010", "11100"],
    'E': ["11111", "10000", "10000", "11110", "10000", "10000", "11111"],
    'F': ["11111", "10000", "10000", "11110", "10000", "10000", "10000"],
    'G': ["01110", "10001", "10000", "10111", "10001", "10001", "01111"],
    'H': ["10001", "10001", "10001", "11111", "10001", "10001", "10001"],
    'I': ["01110", "00100", "00100", "00100", "00100", "00100", "01110"],
    'J': ["00001", "00001", "00001", "00001", "10001", "10001", "01110"],
    'K': ["10001", "10010", "10100", "11000", "10100", "10010", "10001"],
    'L': ["10000", "10000", "10000", "10000", "10000", "10000", "11111"],
    'M': ["10001", "11011", "10101", "10101", "10001", "10001", "10001"],
    'N': ["10001", "11001", "10101", "10011", "10001", "10001", "10001"],
    'O': ["01110", "10001", "10001", "10001", "10001", "10001", "01110"],
    'P': ["11110", "10001", "10001", "11110", "10000", "10000", "10000"],
    'Q': ["01110", "10001", "10001", "10001", "10101", "10010", "01101"],
    'R': ["11110", "10001", "10001", "11110", "10100", "10010", "10001"],
    'S': ["01111", "10000", "10000", "01110", "00001", "00001", "11110"],
    'T': ["11111", "00100", "00100", "00100", "00100", "00100", "00100"],
    'U': ["10001", "10001", "10001", "10001", "10001", "10001", "01110"],
    'V': ["10001", "10001", "10001", "10001", "01010", "01010", "00100"],
    'W': ["10001", "10001", "10001", "10101", "10101", "11011", "10001"],
    'X': ["10001", "10001", "01010", "00100", "01010", "10001", "10001"],
    'Y': ["10001", "10001", "01010", "00100", "00100", "00100", "00100"],
    'Z': ["11111", "00001", "00010", "00100", "01000", "10000", "11111"],
    "'": ["00100", "00100", "01000", "00000", "00000", "00000", "00000"],
    ',': ["00000", "00000", "00000", "00000", "01100", "00100", "01000"],
    ' ': ["00000", "00000", "00000", "00000", "00000", "00000", "00000"],
}

DARK_STRIP = (0x22, 0x22, 0x22, 255)      # Nothing music title strip
NOTHING_BLACK = (0x11, 0x11, 0x11, 255)
NOTHING_RED = (0xD9, 0x00, 0x07, 255)


def dot_width(text, pitch):
    text = text.upper()
    return 0 if not text else len(text) * 6 * pitch - pitch

def fit_pitch(text, max_width, preferred):
    """Same rule as WidgetUtils.fitPitch: the largest pitch that still fits."""
    if not text:
        return preferred
    w = dot_width(text, preferred)
    return preferred if w <= max_width else preferred * max_width / w


def fit_text(d, text, max_w, f):
    """Truncate a proportional-font string with an ellipsis to fit max_w."""
    if d.textlength(text, font=f) <= max_w:
        return text
    ell = "…"
    while text and d.textlength(text + ell, font=f) > max_w:
        text = text[:-1]
    return text + ell


def dot_text(d, text, cx, top, pitch, color=WHITE):
    text = text.upper()
    w = dot_width(text, pitch)
    x = cx - w / 2
    for ch in text:
        g = DOT_FONT.get(ch, DOT_FONT[' '])
        for row in range(7):
            for col in range(5):
                if g[row][col] == '1':
                    r = pitch * 0.32
                    d.ellipse([x + col * pitch - r, top + row * pitch - r,
                               x + col * pitch + r, top + row * pitch + r], fill=color)
        x += 6 * pitch


def dot_text_left(d, text, left, top, pitch, color=WHITE):
    dot_text(d, text, left + dot_width(text, pitch) / 2, top, pitch, color)


def nothing_face(w, h, corner):
    img = canvas(w, h)
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, w, h], radius=corner, fill=NOTHING_BLACK)
    return img, d


def nothing_dot_clock():
    s = 512
    img, d = nothing_face(s, s, int(s * 0.08))
    pitch = s * 0.030
    dot_text(d, "10:09", s / 2, s / 2 - 7 * pitch / 2, pitch)
    save(img, "preview_nothing_dot_clock.png")


def nothing_cpu():
    s = 512
    img, d = nothing_face(s, s, 41)
    pad = 46
    dot_text_left(d, "CPU", pad, pad, 11.26, WHITE)
    dot_text(d, "41%", 512 - pad - dot_width("41%", 11.26) / 2, pad, 11.26, WHITE)
    cpu_sub_pitch = fit_pitch("SD 778G+  47°C", 512 * 0.82, 8.2)
    dot_text_left(d, "SD 778G+  47°C", pad, pad + 102, cpu_sub_pitch, WHITE)
    # Sample graph (preview only — the live widget draws the last 12 real
    # /proc/stat samples from prefs).
    samples = [20, 35, 28, 45, 60, 52, 70, 65, 80, 72, 88, 76]
    top, bottom = 225, 450
    bar_pitch = (512 - 2 * pad) / 12
    dot_pitch = 8.2
    for i, v in enumerate(samples):
        bar_h = (bottom - top) * v / 100
        cx = pad + bar_pitch * i + bar_pitch / 2
        y = bottom - dot_pitch / 2
        while y > bottom - bar_h:
            r = dot_pitch * 0.32
            d.ellipse([cx - r, y - r, cx + r, y + r], fill=WHITE)
            y -= dot_pitch
    save(img, "preview_nothing_cpu.png")


def nothing_world_clock():
    img, d = nothing_face(512, 256, 31)
    cols = [("KOC", "22:06", "SAME TIME", False),
            ("NYC", "11:36", "-9.5 HRS", True),
            ("DUB", "20:26", "-4.5 HRS", False)]
    col_w = 512 / 3
    for i, (code, t, off, is_day) in enumerate(cols):
        cx = col_w * i + col_w / 2
        icon_y = 51
        if is_day:
            d.ellipse([cx - 12, icon_y - 12, cx + 12, icon_y + 12], fill=WHITE)
            for k in range(8):
                a = math.radians(k * 45)
                line(d, cx + 19 * math.sin(a), icon_y - 19 * math.cos(a),
                     cx + 27 * math.sin(a), icon_y - 27 * math.cos(a), WHITE, 3)
        else:
            d.ellipse([cx - 13, icon_y - 13, cx + 13, icon_y + 13], fill=WHITE)
            d.ellipse([cx - 6, icon_y - 17, cx + 18, icon_y + 7], fill=NOTHING_BLACK)
        dot_text(d, t, cx, 87, fit_pitch(t, col_w - 20, 5.6), WHITE)
        dot_text(d, code, cx, 133, fit_pitch(code, col_w - 20, 5.6), WHITE)
        dot_text(d, off, cx, 174, fit_pitch(off, col_w - 20, 4.1), WHITE)
    line(d, 31, 220, 481, 220, (0x55, 0x55, 0x55, 255), 2)
    dot_x = 31 + (481 - 31) * (10 * 60 + 9) / 1440
    d.ellipse([dot_x - 5, 215, dot_x + 5, 225], fill=WHITE)
    dot_text_left(d, "0:00 HRS", 31, 232, 3.6, WHITE)
    dot_text(d, "10:09 AM", 481 - dot_width("10:09 AM", 3.6) / 2, 232, 3.6, WHITE)
    save(img, "preview_nothing_world_clock.png")


def nothing_sunrise():
    s = 512
    img, d = nothing_face(s, s, int(s * 0.08))
    cx = cy = s / 2
    radius = s * 0.44
    sun_y = cy - radius * 0.32
    d.ellipse([cx - radius * 0.10, sun_y - radius * 0.10,
               cx + radius * 0.10, sun_y + radius * 0.10], fill=WHITE)
    for k in range(8):
        a = math.radians(k * 45)
        line(d, cx + radius * 0.17 * math.sin(a), sun_y - radius * 0.17 * math.cos(a),
             cx + radius * 0.24 * math.sin(a), sun_y - radius * 0.24 * math.cos(a),
             WHITE, s * 0.012)
    max_text = radius * 2 * 0.82
    dot_text(d, "SUNRISE AT", cx, cy - radius * 0.02,
             fit_pitch("SUNRISE AT", max_text, s * 0.018))
    dot_text(d, "6:47 AM", cx, cy + radius * 0.28,
             fit_pitch("6:47 AM", max_text, s * 0.026))
    save(img, "preview_nothing_sunrise.png")


def nothing_pomodoro():
    s = 512
    img, d = nothing_face(s, s, 82)
    pitch = min(512 * 0.045, 512 * 0.78 / 31)
    y = (512 - 4 * 8 * pitch) / 2
    for row in ("PO", "MO", "DO", "RO"):
        dot_text(d, row, 256, y, pitch, WHITE)
        y += 8 * pitch
    save(img, "preview_nothing_pomodoro.png")


def nothing_music():
    s = 512
    img, d = nothing_face(s, s, int(s * 0.10))
    pad = s * 0.06
    d.rounded_rectangle([pad, pad, s - pad, s * 0.34], radius=s * 0.04, fill=DARK_STRIP)
    title = "NO SONGS"
    dot_text_left(d, title, pad * 1.6, s * 0.14,
                  fit_pitch(title, s * 0.78, s * 0.014))
    artist = "TAP TO PLAY"
    dot_text_left(d, artist, pad * 1.6, s * 0.36,
                  fit_pitch(artist, s * 0.78, s * 0.014))
    dot_pitch = s * 0.022
    y = s * 0.48
    for _ in range(5):
        x = pad * 1.6
        for _ in range(8):
            r = dot_pitch * 0.30
            d.ellipse([x - r, y - r, x + r, y + r], fill=WHITE)
            x += dot_pitch
        y += dot_pitch
    scale = s / 250.0  # px per dp at preview size
    m = 16 * scale
    stop = 36 * scale
    d.rectangle([m, s - m - stop, m + stop, s - m], fill=WHITE)
    play = 72 * scale
    px0, py0 = s - m - play, s - m - play
    d.ellipse([px0, py0, s - m, s - m], fill=NOTHING_RED)
    ccx, ccy = (px0 + s - m) / 2, (py0 + s - m) / 2
    d.polygon([(ccx - 21, ccy - 24), (ccx - 21, ccy + 24), (ccx + 21, ccy)], fill=WHITE)
    save(img, "preview_nothing_music.png")


def nothing_clipboard():
    s = 512
    img, d = nothing_face(s, s, 41)
    cx = 256
    lock_w = 102
    lock_top, lock_bottom = 123, 266
    d.arc([cx - lock_w / 2, lock_top - lock_w * 0.45,
           cx + lock_w / 2, lock_top + lock_w * 0.45], 180, 360, fill=WHITE, width=7)
    d.rounded_rectangle([cx - lock_w / 2, lock_top, cx + lock_w / 2, lock_bottom],
                        radius=10, outline=WHITE, width=7)
    d.ellipse([cx - 6, 182, cx + 6, 194], fill=WHITE)
    dot_text(d, "CLIPBOARD", cx, 317,
             fit_pitch("CLIPBOARD", 512 * 0.82, 10.2), WHITE)
    save(img, "preview_nothing_clipboard.png")


def nothing_countdown():
    img, d = nothing_face(512, 128, 58)
    dot_text(d, "BIRTHDAY", 256, 10,
             fit_pitch("BIRTHDAY", 512 * 0.90, 5.1), WHITE)
    dot_text(d, "27:29:41:34", 256, 56,
             fit_pitch("27:29:41:34", 512 * 0.92, 8.2), WHITE)
    save(img, "preview_nothing_countdown.png")


def nothing_fidget():
    s = 512
    img, d = nothing_face(s, s, int(s * 0.08))
    cx = cy = s / 2
    radius = s * 0.44
    lobe = (0x8A, 0x8A, 0x8A, 255)
    bearing = (0x3A, 0x3A, 0x3A, 255)
    orbit = radius * 0.52
    for k in range(3):
        a = math.radians(k * 120)
        lx, ly = cx + orbit * math.sin(a), cy - orbit * math.cos(a)
        lr = s * 0.155
        d.ellipse([lx - lr, ly - lr, lx + lr, ly + lr], fill=lobe)
        d.ellipse([lx - lr * 0.45, ly - lr * 0.45, lx + lr * 0.45, ly + lr * 0.45], fill=bearing)
        d.ellipse([lx - lr * 0.18, ly - lr * 0.18, lx + lr * 0.18, ly + lr * 0.18], fill=lobe)
    d.ellipse([cx - s * 0.11, cy - s * 0.11, cx + s * 0.11, cy + s * 0.11], fill=lobe)
    d.ellipse([cx - s * 0.05, cy - s * 0.05, cx + s * 0.05, cy + s * 0.05], fill=bearing)
    save(img, "preview_nothing_fidget.png")


def dot_line(d, x1, y1, x2, y2, pitch, color=WHITE):
    """Stamp dots along a segment, one dot per pitch — PIL mirror of
    NothingRedDraw.dotLine (dotted runner figure, dotted sun rays)."""
    import math as _math
    dx, dy = x2 - x1, y2 - y1
    length = _math.hypot(dx, dy)
    r = pitch * 0.32
    dist = 0.0
    while dist <= length:
        t = 0.0 if length == 0 else dist / length
        cx, cy = x1 + dx * t, y1 + dy * t
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=color)
        dist += pitch


def dot_circle(d, cx, cy, radius, pitch, color=WHITE):
    """Dotted circle outline — PIL mirror of NothingRedDraw.dotCircle."""
    import math as _math
    r = pitch * 0.32
    steps = max(8, int(2 * _math.pi * radius / pitch))
    for i in range(steps):
        a = 2 * _math.pi * i / steps
        x, y = cx + radius * _math.cos(a), cy + radius * _math.sin(a)
        d.ellipse([x - r, y - r, x + r, y + r], fill=color)


def _fit_font(d, text, max_w, start_px, bold=True):
    """Largest Noto font size (starting at start_px) that fits max_w."""
    size = int(start_px)
    while size > 8 and d.textlength(text, font=font(size, bold)) > max_w:
        size = int(size * 0.92)
    return font(size, bold)


def nothing_red_dot_clock():
    img, d = nothing_face(1024, 512, int(min(1024, 512) * 0.08))
    time = "10:09"
    pitch = fit_pitch(time, 1024 * 0.88, 512 * 0.115)
    top = 512 * 0.16
    dot_text(d, time, 1024 / 2, top, pitch)
    div_y = top + 7 * pitch + 512 * 0.055
    r = pitch * 0.32
    d.ellipse([1024 / 2 - r, div_y - r, 1024 / 2 + r, div_y + r], fill=NOTHING_RED)
    date = "SAT, 5 DEC"
    dot_text(d, date, 1024 / 2, div_y + 512 * 0.055,
             fit_pitch(date, 1024 * 0.72, 512 * 0.055))
    save(img, "preview_nothing_red_dot_clock.png")


def nothing_red_outline_date():
    img, d = nothing_face(1024, 512, int(min(1024, 512) * 0.08))
    date = "SAT 5TH"
    f = _fit_font(d, date, 1024 * 0.86, 512 * 0.30, bold=False)
    # anchor "ms": middle + BASELINE, matching Canvas.drawText (y = baseline).
    d.text((1024 / 2, 512 * 0.38), date, font=f, fill=NOTHING_BLACK,
           stroke_width=max(2, int(f.size * 0.045)), stroke_fill=WHITE, anchor="ms")
    time = "10:09 AM"
    f2 = _fit_font(d, time, 1024 * 0.86, 512 * 0.34, bold=True)
    d.text((1024 / 2, 512 * 0.82), time, font=f2, fill=NOTHING_RED, anchor="ms")
    save(img, "preview_nothing_red_outline_date.png")


def nothing_red_analog():
    s = 512
    img, d = nothing_face(s, s, int(s * 0.08))
    cx = s / 2
    cy = s * 0.46
    radius = s * 0.37
    thin = s * 0.012
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius],
              outline=WHITE, width=max(1, int(round(thin * 1.4))))
    for i in range(12):
        a = math.radians(i * 30)
        long = i % 3 == 0
        r1 = radius - (s * 0.055 if long else s * 0.035)
        r2 = radius - s * 0.008
        line(d, cx + r1 * math.sin(a), cy - r1 * math.cos(a),
             cx + r2 * math.sin(a), cy - r2 * math.cos(a),
             WHITE, thin * 1.6 if long else thin)
    analog_hands(d, cx, cy, radius, WHITE, WHITE, NOTHING_RED,
                 thin * 2.2, thin * 1.6, thin * 0.9, hour=10, minute=9, second=0)
    r = thin * 1.6
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=NOTHING_RED)
    date = "SAT 5 DEC"
    dot_text(d, date, cx, s * 0.85, fit_pitch(date, s * 0.62, s * 0.020))
    save(img, "preview_nothing_red_analog.png")


def nothing_red_battery():
    s = 512
    img, d = nothing_face(s, s, int(s * 0.08))
    cx = s / 2
    pct = "75%"
    dot_text(d, pct, cx, s * 0.10, fit_pitch(pct, s * 0.80, s * 0.052))
    bw, bh = s * 0.52, s * 0.17
    bx, by = cx - bw / 2, s * 0.42
    nub_w = s * 0.03
    d.rounded_rectangle([bx, by, bx + bw, by + bh], radius=int(s * 0.02),
                        outline=NOTHING_RED, width=max(1, int(round(s * 0.012))))
    d.rounded_rectangle([bx + bw, by + bh * 0.30, bx + bw + nub_w, by + bh * 0.70],
                        radius=int(s * 0.01), fill=NOTHING_RED)
    fill_w = (bw - s * 0.03) * 75 / 100
    d.rounded_rectangle([bx + s * 0.015, by + s * 0.015,
                         bx + s * 0.015 + fill_w, by + bh - s * 0.015],
                        radius=int(s * 0.012), fill=NOTHING_RED)
    tag = "STILL GOING STRONG"
    dot_text(d, tag, cx, s * 0.72, fit_pitch(tag, s * 0.84, s * 0.026), NOTHING_RED)
    save(img, "preview_nothing_red_battery.png")


def nothing_red_steps():
    s = 512
    img, d = nothing_face(s, s, int(s * 0.08))
    cx = s / 2
    # Dotted running figure, top third (same fractions as NothingRedDraw).
    fig_top, fig_h = s * 0.10, s * 0.30
    pitch = s * 0.016
    px = lambda fx: cx + (fx - 0.5) * fig_h * 1.15
    py = lambda fy: fig_top + fy * fig_h
    dot_circle(d, px(0.52), py(0.10), fig_h * 0.09, pitch)
    dot_line(d, px(0.50), py(0.22), px(0.44), py(0.52), pitch)
    dot_line(d, px(0.48), py(0.30), px(0.68), py(0.38), pitch)
    dot_line(d, px(0.48), py(0.30), px(0.28), py(0.42), pitch)
    dot_line(d, px(0.44), py(0.52), px(0.62), py(0.66), pitch)
    dot_line(d, px(0.62), py(0.66), px(0.56), py(0.88), pitch)
    dot_line(d, px(0.44), py(0.52), px(0.26), py(0.68), pitch)
    dot_line(d, px(0.26), py(0.68), px(0.34), py(0.90), pitch)
    steps = "3,200"
    dot_text(d, steps, cx, s * 0.50, fit_pitch(steps, s * 0.84, s * 0.048))
    dot_text(d, "TOTAL STEPS TODAY", cx, s * 0.72,
             fit_pitch("TOTAL STEPS TODAY", s * 0.80, s * 0.022))
    save(img, "preview_nothing_red_steps.png")


def nothing_red_weather():
    img, d = nothing_face(1024, 512, int(min(1024, 512) * 0.08))
    temp = "28°"
    dot_text_left(d, temp, 1024 * 0.07, 512 * 0.14,
                  fit_pitch(temp, 1024 * 0.42, 512 * 0.16), NOTHING_RED)
    # Dotted sun, top-right.
    sun_cx, sun_cy = 1024 * 0.82, 512 * 0.30
    sun_r = 512 * 0.13
    dot_pitch = 512 * 0.035
    dot_circle(d, sun_cx, sun_cy, sun_r, dot_pitch)
    for k in range(8):
        a = math.radians(k * 45)
        r1, r2 = sun_r * 1.45, sun_r * 1.95
        dot_line(d, sun_cx + r1 * math.sin(a), sun_cy - r1 * math.cos(a),
                 sun_cx + r2 * math.sin(a), sun_cy - r2 * math.cos(a), dot_pitch)
    dot_text_left(d, "NEW YORK", 1024 * 0.07, 512 * 0.56,
                  fit_pitch("NEW YORK", 1024 * 0.60, 512 * 0.075))
    dot_text_left(d, "CLEAR SKY", 1024 * 0.07, 512 * 0.78,
                  fit_pitch("CLEAR SKY", 1024 * 0.60, 512 * 0.05))
    save(img, "preview_nothing_red_weather.png")


# ------------------------------------------------------------------ music styles
# Empty state everywhere (same as the live widgets with no songs): the
# accent placeholder banner + "Tap to open your music app", never a fake song.
GREEN = (0x1D, 0xB9, 0x54, 255)      # Spotify green
MUSIC_TITLE = "Tap to open your music app"
MUSIC_ARTIST = "Nothing playing right now"
YT_RED = (0xFF, 0x00, 0x00, 255)     # YT Music red


def note_icon(d, cx, cy, scale, color):
    """White quaver note, as in WidgetUtils.drawAlbumPlaceholder."""
    r = 9 * scale
    d.ellipse([cx - r * 2.2, cy + r * 0.4, cx - r * 0.6, cy + r * 1.8], fill=color)
    d.line([(cx - r * 0.7, cy + r * 1.0), (cx - r * 0.7, cy - r * 2.2)], fill=color, width=int(4 * scale))
    d.line([(cx - r * 0.7, cy - r * 2.2), (cx + r * 1.2, cy - r * 1.4)], fill=color, width=int(4 * scale))


def music_controls(d, x0, y, color, play_circle=None):
    """Prev / play / next / stop glyphs, as in the widget layouts."""
    d.polygon([(x0 + 26, y - 14), (x0 + 26, y + 14), (x0 + 2, y)], fill=color)
    d.line([(x0, y - 14), (x0, y + 14)], fill=color, width=4)
    px = x0 + 62
    if play_circle is not None:
        d.ellipse([px - 24, y - 24, px + 24, y + 24], fill=play_circle)
        # Glossy top highlight (matches the new circle_green /
        # circle_yt_glossy radial-gradient drawables).
        d.arc([px - 24, y - 24, px + 24, y + 24], 200, 340,
              fill=(255, 255, 255, 110), width=5)
        d.polygon([(px - 8, y - 13), (px - 8, y + 13), (px + 13, y)], fill=WHITE)
    else:
        d.polygon([(px - 12, y - 16), (px - 12, y + 16), (px + 14, y)], fill=color)
    nx = x0 + 124
    d.polygon([(nx - 26, y - 14), (nx - 26, y + 14), (nx - 2, y)], fill=color)
    d.line([(nx, y - 14), (nx, y + 14)], fill=color, width=4)
    sx = x0 + 162
    d.rectangle([sx - 9, y - 9, sx + 9, y + 9], fill=color)


def music_spotify():
    img = canvas(512, 256)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 512, 110], fill=GREEN)  # 110dp banner, as in the layout
    note_icon(d, 256, 55, 1.6, WHITE)
    title = fit_text(d, MUSIC_TITLE, 290, font(28, bold=True))
    text_c(d, 16, 148, title, font(28, bold=True), INK, anchor="lm")
    text_c(d, 16, 186, MUSIC_ARTIST, font(22), INK2, anchor="lm")
    d.line([(16, 226), (496, 226)], fill=(0, 0, 0, 77), width=4)
    music_controls(d, 330, 172, INK, play_circle=GREEN)
    save(img, "preview_music_spotify.png")


def music_yt():
    img = canvas(512, 256)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 512, 110], fill=YT_RED)  # 110dp banner, as in the layout
    note_icon(d, 256, 55, 1.6, WHITE)
    title = fit_text(d, MUSIC_TITLE, 290, font(28, bold=True))
    text_c(d, 16, 148, title, font(28, bold=True), INK, anchor="lm")
    text_c(d, 16, 186, MUSIC_ARTIST, font(22), INK2, anchor="lm")
    d.line([(16, 226), (496, 226)], fill=(0, 0, 0, 77), width=4)
    music_controls(d, 330, 172, INK, play_circle=YT_RED)
    save(img, "preview_music_yt.png")


def music_minimal():
    img = canvas(512, 128)
    d = ImageDraw.Draw(img)
    title = fit_text(d, MUSIC_TITLE, 290, font(28, bold=True))
    text_c(d, 16, 34, title, font(28, bold=True), INK, anchor="lm")
    text_c(d, 16, 76, MUSIC_ARTIST, font(22), INK2, anchor="lm")
    music_controls(d, 330, 52, INK)
    save(img, "preview_music_minimal.png")


def music_banner():
    img = canvas(512, 256)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 512, 256], fill=ACCENT)
    note_icon(d, 256, 80, 2.0, WHITE)
    d.rectangle([0, 150, 512, 256], fill=(0, 0, 0, 128))
    title = fit_text(d, MUSIC_TITLE, 290, font(28, bold=True))
    text_c(d, 16, 168, title, font(28, bold=True), WHITE, anchor="lm")
    text_c(d, 16, 204, MUSIC_ARTIST, font(22), (255, 255, 255, 204), anchor="lm")
    d.line([(16, 236), (496, 236)], fill=(255, 255, 255, 180), width=4)
    music_controls(d, 330, 190, WHITE, play_circle=None)
    save(img, "preview_music_banner.png")


def music_vinyl():
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    cx, cy, r = 256, 190, 150
    # Soft drop shadow so the record looks raised (drawVinyl).
    d.ellipse([cx - r + 4, cy - r + 8, cx + r + 4, cy + r + 8],
              fill=(0, 0, 0, 70))
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(0x11, 0x11, 0x11, 255))
    for gr in range(70, 145, 12):
        d.ellipse([cx - gr, cy - gr, cx + gr, cy + gr],
                  outline=(0x55, 0x55, 0x55, 255), width=2)
    d.ellipse([cx - 55, cy - 55, cx + 55, cy + 55], fill=ACCENT)
    d.ellipse([cx - 10, cy - 10, cx + 10, cy + 10], fill=WHITE)
    # Top gloss: light catching the vinyl.
    d.arc([cx - r * 0.96, cy - r * 0.96, cx + r * 0.96, cy + r * 0.96],
          195, 305, fill=(255, 255, 255, 50), width=6)
    title = fit_text(d, MUSIC_TITLE, 440, font(28, bold=True))
    text_c(d, 256, 392, title, font(28, bold=True), INK)
    text_c(d, 256, 428, MUSIC_ARTIST, font(22), INK2)
    music_controls(d, 256 - 83, 478, INK)
    save(img, "preview_music_vinyl.png")


# ------------------------------------------------------------------ tools
def quick_note():
    """v1.3: Sketch default — sketch paper card + doodle underline."""
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    note_outline_icon(d, 36, 36, 36)
    text_c(d, 84, 54, "QUICK NOTE", font(22), INK2, anchor="lm")
    sketch_paper(img, d, 36, 96, 476, 476)
    text_c(d, 60, 128, "Tap to write a note…", font(32), INK, anchor="lm")
    sketch_underline(img, d, 60, 158, 240)
    save(img, "preview_tools_quick_note.png")


def checklist():
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    text_c(d, 36, 40, "CHECKLIST", font(22), INK2, anchor="lm")
    text_c(d, 476, 40, "1/3", font(24, bold=True), ACCENT, anchor="rm")
    d.rounded_rectangle([36, 76, 476, 88], radius=6, fill=(0, 0, 0, 34))
    d.rounded_rectangle([36, 76, 36 + 440 / 3, 88], radius=6, fill=ACCENT)
    rows = [("Doodh lena", True), ("Call back karna", False), ("Workout", False)]
    y = 122
    for label, checked in rows:
        d.rounded_rectangle([36, y, 476, y + 64], radius=14, fill=(255, 255, 255, 128))
        if checked:
            d.rounded_rectangle([52, y + 12, 92, y + 52], radius=8, fill=ACCENT)
            d.line([(60, y + 32), (68, y + 40), (84, y + 24)], fill=WHITE, width=5)
        else:
            d.rounded_rectangle([52, y + 12, 92, y + 52], radius=8,
                                outline=(0x88, 0x88, 0x88, 255), width=4)
        text_c(d, 112, y + 20, label, font(30), INK, anchor="lm")
        y += 88
    save(img, "preview_tools_checklist.png")


def calculator():
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    d.text((476, 62), "0", font=font(56, bold=True), fill=INK, anchor="rm")
    keys = [["C", "÷", "×", "-"], ["7", "8", "9", "+"],
            ["4", "5", "6", "="], ["1", "2", "3", "."],
            ["0", "00", "DEL", "="]]
    x0, y0, cw, ch, gap = 24, 120, 108, 68, 8
    for ri, row in enumerate(keys):
        for ci, k in enumerate(row):
            x = x0 + ci * (cw + gap)
            y = y0 + ri * (ch + gap)
            button3d(d, x, y, cw, ch, k, accent=(k == "="))
    save(img, "preview_tools_calculator.png")


def torch():
    img = canvas(512, 128)
    d = ImageDraw.Draw(img)
    glossy_disc(d, img, 64, 64, 40, GREY_DISC)
    bolt_glyph(d, 64, 64, 56)
    text_c(d, 122, 30, "TORCH", font(20), INK2, anchor="lm")
    text_c(d, 122, 66, "Torch OFF", font(28, bold=True), INK, anchor="lm")
    save(img, "preview_tools_torch.png")


def wifi():
    img = canvas(512, 128)
    d = ImageDraw.Draw(img)
    glossy_disc(d, img, 64, 64, 40, ACCENT)
    wifi_glyph(d, 64, 64, 56)
    text_c(d, 122, 24, "WI-FI", font(20), INK2, anchor="lm")
    text_c(d, 122, 58, "Wi-Fi on", font(28, bold=True), INK, anchor="lm")
    text_c(d, 122, 94, "Tap for panel", font(20), INK2, anchor="lm")
    save(img, "preview_tools_wifi.png")


def bluetooth():
    img = canvas(512, 128)
    d = ImageDraw.Draw(img)
    glossy_disc(d, img, 64, 64, 40, GREY_DISC)
    bt_glyph(d, 64, 64, 56)
    text_c(d, 122, 24, "BLUETOOTH", font(20), INK2, anchor="lm")
    text_c(d, 122, 58, "Bluetooth off", font(28, bold=True), INK, anchor="lm")
    text_c(d, 122, 94, "Tap for panel", font(20), INK2, anchor="lm")
    save(img, "preview_tools_bluetooth.png")


def tool_button(d, x, y, w, h, label, accent=False):
    d.rounded_rectangle([x, y, x + w, y + h], radius=10,
                        fill=ACCENT if accent else (0xE9, 0xE9, 0xE9, 255))
    text_c(d, x + w / 2, y + h / 2 - 15, label, font(26),
           WHITE if accent else INK)


def stopwatch():
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    clock_icon(d, 196, 52, 14)
    text_c(d, 220, 52, "STOPWATCH", font(22), INK2, anchor="lm")
    text_c(d, 256, 180, "00:00", font(64, bold=True), INK)
    button3d(d, 36, 340, 210, 60, "Start", accent=True)
    button3d(d, 266, 340, 210, 60, "Reset")
    save(img, "preview_tools_stopwatch.png")


def timer():
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    clock_icon(d, 212, 52, 14)
    text_c(d, 236, 52, "TIMER", font(22), INK2, anchor="lm")
    text_c(d, 256, 180, "05:00", font(64, bold=True), INK)
    button3d(d, 36, 300, 210, 60, "-1m")
    button3d(d, 266, 300, 210, 60, "+1m")
    button3d(d, 36, 380, 210, 60, "Start", accent=True)
    button3d(d, 266, 380, 210, 60, "Reset")
    save(img, "preview_tools_timer.png")


def sound_mode():
    img = canvas(512, 128)
    d = ImageDraw.Draw(img)
    glossy_disc(d, img, 64, 64, 40, ACCENT)
    speaker_glyph(d, 64, 64, 56)
    text_c(d, 122, 24, "SOUND", font(20), INK2, anchor="lm")
    text_c(d, 122, 58, "Ring", font(28, bold=True), INK, anchor="lm")
    text_c(d, 122, 94, "Tap to cycle", font(20), INK2, anchor="lm")
    save(img, "preview_tools_sound_mode.png")


def brightness():
    img = canvas(512, 128)
    d = ImageDraw.Draw(img)
    glossy_disc(d, img, 64, 64, 40, ACCENT)
    sun_glyph(d, 64, 64, 56)
    text_c(d, 122, 24, "BRIGHTNESS", font(20), INK2, anchor="lm")
    text_c(d, 122, 58, "50%", font(32, bold=True), INK, anchor="lm")
    d.rounded_rectangle([122, 100, 360, 110], radius=5, fill=(0, 0, 0, 34))
    d.rounded_rectangle([122, 100, 122 + 238 * 0.5, 110], radius=5, fill=ACCENT)
    button3d(d, 380, 36, 56, 56, "-")
    button3d(d, 444, 36, 56, 56, "+")
    save(img, "preview_tools_brightness.png")


def shortcuts():
    img = canvas(512, 128)
    d = ImageDraw.Draw(img)
    xs = [64, 192, 320, 448]
    for x in xs:
        chip3d(d, x - 52, 24, x + 52, 104)
    # Camera.
    d.rounded_rectangle([xs[0] - 26, 40, xs[0] + 26, 88], radius=8,
                        outline=(0x22, 0x22, 0x22, 255), width=4)
    d.ellipse([xs[0] - 11, 53, xs[0] + 11, 75], outline=(0x22, 0x22, 0x22, 255), width=4)
    # Gallery.
    d.rounded_rectangle([xs[1] - 26, 40, xs[1] + 26, 88], radius=8,
                        outline=(0x22, 0x22, 0x22, 255), width=4)
    d.line([(xs[1] - 26, 80), (xs[1] - 8, 62), (xs[1] + 4, 74), (xs[1] + 26, 56)],
           fill=(0x22, 0x22, 0x22, 255), width=4)
    # Settings gear.
    d.ellipse([xs[2] - 12, 52, xs[2] + 12, 76], outline=(0x22, 0x22, 0x22, 255), width=4)
    for k in range(8):
        a = math.radians(k * 45)
        line(d, xs[2] + 16 * math.sin(a), 64 - 16 * math.cos(a),
             xs[2] + 24 * math.sin(a), 64 - 24 * math.cos(a), (0x22, 0x22, 0x22, 255), 4)
    # Clock.
    d.ellipse([xs[3] - 24, 40, xs[3] + 24, 88], outline=(0x22, 0x22, 0x22, 255), width=4)
    d.line([(xs[3], 64), (xs[3], 48)], fill=(0x22, 0x22, 0x22, 255), width=4)
    d.line([(xs[3], 64), (xs[3] + 12, 72)], fill=(0x22, 0x22, 0x22, 255), width=4)
    save(img, "preview_tools_shortcuts.png")


def tools_clipboard():
    img = canvas(512, 128)
    d = ImageDraw.Draw(img)
    chip3d(d, 20, 38, 76, 94, radius=12)
    # Clipboard glyph inside the chip.
    d.rounded_rectangle([34, 48, 62, 84], radius=4, outline=(0x22, 0x22, 0x22, 255), width=3)
    d.rounded_rectangle([42, 44, 54, 52], radius=2, fill=(0x22, 0x22, 0x22, 255))
    d.line([(40, 62), (56, 62)], fill=(0x22, 0x22, 0x22, 255), width=3)
    d.line([(40, 72), (56, 72)], fill=(0x22, 0x22, 0x22, 255), width=3)
    text_c(d, 96, 28, "CLIPBOARD", font(20), INK2, anchor="lm")
    msg = fit_text(d, "Nothing copied yet — copy some text, then open the app once.",
                   400, font(26))
    text_c(d, 96, 64, msg, font(26), INK, anchor="lm")
    save(img, "preview_tools_clipboard.png")


# ------------------------------------------------------------------ own widgets
def today_alarm():
    img = canvas(512, 128)
    d = ImageDraw.Draw(img)
    text_c(d, 36, 28, "Friday, 5 December", font(32, bold=True), INK, anchor="lm")
    text_c(d, 36, 78, "Next alarm: 6:30 AM", font(26), INK2, anchor="lm")
    save(img, "preview_today_alarm.png")


def storage():
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    storage_icon(d, 196, 36, 40)
    text_c(d, 244, 56, "STORAGE", font(22), INK2, anchor="lm")
    donut3d(d, 256, 240, 140, 0.95, ACCENT, "95%", "used")
    text_c(d, 256, 428, "98.1 GB used", font(52, bold=True), INK)
    text_c(d, 256, 472, "of 103 GB · 5.3 GB free", font(42), INK2)
    save(img, "preview_storage.png")


def moon_phase():
    # Same algorithm as WidgetUtils.moonPhaseInfo (synodic month from the
    # known new moon of 2000-01-06 18:14 UTC).
    import datetime
    known = datetime.datetime(2000, 1, 6, 18, 14, tzinfo=datetime.timezone.utc)
    now = datetime.datetime.now(datetime.timezone.utc)
    synodic = 29.530588853
    age = ((now - known).total_seconds() / 86400) % synodic
    illum = int((1 - math.cos(2 * math.pi * age / synodic)) / 2 * 100)
    if age < 1.84 or age > 27.69:
        name = "New Moon"
    elif age < 5.53:
        name = "Waxing Crescent"
    elif age < 9.22:
        name = "First Quarter"
    elif age < 12.91:
        name = "Waxing Gibbous"
    elif age < 16.61:
        name = "Full Moon"
    elif age < 20.30:
        name = "Waning Gibbous"
    elif age < 23.99:
        name = "Last Quarter"
    else:
        name = "Waning Crescent"
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    cx, cy, r = 256, 190, 105
    moon = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    md = ImageDraw.Draw(moon)
    md.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(0xED, 0xE8, 0xD6, 255))
    mask = Image.new("L", (512, 512), 0)
    mk = ImageDraw.Draw(mask)
    f = illum / 100
    t = r * (2 * f - 1)
    if age < synodic / 2:
        mk.ellipse([cx - r, cy - r, cx - t, cy + r], fill=255)
    else:
        mk.ellipse([cx + t, cy - r, cx + r, cy + r], fill=255)
    moon.paste((0, 0, 0, 0), (0, 0), mask)
    img.alpha_composite(moon)
    d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=(0xCF, 0xC8, 0xB4, 255), width=4)
    text_c(d, 256, 340, name, font(30), INK)
    text_c(d, 256, 384, f"{illum}% lit tonight", font(24), INK2)
    save(img, "preview_moon_phase.png")


def photo_frame():
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    # White frame with a soft shadow, photo inside (sample landscape —
    # the live widget shows the user's own newest photo).
    d.rounded_rectangle([10, 12, 502, 504], radius=10, fill=(0, 0, 0, 64))
    d.rounded_rectangle([8, 8, 504, 500], radius=10, fill=WHITE)
    # Sample photo: sky, sun, hills.
    d.rectangle([24, 24, 488, 320], fill=(0xBF, 0xE3, 0xF2, 255))
    d.ellipse([380, 80, 452, 152], fill=(0xFF, 0xD6, 0x6B, 255))
    d.ellipse([24, 320, 320, 500], fill=(0x7C, 0xB8, 0x7C, 255))
    d.ellipse([220, 360, 488, 500], fill=(0x5D, 0xA8, 0x5D, 255))
    save(img, "preview_photo_frame.png")


def daily_quote():
    img = canvas(512, 128)
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([16, 14, 20, 114], radius=2, fill=ACCENT)
    text_c(d, 36, 58, "“", font(64, bold=True), ACCENT, anchor="lm")
    text_c(d, 86, 22, "AAJ KI SOCH", font(20), INK2, anchor="lm")
    q = fit_text(d, "“Sapne wo nahi jo neend mein aaye, sapne wo hain jo neend uda dein.”",
                 412, font(26))
    text_c(d, 86, 58, q, font(26), INK, anchor="lm")
    text_c(d, 86, 96, "— APJ Abdul Kalam", font(20), INK2, anchor="lm")
    save(img, "preview_daily_quote.png")


# ------------------------------------------------------------------ v1.3: real 3D + sketch
# The live widgets draw with WidgetUtils.drawExtrudedText /
# drawDigital3DBlock / ... — these helpers mirror that Kotlin code
# (same constants, same layer order) so every new preview matches
# the widget that gets added to the home screen.

PENCIL = (0x33, 0x33, 0x33, 255)
PAPER = (0xFF, 0xFE, 0xF8, 255)


def shade(color, factor):
    """Same as WidgetUtils.shadeColor: lighten (>1) or darken (<1)."""
    return (min(255, int(color[0] * factor)), min(255, int(color[1] * factor)),
            min(255, int(color[2] * factor)), color[3])


def composite_draw(img, fn):
    """Draw translucent marks on a temp layer and alpha-composite them.
    PIL ImageDraw REPLACES pixels instead of blending, so a translucent
    fill drawn directly would punch a hole in opaque art below it (the
    v1.3 glass-digit bug: a white alpha-40 highlight replaced the dark
    digit face with white alpha-40)."""
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    fn(ImageDraw.Draw(layer))
    img.alpha_composite(layer)


def gradient_text(img, text, cx, y, f, top, bottom, anchor="ms"):
    """Top face filled with a vertical gradient (light top -> base),
    like drawExtrudedText's LinearGradient face and the metal face."""
    mask = Image.new("L", img.size, 0)
    md = ImageDraw.Draw(mask)
    md.text((cx, y), text, font=f, fill=255, anchor=anchor)
    bbox = mask.getbbox()
    if bbox is None:
        return
    grad = Image.new("RGBA", img.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(grad)
    h = max(1, bbox[3] - bbox[1])
    for yy in range(bbox[1], bbox[3] + 1):
        t = (yy - bbox[1]) / h
        c = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3)) + (255,)
        gd.line([(bbox[0], yy), (bbox[2], yy)], fill=c)
    img.paste(grad, (0, 0), mask)


def extruded_text(img, text, cx, y, f, fill, anchor="ms", layers=4,
                  size_px=None, stroke_width=0, stroke_fill=None, shadow=True):
    """Same as WidgetUtils.drawExtrudedText (3D style): soft blurred drop
    shadow at depth*1.6, stacked darker extrusion layers down-right
    (shade 1 - 0.10*i), gradient top face, white top highlight.
    `y` is the baseline when the anchor ends in "s" (like baselineY).
    size_px is the bitmap size the Kotlin code passes (depth = sizePx *
    0.03, blur = sizePx * 0.012, highlight = sizePx * 0.008)."""
    size = size_px if size_px is not None else img.size[0]
    depth = size * 0.03
    if shadow:
        layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
        ld = ImageDraw.Draw(layer)
        ld.text((cx + depth * 1.6, y + depth * 1.6), text, font=f,
                fill=(0, 0, 0, 110), anchor=anchor, stroke_width=stroke_width,
                stroke_fill=(0, 0, 0, 110) if stroke_width else None)
        layer = layer.filter(ImageFilter.GaussianBlur(max(1, size * 0.012)))
        img.alpha_composite(layer)
    d = ImageDraw.Draw(img)
    for i in range(layers, 0, -1):
        ox = depth * i / layers
        oy = depth * i / layers
        if stroke_width:
            d.text((cx + ox, y + oy), text, font=f, fill=fill, anchor=anchor,
                   stroke_width=stroke_width,
                   stroke_fill=shade(stroke_fill, 1.0 - 0.10 * i))
        else:
            d.text((cx + ox, y + oy), text, font=f,
                   fill=shade(fill, 1.0 - 0.10 * i), anchor=anchor)
    # Top face: light-to-base vertical gradient (or stroked outline).
    if stroke_width:
        d.text((cx, y), text, font=f, fill=fill, anchor=anchor,
               stroke_width=stroke_width, stroke_fill=stroke_fill)
    else:
        gradient_text(img, text, cx, y, f, shade(fill, 1.25), fill, anchor=anchor)
    # Crisp white top highlight, 0.008*sizePx up, alpha 40 — composited,
    # never drawn directly (ImageDraw would replace the face).
    hy = y - size * 0.008
    if stroke_width:
        composite_draw(img, lambda ld: ld.text(
            (cx, hy), text, font=f, fill=(0, 0, 0, 0), anchor=anchor,
            stroke_width=stroke_width, stroke_fill=(255, 255, 255, 40)))
    else:
        composite_draw(img, lambda ld: ld.text(
            (cx, hy), text, font=f, fill=(255, 255, 255, 40), anchor=anchor))


def wobbly_rounded_rect(d, x0, y0, x1, y1, radius, outline, width, seed=0):
    """Hand-drawn rounded rect: the corner arcs are sampled with a small
    sine wobble so the line looks pencil-drawn, not ruler-drawn."""
    pts = []
    steps = 24
    corners = [
        (x0 + radius, y0 + radius, 180, 270),
        (x1 - radius, y0 + radius, 270, 360),
        (x1 - radius, y1 - radius, 0, 90),
        (x0 + radius, y1 - radius, 90, 180),
    ]
    for ci, (cx, cy, a0, a1) in enumerate(corners):
        for i in range(steps + 1):
            a = math.radians(a0 + (a1 - a0) * i / steps)
            r = radius + math.sin(i * 1.7 + seed + ci) * radius * 0.04
            pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    d.line(pts + [pts[0]], fill=outline, width=width, joint="curve")


def sketch_paper(img, d, x0, y0, x1, y1, radius=18):
    """Same look as res/drawable/bg_sketch_paper: warm paper, soft drop
    shadow, faint pencil hatch, curled corner, wobbly double border."""
    d.rounded_rectangle([x0, y0 + 6, x1, y1 + 6], radius=radius, fill=(0, 0, 0, 40))
    d.rounded_rectangle([x0, y0, x1, y1], radius=radius, fill=PAPER)
    # Faint pencil hatch + curled-corner line + inner border are
    # translucent, so they are composited, not drawn directly (direct
    # ImageDraw would replace the paper pixels with translucent black).
    def _hatch(ld):
        for i in range(6):
            x = x0 + 30 + i * 70
            ld.line([(x, y1 - 24), (x + 40, y1 - 64)], fill=(0, 0, 0, 14), width=2)
        ld.line([(x1 - 34, y0), (x1, y0 + 34)], fill=(0, 0, 0, 60), width=2)
    composite_draw(img, _hatch)
    d.polygon([(x1 - 34, y0), (x1, y0), (x1, y0 + 34)], fill=(0xE8, 0xE2, 0xD2, 255))
    wobbly_rounded_rect(d, x0 + 3, y0 + 3, x1 - 3, y1 - 3, radius - 3, PENCIL, 3, seed=1)
    composite_draw(img, lambda ld: wobbly_rounded_rect(
        ld, x0 + 9, y0 + 9, x1 - 9, y1 - 9, radius - 6,
        (0x33, 0x33, 0x33, 140), 2, seed=4))


def sketch_box(d, x, y, s, checked=False):
    """Same as ic_sketch_box / ic_sketch_box_checked: wobbly square,
    sketchy check when ticked."""
    wobbly_rounded_rect(d, x, y, x + s, y + s, s * 0.18, PENCIL, 3, seed=2)
    if checked:
        d.line([(x + s * 0.18, y + s * 0.55), (x + s * 0.42, y + s * 0.78),
                (x + s * 0.86, y + s * 0.22)], fill=PENCIL, width=4, joint="curve")


def sketch_underline(img, d, x, y, w):
    """Same as ic_sketch_underline: a wavy pencil line (+ a fainter echo)."""
    pts = [(x + w * i / 20, y + math.sin(i * 0.9) * 2.5) for i in range(21)]
    d.line(pts, fill=PENCIL, width=3, joint="curve")
    pts2 = [(x + w * i / 20, y + 6 + math.sin(i * 0.9 + 1.2) * 2) for i in range(21)]
    composite_draw(img, lambda ld: ld.line(
        pts2, fill=(0x33, 0x33, 0x33, 110), width=2, joint="curve"))


def save_drawable(img, name):
    """A real drawable resource (not a preview): written to
    app/src/main/res/drawable only, no copy into previews/."""
    path = os.path.join(OUT, name)
    img.save(path, "PNG")
    print(f"wrote drawable {name} {img.size} RGBA")


def sketch_drawables():
    """The 4 sketch resources the Notes layouts reference, drawn by the
    SAME helpers the previews use, so live widget == preview."""
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    sketch_paper(img, d, 10, 10, 502, 502, radius=20)
    save_drawable(img, "bg_sketch_paper.png")
    img = canvas(96, 96)
    d = ImageDraw.Draw(img)
    sketch_box(d, 10, 10, 76)
    save_drawable(img, "ic_sketch_box.png")
    img = canvas(96, 96)
    d = ImageDraw.Draw(img)
    sketch_box(d, 10, 10, 76, checked=True)
    save_drawable(img, "ic_sketch_box_checked.png")
    img = canvas(256, 32)
    d = ImageDraw.Draw(img)
    sketch_underline(img, d, 8, 12, 240)
    save_drawable(img, "ic_sketch_underline.png")


def digital_3d_block():
    """drawDigital3DBlock (3D): two bevelled dark slate blocks (#222831),
    white extruded digits, orange accent strip under each block.
    Sample 10:09, textSize 0.30*s, baselines top + blockH*0.72."""
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    block_w, block_h = s * 0.86, s * 0.36
    cx = s / 2
    f = font(s * 0.30, bold=True)
    for text, top in (("10", s * 0.08), ("09", s * 0.52)):
        block = [cx - block_w / 2, top, cx + block_w / 2, top + block_h]
        d.rounded_rectangle([block[0], block[1] + s * 0.02, block[2], block[3] + s * 0.02],
                            radius=s * 0.05, fill=(0, 0, 0, 90))
        d.rounded_rectangle(block, radius=s * 0.05, fill=(0x22, 0x28, 0x31, 255))
        d.rounded_rectangle([block[0] + s * 0.008, block[1] + s * 0.008,
                             block[2] - s * 0.008, block[3] - s * 0.008],
                            radius=s * 0.045, outline=(255, 255, 255, 110),
                            width=max(2, int(round(s * 0.008))))
        d.rounded_rectangle([block[0] + s * 0.06, block[3] - s * 0.02,
                             block[2] - s * 0.06, block[3] + s * 0.01],
                            radius=s * 0.01, fill=ACCENT)
        baseline = top + block_h * 0.72
        extruded_text(img, text, cx, baseline, f, WHITE, anchor="ms", layers=5, size_px=s)
    save(img, "preview_digital_3d_block.png")


def digital_neon_3d():
    """drawNeon3DDigital (3D): hot-pink #FF2E93 digits, two blurred glow
    passes, 4 magenta extrusion layers, bright white-pink core on top."""
    s = 512
    img = canvas(s, s)
    neon = (0xFF, 0x2E, 0x93, 255)
    f = font(s * 0.40, bold=True)
    for text, y in (("10", s * 0.44), ("09", s * 0.86)):
        for radius, alpha in ((s * 0.03, 70), (s * 0.014, 130)):
            layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
            ld = ImageDraw.Draw(layer)
            ld.text((s / 2, y), text, font=f,
                    fill=(neon[0], neon[1], neon[2], alpha), anchor="ms")
            layer = layer.filter(ImageFilter.GaussianBlur(radius))
            img.alpha_composite(layer)
        extruded_text(img, text, s / 2, y, f, neon, anchor="ms",
                      layers=4, size_px=s, shadow=False)
        composite_draw(img, lambda ld: ld.text(
            (s / 2, y - s * 0.004), text, font=f,
            fill=(255, 255, 255, 150), anchor="ms"))
    save(img, "preview_digital_neon_3d.png")


def digital_glass_3d():
    """drawGlass3DDigital (3D): 1024x512 frosted glass panel (white alpha
    110, white rim, top gloss), raised dark #1F2430 digits "10:09" and
    the date "Friday, 5 December" underneath."""
    w, h = 1024, 512
    img = canvas(w, h)
    d = ImageDraw.Draw(img)
    pad = w * 0.03
    panel = [pad, h * 0.08, w - pad, h * 0.92]
    radius = h * 0.12
    d.rounded_rectangle([panel[0], panel[1] + h * 0.05, panel[2], panel[3] + h * 0.05],
                        radius=radius, fill=(0, 0, 0, 90))
    d.rounded_rectangle(panel, radius=radius, fill=(255, 255, 255, 110))
    d.rounded_rectangle(panel, radius=radius, outline=(255, 255, 255, 170),
                        width=max(2, int(round(h * 0.012))))
    # Top gloss: white alpha 70 over the top 45% of the panel,
    # composited (paste would replace the panel pixels underneath).
    gloss = Image.new("RGBA", img.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(gloss)
    gd.rounded_rectangle(panel, radius=radius, fill=(255, 255, 255, 70))
    mask = Image.new("L", img.size, 0)
    md = ImageDraw.Draw(mask)
    md.rectangle([0, 0, w, panel[1] + (panel[3] - panel[1]) * 0.45], fill=255)
    from PIL import ImageChops
    gloss.putalpha(ImageChops.multiply(gloss.getchannel("A"), mask))
    img.alpha_composite(gloss)
    f = font(h * 0.52, bold=True)
    extruded_text(img, "10:09", w / 2, h * 0.58, f, (0x1F, 0x24, 0x30, 255),
                  anchor="ms", layers=4, size_px=h)
    d = ImageDraw.Draw(img)
    text_c(d, w / 2, h * 0.80, "Friday, 5 December", font(h * 0.13),
           (0x55, 0x55, 0x55, 255))
    save(img, "preview_digital_glass_3d.png")


def digital_metal_3d():
    """drawMetal3DDigital (3D): silver gradient face (#F2F3F5 -> #8F959D),
    dark-steel extrusion, white top bevel, dark bottom edge."""
    s = 512
    img = canvas(s, s)
    f = font(s * 0.40, bold=True)
    steel = (0x5A, 0x5F, 0x66, 255)
    depth = s * 0.028
    for text, y in (("10", s * 0.44), ("09", s * 0.86)):
        d = ImageDraw.Draw(img)
        for i in range(4, 0, -1):
            d.text((s / 2 + depth / 4 * i, y + depth / 4 * i), text, font=f,
                   fill=shade(steel, 1.0 - 0.08 * i), anchor="ms")
        gradient_text(img, text, s / 2, y, f, (0xF2, 0xF3, 0xF5, 255),
                      (0x8F, 0x95, 0x9D, 255), anchor="ms")
        composite_draw(img, lambda ld: ld.text(
            (s / 2, y - s * 0.006), text, font=f,
            fill=(255, 255, 255, 160), anchor="ms"))
        composite_draw(img, lambda ld: ld.text(
            (s / 2, y + s * 0.006), text, font=f,
            fill=(40, 42, 48, 120), anchor="ms"))
        gradient_text(img, text, s / 2, y, f, (0xF2, 0xF3, 0xF5, 255),
                      (0x8F, 0x95, 0x9D, 255), anchor="ms")
    save(img, "preview_digital_metal_3d.png")


def digital_clay_3d():
    """drawClay3DDigital (3D): peach #FFB59E digits with a puffy light
    #FFD9CC outline (0.075*s stroke), darker-peach #E88A6D extrusion,
    big soft shadow, white top light."""
    s = 512
    img = canvas(s, s)
    clay = (0xFF, 0xB5, 0x9E, 255)
    clay_light = (0xFF, 0xD9, 0xCC, 255)
    clay_dark = (0xE8, 0x8A, 0x6D, 255)
    f = font(s * 0.40, bold=True)
    sw = int(round(s * 0.075))
    depth = s * 0.026
    for text, y in (("10", s * 0.44), ("09", s * 0.86)):
        layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
        ld = ImageDraw.Draw(layer)
        ld.text((s / 2 + s * 0.02, y + s * 0.03), text, font=f,
                fill=(0, 0, 0, 70), anchor="ms")
        layer = layer.filter(ImageFilter.GaussianBlur(s * 0.02))
        img.alpha_composite(layer)
        d = ImageDraw.Draw(img)
        for i in range(3, 0, -1):
            d.text((s / 2 + depth / 3 * i, y + depth / 3 * i), text, font=f,
                   fill=(0, 0, 0, 0), anchor="ms",
                   stroke_width=sw, stroke_fill=clay_dark)
        d.text((s / 2, y), text, font=f, fill=clay, anchor="ms",
               stroke_width=sw, stroke_fill=clay_light)
        composite_draw(img, lambda ld: ld.text(
            (s / 2, y - s * 0.008), text, font=f,
            fill=(255, 255, 255, 60), anchor="ms"))
    save(img, "preview_digital_clay_3d.png")


def digital_minimal_3d():
    """drawMinimal3DDigital (3D): thin #1F2430 digits with one LONG soft
    shadow (0.085*s down-right, alpha 70, blurred) + one subtle grey
    extrusion step. Sample 10:09."""
    s = 512
    img = canvas(s, s)
    f = font(s * 0.40, bold=False)
    shadow_len = s * 0.085
    for text, y in (("10", s * 0.44), ("09", s * 0.86)):
        layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
        ld = ImageDraw.Draw(layer)
        ld.text((s / 2 + shadow_len, y + shadow_len), text, font=f,
                fill=(0, 0, 0, 70), anchor="ms")
        layer = layer.filter(ImageFilter.GaussianBlur(s * 0.014))
        img.alpha_composite(layer)
        d = ImageDraw.Draw(img)
        d.text((s / 2 + s * 0.006, y + s * 0.006), text, font=f,
               fill=(0x6E, 0x73, 0x7B, 255), anchor="ms")
        d.text((s / 2, y), text, font=f, fill=(0x1F, 0x24, 0x30, 255), anchor="ms")
    save(img, "preview_digital_minimal_3d.png")


def digital_aurora_3d():
    """drawAurora3DDigital (3D): violet #7C5CFF digits, 4 extrusion
    layers, horizontal aurora gradient face (cyan -> violet -> pink).
    Sample 10:09."""
    s = 512
    img = canvas(s, s)
    f = font(s * 0.40, bold=True)
    violet = (0x7C, 0x5C, 0xFF, 255)
    stops = [(0.0, (0x22, 0xD3, 0xEE)), (0.5, (0x8B, 0x5C, 0xF6)), (1.0, (0xF4, 0x72, 0xB6))]
    for text, y in (("10", s * 0.44), ("09", s * 0.86)):
        extruded_text(img, text, s / 2, y, f, violet, anchor="ms", layers=4, size_px=s)
        mask = Image.new("L", img.size, 0)
        md = ImageDraw.Draw(mask)
        md.text((s / 2, y), text, font=f, fill=255, anchor="ms")
        bbox = mask.getbbox()
        grad = Image.new("RGBA", img.size, (0, 0, 0, 0))
        gd = ImageDraw.Draw(grad)
        w = max(1, bbox[2] - bbox[0])
        for xx in range(bbox[0], bbox[2] + 1):
            t = (xx - bbox[0]) / w
            if t < 0.5:
                u = t / 0.5
                c = tuple(int(stops[0][1][i] + (stops[1][1][i] - stops[0][1][i]) * u)
                          for i in range(3))
            else:
                u = (t - 0.5) / 0.5
                c = tuple(int(stops[1][1][i] + (stops[2][1][i] - stops[1][1][i]) * u)
                          for i in range(3))
            gd.line([(xx, bbox[1]), (xx, bbox[3])], fill=c + (255,))
        img.paste(grad, (0, 0), mask)
    save(img, "preview_digital_aurora_3d.png")


def digital_gold_3d():
    """drawGold3DDigital (3D): gold #C9970D digits, 4 extrusion layers,
    pale-to-deep gold gradient face (#F9E08A -> #B8860B). Sample 10:09."""
    s = 512
    img = canvas(s, s)
    f = font(s * 0.40, bold=True)
    gold = (0xC9, 0x97, 0x0D, 255)
    for text, y in (("10", s * 0.44), ("09", s * 0.86)):
        extruded_text(img, text, s / 2, y, f, gold, anchor="ms", layers=4, size_px=s)
        gradient_text(img, text, s / 2, y, f, (0xF9, 0xE0, 0x8A, 255),
                      (0xB8, 0x86, 0x0B, 255), anchor="ms")
    save(img, "preview_digital_gold_3d.png")


def digital_outline_neon_3d():
    """drawOutlineNeon3DDigital (3D): cyan #00E5FF outline digits
    (stroke, no fill), two blurred glow passes, 4 darker-cyan extrusion
    layers, pale-cyan inner edge. Sample 10:09."""
    s = 512
    img = canvas(s, s)
    neon = (0x00, 0xE5, 0xFF, 255)
    f = font(s * 0.40, bold=True)
    sw = int(round(s * 0.022))
    for text, y in (("10", s * 0.44), ("09", s * 0.86)):
        for radius, alpha in ((s * 0.03, 70), (s * 0.014, 130)):
            layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
            ld = ImageDraw.Draw(layer)
            ld.text((s / 2, y), text, font=f,
                    fill=(neon[0], neon[1], neon[2], alpha), anchor="ms",
                    stroke_width=sw, stroke_fill=(neon[0], neon[1], neon[2], alpha))
            layer = layer.filter(ImageFilter.GaussianBlur(radius))
            img.alpha_composite(layer)
        extruded_text(img, text, s / 2, y, f, (0, 0, 0, 0), anchor="ms",
                      layers=4, size_px=s, stroke_width=sw, stroke_fill=neon,
                      shadow=False)
        composite_draw(img, lambda ld: ld.text(
            (s / 2, y - s * 0.004), text, font=f,
            fill=(0, 0, 0, 0), anchor="ms",
            stroke_width=max(2, int(round(s * 0.008))),
            stroke_fill=(165, 243, 252, 150)))
    save(img, "preview_digital_outline_neon_3d.png")


def digital_wood_3d():
    """drawWood3DDigital (3D): wood #8B5A2B digits, 4 extrusion layers,
    darker wood edge stroke (#5D3A17), light-to-deep wood gradient face
    (#D9A066 -> #7A4A21). Sample 10:09."""
    s = 512
    img = canvas(s, s)
    f = font(s * 0.40, bold=True)
    wood = (0x8B, 0x5A, 0x2B, 255)
    sw = int(round(s * 0.02))
    for text, y in (("10", s * 0.44), ("09", s * 0.86)):
        extruded_text(img, text, s / 2, y, f, wood, anchor="ms", layers=4, size_px=s)
        d = ImageDraw.Draw(img)
        d.text((s / 2, y), text, font=f, fill=(0, 0, 0, 0), anchor="ms",
               stroke_width=sw, stroke_fill=(0x5D, 0x3A, 0x17, 255))
        gradient_text(img, text, s / 2, y, f, (0xD9, 0xA0, 0x66, 255),
                      (0x7A, 0x4A, 0x21, 255), anchor="ms")
    save(img, "preview_digital_wood_3d.png")


def analog_roman_3d():
    """drawAnalogRoman3D (3D): ivory #F7F1E3 face, gold #C9A227 ring,
    brown Roman numerals XII / III / VI / IX, gold ticks at the other
    hours, brown hands, gold second hand. Sample 10:09."""
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    cx = cy = s / 2
    radius = s * 0.44
    thin = s * 0.012
    ivory = (0xF7, 0xF1, 0xE3, 255)
    brown = (0x3B, 0x2F, 0x1E, 255)
    gold = (0xC9, 0xA2, 0x27, 255)
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius], fill=ivory)
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius],
              outline=gold, width=int(round(thin * 2.0)))
    d.ellipse([cx - radius + thin * 3, cy - radius + thin * 3,
               cx + radius - thin * 3, cy + radius - thin * 3],
              outline=(0xE5, 0xD9, 0xB8, 255), width=int(round(thin)))
    rf = font(s * 0.115, bold=True)
    for label, deg in (("XII", 0), ("III", 90), ("VI", 180), ("IX", 270)):
        a = math.radians(deg)
        d.text((cx + radius * 0.68 * math.sin(a),
                cy - radius * 0.68 * math.cos(a) + s * 0.115 * 0.35),
               label, font=rf, fill=brown, anchor="mm")
    for i in range(12):
        if i % 3 == 0:
            continue
        a = math.radians(i * 30)
        r1 = radius - s * 0.055
        r2 = radius - s * 0.015
        line(d, cx + r1 * math.sin(a), cy - r1 * math.cos(a),
             cx + r2 * math.sin(a), cy - r2 * math.cos(a), gold, thin * 1.4)
    analog_hands(d, cx, cy, radius, brown, brown, gold, thin * 2.6, thin * 2.0, thin * 1.1)
    d.ellipse([cx - thin * 1.6, cy - thin * 1.6, cx + thin * 1.6, cy + thin * 1.6], fill=gold)
    save(img, "preview_clock_analog_roman_3d.png")


def analog_sunset_3d():
    """drawAnalogSunset3D (3D): warm gradient face (amber #FFB347 ->
    rose #FF6B6B -> dusk violet #7B2D8B), white ticks and hands, gold
    second hand. Sample 10:09."""
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    cx = cy = s / 2
    radius = s * 0.44
    thin = s * 0.012
    gold = (0xFF, 0xD1, 0x66, 255)
    top, mid, bot = (0xFF, 0xB3, 0x47), (0xFF, 0x6B, 0x6B), (0x7B, 0x2D, 0x8B)
    grad = Image.new("RGBA", img.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(grad)
    for yy in range(int(cy - radius), int(cy + radius) + 1):
        t = (yy - (cy - radius)) / (2 * radius)
        if t < 0.55:
            u = t / 0.55
            c = tuple(int(top[i] + (mid[i] - top[i]) * u) for i in range(3))
        else:
            u = (t - 0.55) / 0.45
            c = tuple(int(mid[i] + (bot[i] - mid[i]) * u) for i in range(3))
        gd.line([(cx - radius, yy), (cx + radius, yy)], fill=c + (255,))
    mask = Image.new("L", img.size, 0)
    md = ImageDraw.Draw(mask)
    md.ellipse([cx - radius, cy - radius, cx + radius, cy + radius], fill=255)
    img.paste(grad, (0, 0), mask)
    d = ImageDraw.Draw(img)
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius],
              outline=(255, 255, 255, 120), width=int(round(thin * 1.2)))
    for i in range(12):
        a = math.radians(i * 30)
        long = i % 3 == 0
        r1 = radius - (s * 0.055 if long else s * 0.035)
        r2 = radius - s * 0.008
        line(d, cx + r1 * math.sin(a), cy - r1 * math.cos(a),
             cx + r2 * math.sin(a), cy - r2 * math.cos(a),
             WHITE, thin * 1.8 if long else thin * 1.2)
    analog_hands(d, cx, cy, radius, WHITE, WHITE, gold, thin * 2.6, thin * 2.0, thin * 1.1)
    d.ellipse([cx - thin * 1.6, cy - thin * 1.6, cx + thin * 1.6, cy + thin * 1.6], fill=WHITE)
    d.ellipse([cx - thin * 1.6, cy - thin * 1.6, cx + thin * 1.6, cy + thin * 1.6],
              outline=gold, width=int(round(thin * 0.8)))
    save(img, "preview_clock_analog_sunset_3d.png")


def ram_memory():
    """RamMemoryWidget: same widget_storage layout as Storage — "RAM"
    label, 3D donut ring with the used % in the centre ("RAM used"),
    used/free lines. Sample: 8.0 GB total, 3.0 GB free -> 5.0 GB used,
    62% (accent ring; red past 90%)."""
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    storage_icon(d, 196, 36, 40)
    text_c(d, 244, 56, "RAM", font(22), INK2, anchor="lm")
    donut3d(d, 256, 240, 140, 0.62, ACCENT, "62%", "RAM used")
    text_c(d, 256, 428, "5.0 GB used", font(52, bold=True), INK)
    text_c(d, 256, 472, "of 8.0 GB \u00b7 3.0 GB free", font(42), INK2)
    save(img, "preview_ram_memory.png")


def network_speed():
    """NetworkSpeedWidget layout: "NETWORK SPEED" header, down/up rows
    (accent arrows, 18sp bold values), hint line. Sample values are a
    1-minute average; tap re-samples."""
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    text_c(d, 256, 56, "NETWORK SPEED", font(22), INK2)

    def arrow(cx, cy, s, up):
        # Shaft + V head, drawn with lines (the layout shows a real
        # down/up arrow TextView; NotoSans has no such glyph).
        w = 5
        if up:
            line(d, cx, cy + s / 2, cx, cy - s / 2, ACCENT, w)
            line(d, cx, cy - s / 2, cx - s * 0.32, cy - s * 0.08, ACCENT, w)
            line(d, cx, cy - s / 2, cx + s * 0.32, cy - s * 0.08, ACCENT, w)
        else:
            line(d, cx, cy - s / 2, cx, cy + s / 2, ACCENT, w)
            line(d, cx, cy + s / 2, cx - s * 0.32, cy + s * 0.08, ACCENT, w)
            line(d, cx, cy + s / 2, cx + s * 0.32, cy + s * 0.08, ACCENT, w)

    arrow(116, 152, 36, up=False)
    text_c(d, 150, 152, "Download", font(24), INK2, anchor="lm")
    text_c(d, 416, 152, "1.2 MB/s", font(30, bold=True), INK, anchor="rm")
    arrow(116, 262, 36, up=True)
    text_c(d, 150, 262, "Upload", font(24), INK2, anchor="lm")
    text_c(d, 416, 262, "340 KB/s", font(30, bold=True), INK, anchor="rm")
    text_c(d, 256, 380, "avg over the last minute \u00b7 tap to refresh",
           font(22), (0x88, 0x88, 0x88, 255))
    save(img, "preview_network_speed.png")


def data_usage():
    """DataUsageWidget layout: "DATA TODAY" header, big total (30sp
    bold), Mobile / Wi-Fi rows. Sample: 1.8 GB today (1.2 mobile +
    0.6 Wi-Fi) since midnight."""
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    text_c(d, 256, 56, "DATA TODAY", font(22), INK2)
    text_c(d, 256, 150, "1.8 GB", font(90, bold=True), INK)
    text_c(d, 256, 220, "used today", font(26), INK2)
    text_c(d, 96, 310, "Mobile", font(26), INK2, anchor="lm")
    text_c(d, 416, 310, "1.2 GB", font(30, bold=True), INK, anchor="rm")
    text_c(d, 96, 370, "Wi-Fi", font(26), INK2, anchor="lm")
    text_c(d, 416, 370, "0.6 GB", font(30, bold=True), INK, anchor="rm")
    save(img, "preview_data_usage.png")


def volume_control():
    """VolumeControlWidget layout: "VOLUME" header with speaker icon,
    big % value, track + accent bar, - / + 3D buttons. Sample 60%."""
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    speaker_glyph(d, 200, 56, 40)
    text_c(d, 236, 56, "VOLUME", font(22), INK2, anchor="lm")
    text_c(d, 256, 170, "60%", font(84, bold=True), INK)
    d.rounded_rectangle([96, 260, 416, 274], radius=7, fill=(0, 0, 0, 34))
    d.rounded_rectangle([96, 260, 96 + 320 * 0.6, 274], radius=7, fill=ACCENT)
    # ASCII "-" here: the layout uses U+2212, which Android renders
    # fine but NotoSans lacks (tofu box in the preview).
    button3d(d, 96, 330, 120, 64, "-")
    button3d(d, 296, 330, 120, 64, "+", accent=True)
    text_c(d, 256, 450, "media volume \u00b7 tap body for system panel",
           font(22), (0x88, 0x88, 0x88, 255))
    save(img, "preview_volume_control.png")


def sketch_checklist():
    """SketchChecklistWidget layout: sketch paper root, "SKETCH LIST"
    header + 1/3 count, progress bar, 3 rows with sketch boxes
    (1 checked) and a doodle underline. Same items as Checklist."""
    img = canvas(512, 512)
    d = ImageDraw.Draw(img)
    sketch_paper(img, d, 20, 20, 492, 492)
    text_c(d, 52, 52, "SKETCH LIST", font(22), INK2, anchor="lm")
    text_c(d, 460, 52, "1/3", font(24, bold=True), ACCENT, anchor="rm")
    d.rounded_rectangle([52, 84, 460, 96], radius=6, fill=(0, 0, 0, 34))
    d.rounded_rectangle([52, 84, 52 + 408 / 3, 96], radius=6, fill=ACCENT)
    sketch_underline(img, d, 52, 122, 160)
    rows = [("Doodh lena", True), ("Call back karna", False), ("Workout", False)]
    y = 156
    for label, checked in rows:
        sketch_box(d, 52, y + 6, 40, checked=checked)
        fill = (0x88, 0x88, 0x88, 255) if checked else INK
        text_c(d, 112, y + 26, label, font(30), fill, anchor="lm")
        y += 96
    save(img, "preview_sketch_checklist.png")


# ------------------------------------------------------------------ v1.4: AOD + inspired (v1.5: transparent)
# AOD faces: every preview starts on a FULLY TRANSPARENT canvas
# (canvas), exactly like the live drawAod* bitmaps — the picker preview
# and the added widget are the same transparent face, only lines/text
# over the wallpaper. White lines/text get the same soft dark shadow as
# the live widgets (aod_text / offset dark copies). Fixed sample:
# time 10:09:00, Saturday 5 December 2026, battery 75%.
# Sunrise/Sunset + Moon Phase Pro are transparent (like the other
# non-AOD widgets) and mirror their live draw functions.
def aod_digital_clock():
    img = canvas(1024, 512)
    d = ImageDraw.Draw(img)
    # "mb" = middle-baseline: y is the baseline, exactly like the Kotlin
    # drawText calls (same for every AOD preview below).
    aod_text(d, 512, 287, "10:09", font_light(266), WHITE, anchor="mb")
    aod_text(d, 512, 358, "Saturday, 5 December", font_light(56), AOD_GREY,
           anchor="mb")
    save(img, "preview_aod_digital_clock.png")


def aod_analog_clock():
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    cx = cy = s / 2
    radius = s * 0.44
    thin = s * 0.012
    d.ellipse([cx - radius + 6, cy - radius + 6, cx + radius + 6, cy + radius + 6],
              outline=(0, 0, 0, 110), width=int(round(thin * 1.2)))
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius],
              outline=WHITE, width=int(round(thin * 1.2)))
    for i in range(12):
        a = math.radians(i * 30)
        long = i % 3 == 0
        r1 = radius - (s * 0.055 if long else s * 0.035)
        r2 = radius - s * 0.008
        line(d, cx + r1 * math.sin(a), cy - r1 * math.cos(a),
             cx + r2 * math.sin(a), cy - r2 * math.cos(a),
             WHITE, thin * 1.4 if long else thin)
    f = font_light(int(s * 0.14))
    for label, deg in (("12", 0), ("3", 90), ("6", 180), ("9", 270)):
        a = math.radians(deg)
        d.text((cx + radius * 0.70 * math.sin(a) + 6,
                cy - radius * 0.70 * math.cos(a) + s * 0.14 * 0.35 + 6),
               label, font=f, fill=(0, 0, 0, 170), anchor="mb")
        d.text((cx + radius * 0.70 * math.sin(a),
                cy - radius * 0.70 * math.cos(a) + s * 0.14 * 0.35),
               label, font=f, fill=WHITE, anchor="mb")
    analog_hands(d, cx + 5, cy + 6, radius, (0, 0, 0, 80), (0, 0, 0, 80),
                 (0, 0, 0, 80), thin * 2.0, thin * 1.5, thin * 0.9)
    analog_hands(d, cx, cy, radius, WHITE, WHITE, AOD_RED,
                 thin * 2.0, thin * 1.5, thin * 0.9)
    d.ellipse([cx - thin * 1.6, cy - thin * 1.6, cx + thin * 1.6, cy + thin * 1.6],
              fill=WHITE)
    save(img, "preview_aod_analog_clock.png")


def aod_date_clock():
    img = canvas(1024, 512)
    d = ImageDraw.Draw(img)
    # Outline-only digits: fill is TRANSPARENT (0,0,0,0), not None —
    # Pillow ignores fill=None and fills white (verified). Transparent
    # fill + white stroke is exactly what the Kotlin STROKE paint draws
    # (v1.5); the dark-stroke copy underneath is the shadow.
    d.text((512 + 6, 287 + 7), "10:09", font=font_light(266), fill=(0, 0, 0, 0),
           anchor="mb", stroke_width=14, stroke_fill=(0, 0, 0, 110))
    d.text((512, 287), "10:09", font=font_light(266), fill=(0, 0, 0, 0),
           anchor="mb", stroke_width=14, stroke_fill=WHITE)
    aod_text(d, 512, 358, "Saturday, 5 December", font_light(56), AOD_GREY,
           anchor="mb")
    save(img, "preview_aod_date_clock.png")


def aod_music():
    img = canvas(512, 128)
    d = ImageDraw.Draw(img)
    title = fit_text(d, MUSIC_TITLE, 290, font(28, bold=True))
    aod_text(d, 16, 34, title, font(28, bold=True), WHITE, anchor="lm")
    aod_text(d, 16, 76, MUSIC_ARTIST, font(22), AOD_GREY, anchor="lm")
    music_controls(d, 330 + 4, 52 + 5, (0, 0, 0, 110))
    music_controls(d, 330, 52, WHITE)
    # Thin progress bar: translucent dark track, red fill (0% in the empty state).
    d.rectangle([16, 112, 496, 116], fill=(0, 0, 0, 128))
    save(img, "preview_aod_music.png")


def aod_battery():
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    cx, cy, r = 256, int(s * 0.46), int(s * 0.34)
    thin = s * 0.012
    d.ellipse([cx - r + 6, cy - r + 6, cx + r + 6, cy + r + 6],
              outline=(0, 0, 0, 110), width=int(round(thin * 1.6)))
    d.ellipse([cx - r, cy - r, cx + r, cy + r],
              outline=(0x33, 0x33, 0x33, 255), width=int(round(thin * 1.6)))
    d.arc([cx - r, cy - r, cx + r, cy + r], -90, -90 + 360 * 0.75,
          fill=AOD_RED, width=int(round(thin * 1.6)))
    aod_text(d, cx, cy + int(s * 0.17 * 0.35), "75%", font_light(int(s * 0.17)),
           WHITE, anchor="mb")
    aod_text(d, cx, int(s * 0.88), "battery", font_light(int(s * 0.07)), AOD_GREY,
           anchor="mb")
    save(img, "preview_aod_battery.png")


def aod_notes():
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    pad = s * 0.07
    d.rounded_rectangle([pad + 6, pad + 6, s - pad + 6, s - pad + 6],
                        radius=int(s * 0.04), outline=(0, 0, 0, 110), width=2)
    d.rounded_rectangle([pad, pad, s - pad, s - pad], radius=int(s * 0.04),
                        outline=WHITE, width=2)
    aod_text(d, pad * 1.5, pad + s * 0.085, "NOTES", font(28, bold=True),
           AOD_GREY, anchor="ls")
    # Same empty state as the live widget: "Tap to add notes", then "—".
    aod_text(d, pad * 1.5, pad + s * 0.185, "Tap to add notes", font_light(32),
           WHITE, anchor="ls")
    aod_text(d, pad * 1.5, pad + s * 0.27, "—", font_light(32), WHITE, anchor="ls")
    aod_text(d, pad * 1.5, pad + s * 0.355, "—", font_light(32), WHITE, anchor="ls")
    save(img, "preview_aod_notes.png")


def aod_moon_ring():
    # Same lunar-cycle math as WidgetUtils.moonPhaseInfo (see moon_phase()).
    import datetime
    known = datetime.datetime(2000, 1, 6, 18, 14, tzinfo=datetime.timezone.utc)
    now = datetime.datetime.now(datetime.timezone.utc)
    synodic = 29.530588853
    age = ((now - known).total_seconds() / 86400) % synodic
    illum = int((1 - math.cos(2 * math.pi * age / synodic)) / 2 * 100)
    if age < 1.84 or age > 27.69:
        name = "New Moon"
    elif age < 5.53:
        name = "Waxing Crescent"
    elif age < 9.22:
        name = "First Quarter"
    elif age < 12.91:
        name = "Waxing Gibbous"
    elif age < 16.61:
        name = "Full Moon"
    elif age < 20.30:
        name = "Waning Gibbous"
    elif age < 23.99:
        name = "Last Quarter"
    else:
        name = "Waning Crescent"
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    cx, cy, r = 256, int(s * 0.44), int(s * 0.36)
    thin = s * 0.012
    d.ellipse([cx - r + 6, cy - r + 6, cx + r + 6, cy + r + 6],
              outline=(0, 0, 0, 110), width=int(round(thin * 1.2)))
    d.ellipse([cx - r, cy - r, cx + r, cy + r],
              outline=WHITE, width=int(round(thin * 1.2)))
    for i in range(12):
        a = math.radians(i * 30)
        long = i % 3 == 0
        r1 = r - (s * 0.045 if long else s * 0.03)
        r2 = r - s * 0.006
        line(d, cx + r1 * math.sin(a), cy - r1 * math.cos(a),
             cx + r2 * math.sin(a), cy - r2 * math.cos(a),
             WHITE, thin * 1.4 if long else thin)
    moon_r = int(r * 0.52)
    moon = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    md = ImageDraw.Draw(moon)
    md.ellipse([cx - moon_r, cy - moon_r, cx + moon_r, cy + moon_r],
               fill=(0xED, 0xE8, 0xD6, 255))
    # Dark side punched out transparent (v1.5) — PIL ImageDraw writes the
    # fill's alpha, so (0,0,0,0) erases the disc to a crescent, same as
    # the Kotlin CLEAR paint in drawAodMoonRing.
    f = illum / 100
    t = moon_r * (2 * f - 1)
    if age < synodic / 2:
        md.ellipse([cx - moon_r, cy - moon_r, cx - t, cy + moon_r], fill=(0, 0, 0, 0))
    else:
        md.ellipse([cx + t, cy - moon_r, cx + moon_r, cy + moon_r], fill=(0, 0, 0, 0))
    img.alpha_composite(moon)
    d.ellipse([cx - moon_r, cy - moon_r, cx + moon_r, cy + moon_r],
              outline=(0xCF, 0xC8, 0xB4, 255), width=2)
    aod_text(d, cx, int(s * 0.86), name, font_light(int(s * 0.075)), WHITE,
           anchor="mb")
    aod_text(d, cx, int(s * 0.94), f"{illum}% lit tonight",
           font_light(int(s * 0.055)), AOD_GREY, anchor="mb")
    save(img, "preview_aod_moon_ring.png")


def aod_blob_analog():
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    cx = cy = s / 2
    radius = s * 0.42
    thin = s * 0.012
    pts = scallop_points(cx, cy, radius, 7, s * 0.045)
    # Outline only (v1.5): the old solid navy fill read as a black block.
    # Shadow copy first, then the white wavy outline.
    d.line([(x + 5, y + 6) for x, y in pts], fill=(0, 0, 0, 110),
           width=int(round(thin * 1.6)), joint="curve")
    d.line(pts, fill=WHITE, width=int(round(thin * 1.6)), joint="curve")
    # "Sat 05" tilted -9 deg (reference: text rises to the right along
    # the blob curve): draw on a temp layer, rotate, composite.
    tmp = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    td = ImageDraw.Draw(tmp)
    td.text((cx + 5, cy - radius * 0.52 + 6), "Sat 05", font=font(43, bold=True),
            fill=(0, 0, 0, 170), anchor="mb")
    td.text((cx, cy - radius * 0.52), "Sat 05", font=font(43, bold=True),
            fill=WHITE, anchor="mb")
    tmp = tmp.rotate(9, resample=Image.BICUBIC, center=(cx, cy - radius * 0.52))
    img.alpha_composite(tmp)
    d.ellipse([cx - radius * 0.72 - s * 0.028, cy - s * 0.028,
               cx - radius * 0.72 + s * 0.028, cy + s * 0.028],
              fill=(0x9A, 0xA3, 0xB2, 255))
    analog_hands(d, cx + 5, cy + 6, radius, (0, 0, 0, 80), (0, 0, 0, 80), None,
                 thin * 3.4, thin * 3.4, thin)
    analog_hands(d, cx, cy, radius, WHITE, (0xC7, 0xCD, 0xD6, 255), None,
                 thin * 3.4, thin * 3.4, thin)
    save(img, "preview_aod_blob_analog.png")


def aod_bold_condensed_date():
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    x = s * 0.08
    # Hour white, minute grey-blue, same baseline; SATURDAY + 12/5 below.
    # Condensed text is drawn top-anchored, so y = baseline - size.
    x = condensed_text(img, x, s * 0.34 - s * 0.31, "10", int(s * 0.31), WHITE)
    x += s * 0.03
    condensed_text(img, x, s * 0.34 - s * 0.31, "08", int(s * 0.31), AOD_BLUE_GREY)
    condensed_text(img, s * 0.08, s * 0.52 - s * 0.17, "SATURDAY",
                   int(s * 0.17), WHITE)
    condensed_text(img, s * 0.08, s * 0.70 - s * 0.17, "12/5",
                   int(s * 0.17), WHITE)
    save(img, "preview_aod_bold_condensed_date.png")


def aod_playful_handdrawn():
    # v1.8: Gochi Hand glyph PNGs (same fractions as
    # WidgetUtils.drawAodPlayfulHanddrawn). Fixed sample 10:09, Dec 5 2026.
    # The live face is 4x2 wide, so the layout is recomposed for the wide
    # canvas (bigger digits than the square design preview) — same
    # elements, same playful stagger, filling the wide face.
    w, h = 1024, 512
    img = canvas(w, h)
    d = ImageDraw.Draw(img)
    cream = (0xFE, 0xF8, 0xEC, 255)
    pill = (0xCF, 0xD8, 0xDD, 255)
    digit_h = h * 0.58
    draw_glyph_digits(img, "playful-cream", "10", digit_h, w * 0.03, h * 0.10, gap=w * 0.006)
    dot_r = h * 0.028
    dot_cx = w * 0.475
    d.ellipse([dot_cx - dot_r, h * 0.30 - dot_r, dot_cx + dot_r, h * 0.30 + dot_r], fill=cream)
    d.ellipse([dot_cx - dot_r, h * 0.46 - dot_r, dot_cx + dot_r, h * 0.46 + dot_r], fill=cream)
    draw_glyph_digits(img, "playful-cream", "09", digit_h, w * 0.51, h * 0.20, gap=w * 0.006)
    # DECEMBER top right.
    month_h = h * 0.10
    month_w = glyph_width("playful-grey", "DECEMBER", month_h)
    draw_glyph_word(img, "playful-grey", "DECEMBER", month_h, w * 0.97 - month_w, h * 0.07)
    # Date circle top right with the day number in ink.
    ccx, ccy, cr = w * 0.885, h * 0.38, h * 0.115
    d.ellipse([ccx - cr, ccy - cr, ccx + cr, ccy + cr], fill=pill)
    day_h = h * 0.17
    day_w = glyph_digits_width("playful-ink", "5", day_h)
    draw_glyph_digits(img, "playful-ink", "5", day_h, ccx - day_w / 2, ccy - day_h / 2)
    # TODAY IS + pill bottom left.
    today_h = h * 0.075
    tx = w * 0.03
    tx = draw_glyph_word(img, "playful-grey", "TODAY", today_h, tx, h * 0.60)
    draw_glyph_word(img, "playful-grey", "IS", today_h, tx + w * 0.017, h * 0.60)
    d.rounded_rectangle([w * 0.01, h * 0.70, w * 0.46, h * 0.93], radius=h * 0.08, fill=pill)
    pill_h = h * 0.11
    pill_w = glyph_width("playful-ink", "SATURDAY", pill_h)
    draw_glyph_word(img, "playful-ink", "SATURDAY", pill_h,
                    (w * 0.46 - pill_w) / 2, h * 0.70 + (h * 0.23 - pill_h) / 2)
    save(img, "preview_aod_playful_handdrawn.png")


def aod_serif_stacked():
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    aod_text(d, 41, 56, "Sat, 5 Dec", font_light(31), WHITE, anchor="ls")
    aod_text(d, 256, 276, "10", font_serif(195), AOD_PILL, anchor="mb")
    aod_text(d, 256, 471, "08", font_serif(195), AOD_BEIGE, anchor="mb")
    save(img, "preview_aod_serif_stacked.png")


def aod_chunky_numerals():
    # v1.8: Baloo 2 ExtraBold glyph PNGs (same fractions as
    # WidgetUtils.drawAodChunkyNumerals). Fixed sample 10:09, Sat 5 Dec.
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    grey = (0xCF, 0xD8, 0xDD, 255)
    cream = (0xFE, 0xF8, 0xEC, 255)
    # "Sat, 5 Dec" top left, from glyphs.
    label_h = s * 0.054
    lx = s * 0.056
    lx = draw_glyph_word(img, "chunky-grey", "SAT", label_h, lx, s * 0.056)
    comma_cx = lx + s * 0.008
    d.ellipse([comma_cx - s * 0.006, s * 0.094 - s * 0.006,
               comma_cx + s * 0.006, s * 0.094 + s * 0.006], fill=grey)
    lx = comma_cx + s * 0.006 + s * 0.017
    lx = draw_glyph_digits(img, "chunky-grey", "5", s * 0.057, lx, s * 0.054)
    draw_glyph_word(img, "chunky-grey", "DEC", label_h, lx + s * 0.017, s * 0.056)
    cx, cy = s / 2, s * 0.556
    num_h = s * 0.25
    w12 = glyph_digits_width("chunky-grey", "12", num_h)
    draw_glyph_digits(img, "chunky-grey", "12", num_h, cx - w12 / 2, s * 0.25)
    draw_glyph_digits(img, "chunky-grey", "3", num_h, s * 0.769, s * 0.431)
    w6 = glyph_digits_width("chunky-grey", "6", num_h)
    draw_glyph_digits(img, "chunky-grey", "6", num_h, cx - w6 / 2, s * 0.722)
    draw_glyph_digits(img, "chunky-grey", "9", num_h, s * 0.083, s * 0.431)
    thin = s * 0.012
    # Hands for 10:09: hour 304.5 deg, minute 54 deg, second 0 deg.
    # Dark offset copies mirror the Kotlin aodPaint shadow.
    hand(d, cx + 5, cy + 6, 304.5, s * 0.199, thin * 2.6, (0, 0, 0, 80))
    hand(d, cx + 5, cy + 6, 54.0, s * 0.278, thin * 1.25, (0, 0, 0, 80))
    hand(d, cx + 5, cy + 6, 0.0, s * 0.306, thin * 0.5, (0, 0, 0, 80))
    hand(d, cx, cy, 304.5, s * 0.199, thin * 2.6, grey)
    hand(d, cx, cy, 54.0, s * 0.278, thin * 1.25, cream)
    hand(d, cx, cy, 0.0, s * 0.306, thin * 0.5, grey)
    d.ellipse([cx - thin * 1.4, cy - thin * 1.4, cx + thin * 1.4, cy + thin * 1.4],
              fill=(0x9A, 0xA3, 0xB2, 255))
    save(img, "preview_aod_chunky_numerals.png")


def aod_sage_stacked():
    # v1.8: Montserrat Black sage glyphs (same fractions as
    # WidgetUtils.drawSageStackedClock). Fixed sample 10:09. Digits
    # only — the dark green in the design preview is the wallpaper.
    s = 512
    img = canvas(s, s)
    digit_h = s * 0.435
    gap = s * 0.004
    w10 = glyph_digits_width("sage-sage", "10", digit_h, gap)
    draw_glyph_digits(img, "sage-sage", "10", digit_h, (s - w10) / 2, s * 0.102, gap=gap)
    w09 = glyph_digits_width("sage-sage", "09", digit_h, gap)
    draw_glyph_digits(img, "sage-sage", "09", digit_h, (s - w09) / 2, s * 0.463, gap=gap)
    save(img, "preview_aod_sage_stacked.png")


def aod_playful_date():
    # v1.8: Gochi Hand glyphs (same fractions as
    # WidgetUtils.drawPlayfulDate). Fixed sample Sat 5 Dec 2026.
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    pill = (0xCF, 0xD8, 0xDD, 255)
    word_h = s * 0.076
    month_w = glyph_width("playful-grey", "DECEMBER", word_h)
    draw_glyph_word(img, "playful-grey", "DECEMBER", word_h, (s - month_w) / 2, s * 0.157)
    digit_h = s * 0.435
    gap = s * 0.006
    day_w = glyph_digits_width("playful-cream", "05", digit_h, gap)
    draw_glyph_digits(img, "playful-cream", "05", digit_h, (s - day_w) / 2, s * 0.269, gap=gap)
    d.rounded_rectangle([s * 0.222, s * 0.75, s * 0.778, s * 0.861],
                        radius=s * 0.056, fill=pill)
    pill_w = glyph_width("playful-ink", "SATURDAY", word_h)
    draw_glyph_word(img, "playful-ink", "SATURDAY", word_h,
                    (s - pill_w) / 2, s * 0.75 + (s * 0.111 - word_h) / 2)
    save(img, "preview_aod_playful_date.png")


def aod_chunky_date():
    # v1.8: Baloo 2 ExtraBold glyphs (same fractions as
    # WidgetUtils.drawChunkyDate). Fixed sample Sat 5 Dec 2026.
    s = 512
    img = canvas(s, s)
    word_h = s * 0.072
    name_w = glyph_width("chunky-grey", "SATURDAY", word_h)
    draw_glyph_word(img, "chunky-grey", "SATURDAY", word_h, (s - name_w) / 2, s * 0.167)
    digit_h = s * 0.444
    gap = s * 0.006
    day_w = glyph_digits_width("chunky-grey", "05", digit_h, gap)
    draw_glyph_digits(img, "chunky-grey", "05", digit_h, (s - day_w) / 2, s * 0.259, gap=gap)
    month_w = glyph_width("chunky-grey", "DECEMBER", word_h)
    draw_glyph_word(img, "chunky-grey", "DECEMBER", word_h, (s - month_w) / 2, s * 0.741)
    save(img, "preview_aod_chunky_date.png")


def aod_playful_analog():
    # v1.8b: Gochi Hand glyphs (same fractions as
    # WidgetUtils.drawPlayfulAnalog). Fixed sample 10:09, Sat 5 Dec.
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    grey = (0xCF, 0xD8, 0xDD, 255)
    cream = (0xFE, 0xF8, 0xEC, 255)
    draw_glyph_date_label(img, d, "playful-grey", "playful-cream",
                          "SAT", "5", "DEC", s, grey, cream)
    cx, cy = s / 2, s * 0.556
    num_h = s * 0.2315
    w12 = glyph_digits_width("playful-cream", "12", num_h)
    draw_glyph_digits(img, "playful-cream", "12", num_h, cx - w12 / 2, s * 0.2685)
    draw_glyph_digits(img, "playful-cream", "3", num_h, s * 0.7593, s * 0.4444)
    w6 = glyph_digits_width("playful-cream", "6", num_h)
    draw_glyph_digits(img, "playful-cream", "6", num_h, cx - w6 / 2, s * 0.7222)
    draw_glyph_digits(img, "playful-cream", "9", num_h, s * 0.0926, s * 0.4444)
    thin = s * 0.012
    # Hands for 10:09: hour 304.5 deg, minute 54 deg, second 0 deg.
    # Dark offset copies mirror the Kotlin aodPaint shadow.
    hand(d, cx + 5, cy + 6, 304.5, s * 0.199, thin * 2.6, (0, 0, 0, 80))
    hand(d, cx + 5, cy + 6, 54.0, s * 0.278, thin * 1.25, (0, 0, 0, 80))
    hand(d, cx + 5, cy + 6, 0.0, s * 0.306, thin * 0.5, (0, 0, 0, 80))
    hand(d, cx, cy, 304.5, s * 0.199, thin * 2.6, grey)
    hand(d, cx, cy, 54.0, s * 0.278, thin * 1.25, cream)
    hand(d, cx, cy, 0.0, s * 0.306, thin * 0.5, grey)
    d.ellipse([cx - thin * 1.4, cy - thin * 1.4, cx + thin * 1.4, cy + thin * 1.4],
              fill=(0x9A, 0xA3, 0xB2, 255))
    save(img, "preview_aod_playful_analog.png")


def aod_chunky_digital():
    # v1.8b: Baloo 2 ExtraBold glyphs (same fractions as
    # WidgetUtils.drawChunkyDigital). Fixed sample 10:09, Sat 5 Dec.
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    grey = (0xCF, 0xD8, 0xDD, 255)
    digit_h = s * 0.3519
    draw_glyph_time(img, d, "chunky-grey", "10", "09", digit_h,
                    s * 0.3519, s, s * 0.0037, grey, grey)
    draw_glyph_date_line(img, d, "chunky-grey", "SAT", "5", "DEC", s, grey)
    save(img, "preview_aod_chunky_digital.png")


def aod_sage_analog():
    # v1.8b: Montserrat Black sage glyphs (same fractions as
    # WidgetUtils.drawSageAnalog). Fixed sample 10:09, Sat 5 Dec.
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    grey = (0xCF, 0xD8, 0xDD, 255)
    sage = (0x7F, 0xA0, 0x8D, 255)
    draw_glyph_date_label(img, d, "sage-sage", "sage-sage",
                          "SAT", "5", "DEC", s, sage, sage)
    cx, cy = s / 2, s * 0.556
    num_h = s * 0.2315
    w12 = glyph_digits_width("sage-sage", "12", num_h)
    draw_glyph_digits(img, "sage-sage", "12", num_h, cx - w12 / 2, s * 0.2685)
    draw_glyph_digits(img, "sage-sage", "3", num_h, s * 0.7593, s * 0.4444)
    w6 = glyph_digits_width("sage-sage", "6", num_h)
    draw_glyph_digits(img, "sage-sage", "6", num_h, cx - w6 / 2, s * 0.7222)
    draw_glyph_digits(img, "sage-sage", "9", num_h, s * 0.0926, s * 0.4444)
    thin = s * 0.012
    # Hands for 10:09: hour 304.5 deg, minute 54 deg, second 0 deg.
    hand(d, cx + 5, cy + 6, 304.5, s * 0.199, thin * 2.6, (0, 0, 0, 80))
    hand(d, cx + 5, cy + 6, 54.0, s * 0.278, thin * 1.25, (0, 0, 0, 80))
    hand(d, cx + 5, cy + 6, 0.0, s * 0.306, thin * 0.5, (0, 0, 0, 80))
    hand(d, cx, cy, 304.5, s * 0.199, thin * 2.6, sage)
    hand(d, cx, cy, 54.0, s * 0.278, thin * 1.25, sage)
    hand(d, cx, cy, 0.0, s * 0.306, thin * 0.5, grey)
    d.ellipse([cx - thin * 1.4, cy - thin * 1.4, cx + thin * 1.4, cy + thin * 1.4],
              fill=sage)
    save(img, "preview_aod_sage_analog.png")


def aod_sage_date():
    # v1.8b: Montserrat Black sage glyphs (same fractions as
    # WidgetUtils.drawSageDate). Fixed sample Sat 5 Dec 2026.
    s = 512
    img = canvas(s, s)
    sage = (0x7F, 0xA0, 0x8D, 255)
    word_h = s * 0.0722
    month_w = glyph_width("sage-sage", "DECEMBER", word_h)
    draw_glyph_word(img, "sage-sage", "DECEMBER", word_h, (s - month_w) / 2, s * 0.1667)
    digit_h = s * 0.4352
    gap = s * 0.0056
    day_w = glyph_digits_width("sage-sage", "05", digit_h, gap)
    draw_glyph_digits(img, "sage-sage", "05", digit_h, (s - day_w) / 2, s * 0.2685, gap=gap)
    name_w = glyph_width("sage-sage", "SATURDAY", word_h)
    draw_glyph_word(img, "sage-sage", "SATURDAY", word_h, (s - name_w) / 2, s * 0.7407)
    save(img, "preview_aod_sage_date.png")


def aod_outline_digital():
    # v1.8b: Baloo 2 ExtraBold stroke-only outline glyphs (same
    # fractions as WidgetUtils.drawOutlineDigital). Fixed sample
    # 10:09, Sat 5 Dec. Date line is solid chunky-grey.
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    grey = (0xCF, 0xD8, 0xDD, 255)
    digit_h = s * 0.3519
    draw_glyph_time(img, d, "chunky-outline-grey", "10", "09", digit_h,
                    s * 0.3519, s, s * 0.0037, grey, grey)
    draw_glyph_date_line(img, d, "chunky-grey", "SAT", "5", "DEC", s, grey)
    save(img, "preview_aod_outline_digital.png")


def aod_binary_clock():
    s = 512
    img = canvas(s, s)
    d = ImageDraw.Draw(img)
    # 10:09 -> digits [1, 0, 0, 9]; rows are bits 8/4/2/1 top to bottom.
    digits = [1, 0, 0, 9]
    dot_r = int(s * 0.052)
    col_xs = [0.20, 0.40, 0.60, 0.80]
    row_ys = [0.20, 0.38, 0.56, 0.74]
    bits = [8, 4, 2, 1]
    for col in range(4):
        for row in range(4):
            x, y = int(s * col_xs[col]), int(s * row_ys[row])
            if digits[col] & bits[row]:
                d.ellipse([x - dot_r + 5, y - dot_r + 6, x + dot_r + 5, y + dot_r + 6],
                          fill=(0, 0, 0, 110))
                d.ellipse([x - dot_r, y - dot_r, x + dot_r, y + dot_r], fill=WHITE)
            else:
                d.ellipse([x - dot_r, y - dot_r, x + dot_r, y + dot_r],
                          outline=(0x44, 0x44, 0x44, 255), width=3)
    aod_text(d, int(s * 0.30), int(s * 0.92), "HRS", font(26, bold=True), AOD_GREY)
    aod_text(d, int(s * 0.70), int(s * 0.92), "MIN", font(26, bold=True), AOD_GREY)
    save(img, "preview_aod_binary_clock.png")


# Word-clock grid (same rows/order as WidgetUtils.WORD_CLOCK_GRID).
# 10:09 rounds to 10 minutes -> IT IS TEN PAST TEN.
WORD_GRID = [
    ["IT", "IS"],
    ["FIVE", "TEN"],
    ["QUARTER", "TWENTY"],
    ["HALF", "PAST", "TO"],
    ["ONE", "TWO", "THREE", "FOUR"],
    ["FIVE", "SIX", "SEVEN", "EIGHT"],
    ["NINE", "TEN", "ELEVEN", "TWELVE"],
    ["O'CLOCK"],
]
WORD_ACTIVE = {(0, 0), (0, 1), (1, 1), (3, 1), (6, 1)}


def aod_word_clock():
    img = canvas(1024, 512)
    d = ImageDraw.Draw(img)
    text_size = int(512 * 0.085)
    f = font(text_size, bold=True)
    row_h = 512 / len(WORD_GRID)
    pad_x = int(1024 * 0.06)
    # Fixed 4-column grid (each word left-aligned in its column), same as
    # the Kotlin drawAodWordClock — short rows do not stretch edge to edge.
    col_w = (1024 - pad_x * 2) / 4
    for row, words in enumerate(WORD_GRID):
        baseline = row * row_h + row_h * 0.72
        for col, word in enumerate(words):
            fill = WHITE if (row, col) in WORD_ACTIVE else AOD_DIM
            d.text((pad_x + col * col_w + 5, baseline + 6), word, font=f,
                   fill=(0, 0, 0, 170), anchor="ls")
            d.text((pad_x + col * col_w, baseline), word, font=f, fill=fill,
                   anchor="ls")
    save(img, "preview_aod_word_clock.png")


def aod_edge_clock():
    img = canvas(1024, 512)
    d = ImageDraw.Draw(img)
    x = int(1024 * 0.07)
    aod_text(d, x, 276, "10:09", font_light(266), WHITE, anchor="ls")
    aod_text(d, x, 379, "Saturday, 5 December", font_light(51), AOD_GREY,
           anchor="ls")
    aod_text(d, x, 461, "75% · battery", font_light(51), AOD_GREY, anchor="ls")
    save(img, "preview_aod_edge_clock.png")


def sunrise_sunset():
    # Fixed sample for New Delhi, 5 December: sunrise 6:59 AM, sunset
    # 5:24 PM, daylight 10h 25m; sun at 10:09 is ~30% along the arc.
    # (The live widget computes the real times with SunriseCalculator.)
    img = canvas(1024, 512)
    d = ImageDraw.Draw(img)
    cx, horizon_y, arc_r = 512, int(512 * 0.62), int(1024 * 0.28)
    thin = int(512 * 0.014)
    d.arc([cx - arc_r, horizon_y - arc_r, cx + arc_r, horizon_y + arc_r],
          180, 360, fill=INK, width=thin)
    d.line([(int(1024 * 0.08), horizon_y), (int(1024 * 0.92), horizon_y)],
           fill=(0x88, 0x88, 0x88, 255), width=int(thin * 0.8))
    frac = 0.30
    a = math.radians(180 + 180 * frac)
    sun_x = cx + arc_r * math.cos(a)
    sun_y = horizon_y + arc_r * math.sin(a)
    d.ellipse([sun_x - 28, sun_y - 28, sun_x + 28, sun_y + 28], fill=ACCENT)
    text_c(d, int(1024 * 0.16), int(512 * 0.78), "SUNRISE", font(32, bold=True),
           INK2, anchor="mb")
    text_c(d, int(1024 * 0.16), int(512 * 0.92), "6:59 AM", font(59, bold=True),
           INK, anchor="mb")
    text_c(d, int(1024 * 0.84), int(512 * 0.78), "SUNSET", font(32, bold=True),
           INK2, anchor="mb")
    text_c(d, int(1024 * 0.84), int(512 * 0.92), "5:24 PM", font(59, bold=True),
           INK, anchor="mb")
    text_c(d, cx, int(512 * 0.92), "Daylight 10h 25m", font(32, bold=True), INK2,
           anchor="mb")
    save(img, "preview_sunrise_sunset.png")


def moon_phase_pro():
    # Same lunar-cycle math as moon_phase(); fixed sample shown in the
    # text is replaced by the computed values, like the live widget.
    import datetime
    known = datetime.datetime(2000, 1, 6, 18, 14, tzinfo=datetime.timezone.utc)
    now = datetime.datetime.now(datetime.timezone.utc)
    synodic = 29.530588853
    age = ((now - known).total_seconds() / 86400) % synodic
    illum = int((1 - math.cos(2 * math.pi * age / synodic)) / 2 * 100)
    if age < 1.84 or age > 27.69:
        name = "New Moon"
    elif age < 5.53:
        name = "Waxing Crescent"
    elif age < 9.22:
        name = "First Quarter"
    elif age < 12.91:
        name = "Waxing Gibbous"
    elif age < 16.61:
        name = "Full Moon"
    elif age < 20.30:
        name = "Waning Gibbous"
    elif age < 23.99:
        name = "Last Quarter"
    else:
        name = "Waning Crescent"
    img = canvas(1024, 512)
    d = ImageDraw.Draw(img)
    moon_size = int(512 * 0.92)
    moon = Image.new("RGBA", (1024, 512), (0, 0, 0, 0))
    md = ImageDraw.Draw(moon)
    mcx, mcy, mr = 41 + moon_size // 2, 21 + moon_size // 2, int(moon_size * 0.42)
    md.ellipse([mcx - mr, mcy - mr, mcx + mr, mcy + mr],
               fill=(0xED, 0xE8, 0xD6, 255))
    mask = Image.new("L", (1024, 512), 0)
    mk = ImageDraw.Draw(mask)
    f = illum / 100
    t = mr * (2 * f - 1)
    if age < synodic / 2:
        mk.ellipse([mcx - mr, mcy - mr, mcx - t, mcy + mr], fill=255)
    else:
        mk.ellipse([mcx + t, mcy - mr, mcx + mr, mcy + mr], fill=255)
    moon.paste((0, 0, 0, 0), (0, 0), mask)
    img.alpha_composite(moon)
    d.ellipse([mcx - mr, mcy - mr, mcx + mr, mcy + mr],
              outline=(0xCF, 0xC8, 0xB4, 255), width=4)
    text_x = int(1024 * 0.48)
    text_c(d, text_x, int(512 * 0.34), name, font(51, bold=True), INK,
           anchor="ls")
    text_c(d, text_x, int(512 * 0.56), f"{illum}% lit tonight", font(49),
           INK2, anchor="ls")
    text_c(d, text_x, int(512 * 0.76), f"Age {age:.1f} days", font(49), INK2,
           anchor="ls")
    save(img, "preview_moon_phase_pro.png")


def main():
    line_clock()
    date_day()
    pixel_signature()
    pixel_sig_blue()
    pixel_sig_pink()
    pixel_sig_white()
    pixel_sig_mint()
    retro_pixel()
    pixel_outline()
    analog_white()
    analog_dark()
    analog_scalloped_dark()
    analog_scalloped_mint()
    analog_date()
    activity()
    battery_ring()
    steps_ring()
    weather()
    wind_compass()
    countdown()
    calendar()
    music()
    search()
    notes()
    nothing_dot_clock()
    nothing_cpu()
    nothing_world_clock()
    nothing_sunrise()
    nothing_pomodoro()
    nothing_music()
    nothing_clipboard()
    nothing_countdown()
    nothing_fidget()
    nothing_red_dot_clock()
    nothing_red_outline_date()
    nothing_red_analog()
    nothing_red_battery()
    nothing_red_steps()
    nothing_red_weather()
    music_spotify()
    music_yt()
    music_minimal()
    music_banner()
    music_vinyl()
    water_intake()
    screen_time()
    quick_dial()
    today_schedule()
    habit_streak()
    quick_note()
    checklist()
    calculator()
    torch()
    wifi()
    bluetooth()
    stopwatch()
    timer()
    sound_mode()
    brightness()
    shortcuts()
    tools_clipboard()
    today_alarm()
    storage()
    moon_phase()
    photo_frame()
    daily_quote()
    sketch_drawables()
    digital_3d_block()
    digital_neon_3d()
    digital_glass_3d()
    digital_metal_3d()
    digital_clay_3d()
    digital_minimal_3d()
    digital_aurora_3d()
    digital_gold_3d()
    digital_outline_neon_3d()
    digital_wood_3d()
    analog_roman_3d()
    analog_sunset_3d()
    ram_memory()
    network_speed()
    data_usage()
    volume_control()
    sketch_checklist()
    aod_digital_clock()
    aod_analog_clock()
    aod_date_clock()
    aod_music()
    aod_battery()
    aod_notes()
    aod_moon_ring()
    aod_blob_analog()
    aod_bold_condensed_date()
    aod_playful_handdrawn()
    aod_serif_stacked()
    aod_chunky_numerals()
    aod_sage_stacked()
    aod_playful_date()
    aod_chunky_date()
    aod_playful_analog()
    aod_chunky_digital()
    aod_sage_analog()
    aod_sage_date()
    aod_outline_digital()
    aod_binary_clock()
    aod_word_clock()
    aod_edge_clock()
    sunrise_sunset()
    moon_phase_pro()
    print("done: 103 previews")


if __name__ == "__main__":
    main()
