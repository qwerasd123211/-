from pathlib import Path
from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
OUT_DIR = ROOT / "outputs" / "er_diagram"
OUT_DIR.mkdir(parents=True, exist_ok=True)

W, H = 1700, 1100
BG = (255, 255, 255)
ENTITY = (105, 145, 215)
ATTR = (68, 190, 148)
REL = (64, 82, 122)
LINE = (172, 184, 184)
TEXT_WHITE = (255, 255, 255)
TEXT_DARK = (28, 45, 60)


def get_font(size=24, bold=False):
    candidates = [
        Path("C:/Windows/Fonts/msyhbd.ttc" if bold else "C:/Windows/Fonts/msyh.ttc"),
        Path("C:/Windows/Fonts/simhei.ttf"),
        Path("C:/Windows/Fonts/simsun.ttc"),
    ]
    for p in candidates:
        if p.exists():
            return ImageFont.truetype(str(p), size)
    return ImageFont.load_default()


FONT = get_font(24, True)
FONT_SMALL = get_font(20, True)
FONT_CARD = get_font(17, True)


img = Image.new("RGB", (W, H), BG)
draw = ImageDraw.Draw(img)


def center_text(box, text, font, fill=TEXT_WHITE):
    x1, y1, x2, y2 = box
    bbox = draw.textbbox((0, 0), text, font=font)
    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
    draw.text((x1 + (x2 - x1 - tw) / 2, y1 + (y2 - y1 - th) / 2 - 1), text, font=font, fill=fill)


def ellipse(cx, cy, text, rx=70, ry=30):
    box = (cx - rx, cy - ry, cx + rx, cy + ry)
    draw.ellipse(box, fill=ATTR)
    center_text(box, text, FONT_SMALL)
    return box


def rect(cx, cy, text, w=150, h=76):
    box = (cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)
    draw.rectangle(box, fill=ENTITY)
    center_text(box, text, FONT)
    return box


def diamond(cx, cy, text, w=150, h=84, angle_text=False):
    pts = [(cx, cy - h / 2), (cx + w / 2, cy), (cx, cy + h / 2), (cx - w / 2, cy)]
    draw.polygon(pts, fill=REL)
    if angle_text:
        # 参考图里部分关系文字有倾斜效果，这里保持可读性，仍居中显示。
        pass
    center_text((cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2), text, FONT_SMALL)
    return (cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)


def line(p1, p2, width=1):
    draw.line((p1[0], p1[1], p2[0], p2[1]), fill=LINE, width=width)


def label(x, y, text):
    draw.text((x, y), text, font=get_font(18), fill=TEXT_DARK)


def connect_entity_attrs(entity_center, attrs):
    ex, ey = entity_center
    for ax, ay, name, rx in attrs:
        line((ex, ey), (ax, ay))
        ellipse(ax, ay, name, rx=rx)


def connect(a, b, rel, card_a="", card_b="", rel_size=(142, 78)):
    ax, ay = a
    bx, by = b
    rx, ry = rel
    line((ax, ay), (rx, ry))
    line((rx, ry), (bx, by))
    if card_a:
        label((ax * 0.72 + rx * 0.28), (ay * 0.72 + ry * 0.28) - 18, card_a)
    if card_b:
        label((bx * 0.72 + rx * 0.28), (by * 0.72 + ry * 0.28) - 18, card_b)


# 标题
draw.text((48, 32), "ThermoGuard 多端智能温控监控系统 ER 图", font=get_font(34, True), fill=(38, 65, 82))
draw.line((48, 82, 1652, 82), fill=(222, 228, 228), width=2)

# 实体位置
pos = {
    "用户": (260, 270),
    "传感器": (670, 270),
    "温度记录": (1160, 270),
    "告警记录": (1160, 675),
    "共享组": (260, 675),
    "组成员": (670, 675),
    "同步记录": (260, 955),
    "场景配置": (670, 955),
}

for name, p in pos.items():
    rect(*p, name)

# 属性
connect_entity_attrs(pos["用户"], [
    (105, 155, "用户ID", 62),
    (245, 128, "用户名", 62),
    (390, 155, "密码哈希", 72),
    (92, 280, "角色", 55),
    (165, 410, "创建时间", 70),
    (350, 410, "登录令牌", 70),
])

connect_entity_attrs(pos["传感器"], [
    (520, 135, "传感器ID", 72),
    (670, 115, "名称", 55),
    (820, 135, "位置", 55),
    (895, 270, "设备MAC", 72),
    (510, 410, "高温阈值", 72),
    (675, 430, "低温阈值", 72),
    (840, 405, "启用状态", 72),
])

connect_entity_attrs(pos["温度记录"], [
    (1015, 130, "记录ID", 62),
    (1165, 105, "温度", 55),
    (1315, 130, "湿度", 55),
    (1465, 265, "电量", 55),
    (1350, 410, "信号强度", 75),
    (1155, 430, "采集时间", 72),
])

connect_entity_attrs(pos["告警记录"], [
    (970, 535, "告警ID", 62),
    (1110, 505, "告警级别", 72),
    (1265, 525, "告警类型", 72),
    (1480, 675, "当前温度", 72),
    (1335, 840, "触发阈值", 72),
    (1160, 865, "处理状态", 72),
    (970, 820, "告警时间", 72),
])

connect_entity_attrs(pos["共享组"], [
    (90, 565, "共享组ID", 75),
    (245, 520, "组名", 55),
    (405, 565, "邀请码", 62),
    (90, 750, "创建者", 62),
    (260, 820, "创建时间", 72),
])

connect_entity_attrs(pos["组成员"], [
    (535, 555, "成员ID", 62),
    (680, 525, "组内角色", 72),
    (825, 565, "加入时间", 72),
])

connect_entity_attrs(pos["同步记录"], [
    (90, 920, "同步ID", 62),
    (235, 845, "设备ID", 62),
    (420, 920, "最后拉取", 70),
    (410, 1030, "最后推送", 70),
])

connect_entity_attrs(pos["场景配置"], [
    (520, 845, "场景ID", 62),
    (670, 820, "场景名称", 72),
    (825, 850, "显示名称", 72),
    (505, 1050, "高温阈值", 72),
    (675, 1060, "低温阈值", 72),
    (845, 1030, "启用状态", 72),
])

# 关系菱形
connect(pos["用户"], pos["传感器"], (465, 270), "1", "M")
diamond(465, 270, "拥有")

connect(pos["传感器"], pos["温度记录"], (910, 270), "1", "M")
diamond(910, 270, "采集")

connect(pos["传感器"], pos["告警记录"], (910, 480), "1", "M")
diamond(910, 480, "触发")

connect(pos["用户"], pos["共享组"], (260, 475), "1", "M")
diamond(260, 475, "创建")

connect(pos["用户"], pos["组成员"], (465, 600), "1", "M")
diamond(465, 600, "加入")

connect(pos["组成员"], pos["共享组"], (465, 735), "M", "1")
diamond(465, 735, "属于")

connect(pos["用户"], pos["同步记录"], (260, 820), "1", "M")
diamond(260, 820, "同步")

connect(pos["场景配置"], pos["传感器"], (670, 785), "M", "M")
diamond(670, 785, "应用")

# 角落说明
note = "图例：蓝色矩形=实体，绿色椭圆=属性，深蓝菱形=关系，1/M=基数"
draw.text((50, 1060), note, font=get_font(20), fill=(92, 105, 116))

out = OUT_DIR / "ThermoGuard_ER_仿参考图.png"
img.save(out)
print(out)
