#!/usr/bin/env python3
# توليد أيقونة التطبيق الجديدة v1.7 — كتاب مفتوح + خريطة/مسار مغامرة + نجمة
# ثم نسخ أحجام mipmap كاملة + نسخة PNG كبيرة للتسليم
import os
from PIL import Image, ImageDraw, ImageFilter

def rounded(draw, box, radius, fill):
    draw.rounded_rectangle(box, radius=radius, fill=fill)

def make_icon(size):
    S = 512  # نعمل على 512 ثم نصغّر
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # ===== الخلفية: تدرج بنفسجي-كحلي مع زوايا مستديرة (شكل Squircle تقريبي) =====
    bg = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    bd = ImageDraw.Draw(bg)
    bd.rounded_rectangle([8, 8, S-8, S-8], radius=110, fill=(15, 20, 46, 255))
    # طبقة تدرج علوي
    grad = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    gd = ImageDraw.Draw(grad)
    for i in range(S):
        t = i / S
        c = (int(15 + 60*t), int(20 + 30*t), int(46 + 120*t), 255)
        gd.line([(0, i), (S, i)], fill=c)
    mask = Image.new("L", (S, S), 0)
    md = ImageDraw.Draw(mask)
    md.rounded_rectangle([8, 8, S-8, S-8], radius=110, fill=255)
    bg = Image.composite(grad, bg, mask)
    img = bg

    d = ImageDraw.Draw(img)

    # ===== الكتاب المفتوح (رمز الدراسة) =====
    # صفحة يسار (بيلوبها قليلاً)
    book_left = [(70, 175), (248, 150), (248, 330), (70, 360)]
    d.polygon(book_left, fill=(255, 248, 225, 255), outline=(255, 179, 0, 255))
    # صفحة يمين
    book_right = [(248, 150), (426, 175), (426, 360), (248, 330)]
    d.polygon(book_right, fill=(255, 255, 245, 255), outline=(255, 179, 0, 255))
    # خطوط النص في الصفحتين
    for i in range(4):
        y = 205 + i * 38
        d.line([(100, y), (225, y - 6)], fill=(120, 134, 156, 255), width=7)
        d.line([(275, y - 6), (395, y)], fill=(120, 134, 156, 255), width=7)

    # ===== المسار المتعرج (خريطة المغامرة) =====
    # مسار منقّط أبيض من أسفل الكتاب إلى النجمة
    pts = [(120, 420), (180, 380), (150, 330)]  # غير مستعمل؛ مسارنا إلى النجمة العلوية
    path = [(256, 250), (200, 120), (300, 80), (256, 20)]
    for i in range(len(path) - 1):
        d.line([path[i], path[i+1]], fill=(124, 77, 255, 230), width=16)
    # نقاط المسار
    for p in path:
        d.ellipse([p[0]-13, p[1]-13, p[0]+13, p[1]+13], fill=(255, 213, 79, 255))

    # ===== النجمة (الإنجاز) =====
    import math
    cx, cy = 256, 140
    R, r = 95, 42
    star = []
    for i in range(10):
        ang = math.pi/2 + i * math.pi/5
        rad = R if i % 2 == 0 else r
        star.append((cx + rad*math.cos(ang), cy - rad*math.sin(ang)))
    # ظل خفيف للنجمة
    sh = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    sd = ImageDraw.Draw(sh)
    sd.polygon([(x+6, y+8) for x, y in star], fill=(0, 0, 0, 90))
    sh = sh.filter(ImageFilter.GaussianBlur(6))
    img = Image.alpha_composite(img, sh)
    d = ImageDraw.Draw(img)
    # النجمة ذهبية متدرجة
    st = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    std = ImageDraw.Draw(st)
    std.polygon(star, fill=(255, 213, 79, 255))
    std.line(star + [star[0]], fill=(255, 143, 0, 255), width=6, joint="curve")
    img = Image.alpha_composite(img, st)
    d = ImageDraw.Draw(img)

    # ===== الشرارات الصغيرة =====
    sparkle = [(80, 100), (430, 180), (410, 300)]
    for sx, sy in sparkle:
        d.line([(sx-11, sy), (sx+11, sy)], fill=(255, 255, 255, 200), width=5)
        d.line([(sx, sy-11), (sx, sy+11)], fill=(255, 255, 255, 200), width=5)

    return img.resize((size, size), Image.LANCZOS)

base = "/home/z/my-project/Ijtima3iyatGame/app/src/main/res"
# أحجام mipmap
for dpi, size in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]:
    icon = make_icon(size)
    icon.save(f"{base}/mipmap-{dpi}/ic_launcher.png")
    icon.save(f"{base}/mipmap-{dpi}/ic_launcher_round.png")

# نسخة PNG كبيرة للتسليم (512 + 1024)
os.makedirs("/home/z/my-project/download", exist_ok=True)
make_icon(512).save("/home/z/my-project/download/app_icon_512.png")
make_icon(1024).save("/home/z/my-project/download/app_icon_1024.png")
print("icons generated ✓")
