import math
import os
import struct
import subprocess
import wave
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "outputs" / "thermoguard_video"
SLIDES_DIR = OUT / "slides"
AUDIO_DIR = OUT / "audio"
WIDTH, HEIGHT = 960, 540
FPS = 2


SLIDES = [
    {
        "title": "多端智能温控监控系统",
        "subtitle": "分层架构设计 · 技术栈说明 · 项目定位",
        "body": ["基于 Android 与 Node.js 的跨平台温湿度监测与控制系统"],
        "voice": "大家好，今天给大家介绍我们的课程项目，ThermoGuard 多端智能温控监控系统。这是一个基于 Android 平台开发的跨平台温湿度监测与控制系统，集成了云端服务和 AI 智能分析能力。",
        "kind": "cover",
    },
    {
        "title": "项目功能概述",
        "subtitle": "八大核心能力覆盖监测、告警、分析与共享",
        "body": ["多传感器实时监测", "三级告警系统", "历史趋势分析", "场景模式切换", "DeepSeek AI 助手", "云端数据同步", "共享组数据共享", "多端扩展预留"],
        "voice": "本项目实现了八大核心功能。首先是多传感器实时监测，我们通过自定义温度计控件在仪表盘上展示四个传感器的实时数据。其次是三级告警系统，支持蜂鸣声音、系统通知和弹窗预警三种方式。第五，我们接入了 DeepSeek 大模型作为 AI 助手，可以根据实时数据给出温控建议。",
        "kind": "features",
    },
    {
        "title": "系统架构设计",
        "subtitle": "移动端、本地数据层、云端服务三层协同",
        "body": ["Android 原生开发：MVVM + Hilt + Retrofit", "本地数据：Room 数据库缓存传感器与告警记录", "服务端：Node.js + Express + SQLite / MySQL", "认证与同步：JWT 登录鉴权，RESTful API 数据交换"],
        "voice": "系统的整体架构分为三层。移动端采用 Android 原生开发，使用 MVVM 架构和 Hilt 依赖注入，网络请求通过 Retrofit 完成，本地数据存储使用 Room 数据库。服务端使用 Node.js 和 Express 框架，数据存储选用 SQLite 文件数据库，认证采用 JWT 方式。",
        "kind": "architecture",
    },
    {
        "title": "核心模块：仪表盘与传感器卡片",
        "subtitle": "自定义控件让实时温度更直观",
        "body": ["ThermometerView：Canvas 绘制温度计", "显示范围：-20°C 到 80°C", "SensorCardAdapter：渲染四个传感器卡片", "最近 20 个数据点形成趋势图", "卡片颜色随阈值状态动态变化"],
        "voice": "仪表盘模块包含两个自定义控件。ThermometerView 是我们用 Canvas 绘制的温度计控件，支持零下二十度到八十度的显示范围，温度变化时有数字滚动动画。SensorCardAdapter 负责渲染传感器卡片，每个卡片显示当前位置、当前温度和最近二十个数据点的趋势图，卡片颜色会根据温度是否超阈值而动态变化。",
        "kind": "dashboard",
    },
    {
        "title": "核心模块：告警系统",
        "subtitle": "预警、严重、紧急三级联动",
        "body": ["90% 阈值：预警", "100% 阈值：严重告警", "110% 阈值：紧急告警", "AudioTrack 实时生成 800Hz 蜂鸣声", "通知、弹窗、声音三种提醒方式", "DND 免打扰：22:00 - 07:00 自动静音"],
        "voice": "告警系统实现了三级预警机制，当温度超过阈值的百分之九十时触发预警，达到百分之一百时触发严重告警，超过百分之一百一十时触发紧急告警。告警声音使用 AudioTrack 流模式直接生成八百赫兹正弦波，无需准备任何音频文件。系统还支持 DND 免打扰模式，夜间十点到早上七点自动静音。",
        "kind": "alerts",
    },
    {
        "title": "核心模块：AI 助手与场景模式",
        "subtitle": "把实时数据注入大模型上下文",
        "body": ["DeepSeek API：智能温控问答", "上下文注入：实时温度、湿度、告警状态", "四种场景：回家、离家、睡眠、节能", "场景切换后自动同步高低温阈值"],
        "voice": "AI 助手通过 Retrofit 对接 DeepSeek 大模型，会将实时传感器数据注入上下文，给出智能温控建议。场景模式支持回家、离家、睡眠、节能四种模式，每个模式配置不同的高低温阈值，切换场景后告警阈值会自动同步更新。",
        "kind": "ai",
    },
    {
        "title": "核心代码片段：服务端 API",
        "subtitle": "登录鉴权与 RESTful 服务接口",
        "body": ["bcrypt：密码哈希校验", "JWT：生成 7 天有效访问令牌", "RESTful API：认证、传感器、温度、告警、AI 代理", "约 35 个端点支撑 App 与 Web 控制台"],
        "voice": "这是服务端用户登录接口的实现。使用 bcrypt 对密码进行哈希校验，通过 JWT 生成七天有效的访问令牌。服务端采用 RESTful 设计，提供了用户认证、传感器管理、温度数据上传、历史查询、告警记录、AI 代理等三十五个 API 端点。",
        "kind": "api",
    },
    {
        "title": "功能演示",
        "subtitle": "从实时监测到共享组协作",
        "body": ["仪表盘四路温度实时刷新", "温度超阈值后卡片变色", "睡眠场景自动收紧阈值并静音", "告警弹窗支持处理或忽略", "AI 助手回答温控问题", "共享组通过邀请码加入并查看组内数据"],
        "voice": "接下来我们看一下具体的功能演示。首先是仪表盘页面，四个传感器的温度实时更新，温度计控件显示主传感器温度。当某个传感器温度超过阈值时，对应卡片会变成橙色或红色。切换到睡眠场景后，告警阈值自动收紧，系统自动静音。告警触发时会有弹窗提示，用户可以处理或忽略。AI 助手可以回答温控相关问题。共享组功能允许用户通过邀请码加入组内数据共享。",
        "kind": "demo",
    },
    {
        "title": "项目总结与扩展",
        "subtitle": "已完成 Android 端功能与 Node.js 服务端部署",
        "body": ["技术亮点：AudioTrack 程序化蜂鸣声", "技术亮点：Canvas 自定义温度计控件", "技术亮点：弹窗、通知、蜂鸣三级预警体系", "后续扩展：Uniapp 多端适配与更多真实设备接入"],
        "voice": "项目已完成 Android 端的全部功能开发和 Node.js 服务端的部署。由于团队成员未参与，Uniapp 多端适配还未实现，这也是后续的扩展方向。项目的技术亮点包括使用 AudioTrack 程序化生成告警蜂鸣声、自定义 Canvas 绘制温度计控件，以及弹窗、通知、蜂鸣组成的三级预警体系。感谢大家的观看！",
        "kind": "summary",
    },
]


def font(size: int, bold: bool = False):
    candidates = [
        Path("C:/Windows/Fonts/msyhbd.ttc" if bold else "C:/Windows/Fonts/msyh.ttc"),
        Path("C:/Windows/Fonts/simhei.ttf"),
        Path("C:/Windows/Fonts/arial.ttf"),
    ]
    for path in candidates:
        if path.exists():
            return ImageFont.truetype(str(path), size)
    return ImageFont.load_default()


F_TITLE = font(46, True)
F_SUBTITLE = font(24)
F_BODY = font(22)
F_SMALL = font(16)
F_MONO = font(19)


def text_size(draw, text, fnt):
    box = draw.textbbox((0, 0), text, font=fnt)
    return box[2] - box[0], box[3] - box[1]


def wrap_text(draw, text, fnt, max_width):
    lines, line = [], ""
    for ch in text:
        trial = line + ch
        if text_size(draw, trial, fnt)[0] <= max_width:
            line = trial
        else:
            if line:
                lines.append(line)
            line = ch
    if line:
        lines.append(line)
    return lines


def rounded(draw, xy, r, fill, outline=None, width=1):
    draw.rounded_rectangle(xy, radius=r, fill=fill, outline=outline, width=width)


def draw_header(draw, slide, index):
    draw.text((52, 38), f"THERMOGUARD · {index:02d}", font=F_SMALL, fill=(112, 210, 190))
    draw.text((52, 72), slide["title"], font=F_TITLE, fill=(242, 248, 246))
    draw.text((55, 132), slide["subtitle"], font=F_SUBTITLE, fill=(176, 190, 199))
    draw.line((52, 168, 908, 168), fill=(44, 75, 82), width=2)


def draw_caption(draw, voice):
    lines = wrap_text(draw, voice, font(18), 840)
    lines = lines[:3]
    y = 462
    rounded(draw, (48, 446, 912, 518), 12, (12, 22, 28), (37, 72, 78), 1)
    for line in lines:
        draw.text((68, y), line, font=font(18), fill=(210, 225, 224))
        y += 23


def draw_feature_grid(draw, items):
    colors = [(26, 188, 156), (255, 184, 77), (93, 173, 226), (255, 107, 107)]
    for i, item in enumerate(items):
        x = 70 + (i % 4) * 210
        y = 205 + (i // 4) * 105
        rounded(draw, (x, y, x + 174, y + 74), 10, (18, 36, 44), (52, 92, 98), 1)
        draw.ellipse((x + 16, y + 18, x + 44, y + 46), fill=colors[i % len(colors)])
        for j, line in enumerate(wrap_text(draw, item, F_SMALL, 105)[:2]):
            draw.text((x + 56, y + 20 + j * 22), line, font=F_SMALL, fill=(235, 245, 244))


def draw_architecture(draw):
    blocks = [("Android App", "MVVM · Hilt · Retrofit"), ("Local Data", "Room · Cache · DAO"), ("Node.js Server", "Express · JWT · SQLite")]
    for i, (name, desc) in enumerate(blocks):
        x = 86 + i * 292
        rounded(draw, (x, 222, x + 220, 332), 12, (17, 38, 48), (75, 137, 145), 2)
        draw.text((x + 24, 250), name, font=font(24, True), fill=(245, 250, 248))
        draw.text((x + 24, 289), desc, font=F_SMALL, fill=(163, 212, 211))
        if i < len(blocks) - 1:
            draw.line((x + 232, 277, x + 278, 277), fill=(255, 184, 77), width=4)
            draw.polygon([(x + 278, 277), (x + 266, 270), (x + 266, 284)], fill=(255, 184, 77))


def draw_thermometer(draw):
    x, y = 112, 212
    draw.rounded_rectangle((x, y, x + 48, y + 178), radius=24, outline=(91, 184, 196), width=4, fill=(14, 31, 37))
    draw.ellipse((x - 18, y + 150, x + 66, y + 234), fill=(255, 107, 107), outline=(255, 184, 77), width=4)
    draw.rounded_rectangle((x + 14, y + 55, x + 34, y + 176), radius=10, fill=(255, 107, 107))
    draw.text((200, 230), "26.8°C", font=font(54, True), fill=(245, 250, 248))
    draw.text((204, 294), "客厅 · 实时主传感器", font=F_BODY, fill=(164, 215, 215))
    for i in range(20):
        h = 15 + int(28 * (0.5 + 0.5 * math.sin(i * 0.6)))
        draw.rectangle((516 + i * 17, 322 - h, 526 + i * 17, 322), fill=(26, 188, 156))


def draw_alert_ladder(draw):
    levels = [("90%", "预警", (255, 210, 77)), ("100%", "严重", (255, 137, 62)), ("110%", "紧急", (255, 80, 80))]
    for i, (pct, name, color) in enumerate(levels):
        y = 218 + i * 70
        rounded(draw, (98, y, 820, y + 48), 10, (19, 34, 42), tuple(max(0, c - 35) for c in color), 2)
        draw.rectangle((118, y + 15, 118 + i * 150 + 260, y + 33), fill=color)
        draw.text((700, y + 10), f"{pct} · {name}", font=font(22, True), fill=(248, 250, 248))


def draw_code(draw):
    code = [
        "const token = jwt.sign({ id, username, role }, JWT_SECRET, {",
        "  expiresIn: '7d'",
        "});",
        "app.post('/api/auth/login', async (req, res) => {",
        "  const ok = bcrypt.compareSync(password, hash);",
        "  if (!ok) return res.status(401).json({ error });",
        "  res.json({ code: 0, token });",
        "});",
    ]
    rounded(draw, (90, 205, 870, 398), 10, (10, 20, 27), (46, 86, 94), 1)
    for i, line in enumerate(code):
        color = (160, 222, 212) if i in (0, 3) else (218, 226, 230)
        draw.text((120, 226 + i * 21), line, font=F_MONO, fill=color)


def draw_body_list(draw, items, start_y=205):
    for i, item in enumerate(items):
        y = start_y + i * 42
        draw.ellipse((76, y + 6, 92, y + 22), fill=(26, 188, 156))
        for j, line in enumerate(wrap_text(draw, item, F_BODY, 760)[:2]):
            draw.text((112, y + j * 24), line, font=F_BODY, fill=(229, 239, 238))


def render_slide(slide, index):
    img = Image.new("RGB", (WIDTH, HEIGHT), (7, 15, 21))
    draw = ImageDraw.Draw(img)
    for r in range(0, 700, 80):
        draw.arc((WIDTH - r - 70, -r // 2, WIDTH + r, r), 180, 320, fill=(13, 52, 58), width=1)
    draw_header(draw, slide, index)

    if slide["kind"] == "cover":
        rounded(draw, (64, 210, 896, 368), 18, (13, 35, 43), (47, 110, 112), 2)
        draw.text((96, 244), "ThermoGuard", font=font(62, True), fill=(249, 252, 250))
        draw.text((100, 318), slide["body"][0], font=F_BODY, fill=(176, 226, 220))
    elif slide["kind"] == "features":
        draw_feature_grid(draw, slide["body"])
    elif slide["kind"] == "architecture":
        draw_architecture(draw)
        draw_body_list(draw, slide["body"], 370)
    elif slide["kind"] == "dashboard":
        draw_thermometer(draw)
        draw_body_list(draw, slide["body"], 360)
    elif slide["kind"] == "alerts":
        draw_alert_ladder(draw)
        draw_body_list(draw, slide["body"][3:], 395)
    elif slide["kind"] == "api":
        draw_code(draw)
        draw_body_list(draw, slide["body"], 410)
    else:
        draw_body_list(draw, slide["body"])

    draw_caption(draw, slide["voice"])
    path = SLIDES_DIR / f"slide_{index:02d}.jpg"
    img.save(path, quality=92)
    return path


def speak_to_wav(text_path: Path, wav_path: Path):
    ps1 = AUDIO_DIR / "speak.ps1"
    ps1.write_text(
        f"""
Add-Type -AssemblyName System.Speech
$s = New-Object System.Speech.Synthesis.SpeechSynthesizer
$v = $s.GetInstalledVoices() | Where-Object {{ $_.VoiceInfo.Culture.Name -eq 'zh-CN' }} | Select-Object -First 1
if ($v) {{ $s.SelectVoice($v.VoiceInfo.Name) }}
$s.Rate = 2
$s.Volume = 100
$s.SetOutputToWaveFile('{str(wav_path).replace("'", "''")}')
$text = [System.IO.File]::ReadAllText('{str(text_path).replace("'", "''")}', [System.Text.Encoding]::UTF8)
$s.Speak($text)
$s.Dispose()
""",
        encoding="utf-8-sig",
    )
    subprocess.run(
        ["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", str(ps1)],
        check=True,
        cwd=str(ROOT),
    )


def make_audio():
    wavs = []
    for i, slide in enumerate(SLIDES, 1):
        txt = AUDIO_DIR / f"voice_{i:02d}.txt"
        wav = AUDIO_DIR / f"voice_{i:02d}.wav"
        txt.write_text(slide["voice"], encoding="utf-8")
        speak_to_wav(txt, wav)
        wavs.append(wav)

    combined = AUDIO_DIR / "thermoguard_narration.wav"
    params = None
    frames = []
    for wav in wavs:
        with wave.open(str(wav), "rb") as w:
            if params is None:
                params = w.getparams()
            frames.append(w.readframes(w.getnframes()))
            silence_frames = int(w.getframerate() * 0.5)
            frames.append(b"\x00" * silence_frames * w.getnchannels() * w.getsampwidth())
    with wave.open(str(combined), "wb") as out:
        out.setparams(params)
        out.writeframes(b"".join(frames))
    return combined, wavs


def riff_chunk(tag, data):
    pad = b"\x00" if len(data) % 2 else b""
    return tag + struct.pack("<I", len(data)) + data + pad


def list_chunk(kind, data):
    return b"LIST" + struct.pack("<I", len(data) + 4) + kind + data + (b"\x00" if len(data) % 2 else b"")


def make_avi(slide_paths, wav_path):
    with wave.open(str(wav_path), "rb") as w:
        channels = w.getnchannels()
        sample_rate = w.getframerate()
        sample_width = w.getsampwidth()
        audio = w.readframes(w.getnframes())

    block_align = channels * sample_width
    avg_bytes_per_sec = sample_rate * block_align
    audio_duration = len(audio) / avg_bytes_per_sec
    per_slide = audio_duration / len(slide_paths)
    frames_per_slide = max(2, int(math.ceil(per_slide * FPS)))

    video_frames = []
    for path in slide_paths:
        data = path.read_bytes()
        for _ in range(frames_per_slide):
            video_frames.append(data)
    total_frames = len(video_frames)
    max_frame = max(len(f) for f in video_frames)

    avih = struct.pack(
        "<IIIIIIIIII4I",
        int(1_000_000 / FPS),
        avg_bytes_per_sec + max_frame * FPS,
        0,
        0x10,
        total_frames,
        0,
        2,
        max_frame,
        WIDTH,
        HEIGHT,
        0,
        0,
        0,
        0,
    )
    v_strh = struct.pack(
        "<4s4sIHHIIIIIIIIhhhh",
        b"vids",
        b"MJPG",
        0,
        0,
        0,
        0,
        1,
        FPS,
        0,
        total_frames,
        max_frame,
        0xFFFFFFFF,
        0,
        0,
        0,
        WIDTH,
        HEIGHT,
    )
    v_strf = struct.pack("<IiiHH4sIiiII", 40, WIDTH, HEIGHT, 1, 24, b"MJPG", max_frame, 0, 0, 0, 0)
    a_samples = len(audio) // block_align
    a_strh = struct.pack(
        "<4s4sIHHIIIIIIIIhhhh",
        b"auds",
        b"\x00\x00\x00\x00",
        0,
        0,
        0,
        0,
        block_align,
        avg_bytes_per_sec,
        0,
        a_samples,
        16384,
        0xFFFFFFFF,
        block_align,
        0,
        0,
        0,
        0,
    )
    a_strf = struct.pack("<HHIIHH", 1, channels, sample_rate, avg_bytes_per_sec, block_align, sample_width * 8)

    hdrl = (
        riff_chunk(b"avih", avih)
        + list_chunk(b"strl", riff_chunk(b"strh", v_strh) + riff_chunk(b"strf", v_strf))
        + list_chunk(b"strl", riff_chunk(b"strh", a_strh) + riff_chunk(b"strf", a_strf))
    )

    movi_parts = []
    index = []
    offset = 4
    bytes_per_frame = int(avg_bytes_per_sec / FPS)
    apos = 0
    for frame in video_frames:
        chunk = riff_chunk(b"00dc", frame)
        movi_parts.append(chunk)
        index.append((b"00dc", 0x10, offset, len(frame)))
        offset += len(chunk)

        aseg = audio[apos : apos + bytes_per_frame]
        apos += len(aseg)
        if aseg:
            chunk = riff_chunk(b"01wb", aseg)
            movi_parts.append(chunk)
            index.append((b"01wb", 0, offset, len(aseg)))
            offset += len(chunk)
    if apos < len(audio):
        aseg = audio[apos:]
        chunk = riff_chunk(b"01wb", aseg)
        movi_parts.append(chunk)
        index.append((b"01wb", 0, offset, len(aseg)))

    movi = list_chunk(b"movi", b"".join(movi_parts))
    idx = b"".join(struct.pack("<4sIII", tag, flags, off, size) for tag, flags, off, size in index)
    body = list_chunk(b"hdrl", hdrl) + movi + riff_chunk(b"idx1", idx)
    avi = b"RIFF" + struct.pack("<I", len(body) + 4) + b"AVI " + body

    out = OUT / "ThermoGuard_多端智能温控监控系统_讲解视频.avi"
    out.write_bytes(avi)
    return out, audio_duration


def main():
    SLIDES_DIR.mkdir(parents=True, exist_ok=True)
    AUDIO_DIR.mkdir(parents=True, exist_ok=True)
    slide_paths = [render_slide(slide, i) for i, slide in enumerate(SLIDES, 1)]
    wav, _ = make_audio()
    avi, duration = make_avi(slide_paths, wav)
    print(f"VIDEO={avi}")
    print(f"AUDIO={wav}")
    print(f"SLIDES={SLIDES_DIR}")
    print(f"DURATION_SECONDS={duration:.1f}")


if __name__ == "__main__":
    main()
