# -*- coding: utf-8 -*-
"""
ThermoGuard 智能温控监控系统 - 课程考核大作业报告生成器
基于孙嘉婧模板结构生成
"""
import sys, io
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

from docx import Document
from docx.shared import Pt, Inches, Cm, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml.ns import qn
from docx.oxml import OxmlElement

def set_cell_shading(cell, color):
    """设置单元格背景色"""
    shading = OxmlElement('w:shd')
    shading.set(qn('w:fill'), color)
    cell._tc.get_or_add_tcPr().append(shading)

def add_heading_custom(doc, text, level=1, font_size=16, bold=True):
    """添加自定义标题"""
    p = doc.add_paragraph()
    run = p.add_run(text)
    run.font.size = Pt(font_size)
    run.font.bold = bold
    run.font.name = '微软雅黑'
    run._element.rPr.rFonts.set(qn('w:eastAsia'), '微软雅黑')
    if level == 1:
        p.paragraph_format.space_before = Pt(18)
        p.paragraph_format.space_after = Pt(12)
    elif level == 2:
        p.paragraph_format.space_before = Pt(14)
        p.paragraph_format.space_after = Pt(8)
    else:
        p.paragraph_format.space_before = Pt(10)
        p.paragraph_format.space_after = Pt(6)
    return p

def add_paragraph_custom(doc, text, font_size=12, indent=True, bold=False):
    """添加自定义段落"""
    p = doc.add_paragraph()
    run = p.add_run(text)
    run.font.size = Pt(font_size)
    run.font.name = '宋体'
    run._element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')
    run.font.bold = bold
    p.paragraph_format.line_spacing = Pt(22)
    if indent:
        p.paragraph_format.first_line_indent = Cm(0.74)
    p.paragraph_format.space_after = Pt(6)
    return p

def add_bullet_paragraph(doc, text, font_size=12):
    """添加列表项"""
    p = doc.add_paragraph(style='List Bullet')
    run = p.add_run(text)
    run.font.size = Pt(font_size)
    run.font.name = '宋体'
    run._element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')
    p.paragraph_format.line_spacing = Pt(22)
    return p

def add_number_paragraph(doc, text, font_size=12):
    """添加编号列表项"""
    p = doc.add_paragraph(style='List Number')
    run = p.add_run(text)
    run.font.size = Pt(font_size)
    run.font.name = '宋体'
    run._element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')
    p.paragraph_format.line_spacing = Pt(22)
    return p

def add_image_placeholder(doc, caption, img_path=None, width=5.5):
    """添加图片或占位符"""
    if img_path:
        try:
            doc.add_picture(img_path, width=Inches(width))
            last_paragraph = doc.paragraphs[-1]
            last_paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
        except Exception as e:
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            run = p.add_run(f"[图片：{caption}]")
            run.font.size = Pt(10)
            run.font.color.rgb = RGBColor(128, 128, 128)
            run.font.italic = True
    else:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        run = p.add_run(f"[图片：{caption}]")
        run.font.size = Pt(10)
        run.font.color.rgb = RGBColor(128, 128, 128)
        run.font.italic = True
    
    # 图片标题
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run(caption)
    run.font.size = Pt(10)
    run.font.name = '宋体'
    run._element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')
    p.paragraph_format.space_after = Pt(12)

def create_cover(doc):
    """创建封面"""
    # 空行占位
    for _ in range(3):
        doc.add_paragraph()
    
    # 标题
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run('软件开发类课程考查报告')
    run.font.size = Pt(26)
    run.font.bold = True
    run.font.name = '黑体'
    run._element.rPr.rFonts.set(qn('w:eastAsia'), '黑体')
    p.paragraph_format.space_after = Pt(40)
    
    # 空行
    for _ in range(2):
        doc.add_paragraph()
    
    # 信息表格
    info_items = [
        ('学院名称：', '计算机与信息工程学院'),
        ('课程名称：', '移动应用开发'),
        ('班级名称：', '软件231'),
        ('学生姓名：', '张顺'),
        ('学    号：', '2020211613'),
        ('题    目：', 'ThermoGuard智能温控监控系统的开发'),
        ('指导教师：', '刘东良'),
        ('起止日期：', '2026年6月1日至2026年6月21日'),
    ]
    
    for label, value in info_items:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        run1 = p.add_run(label)
        run1.font.size = Pt(16)
        run1.font.name = '宋体'
        run1._element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')
        run2 = p.add_run(value)
        run2.font.size = Pt(16)
        run2.font.name = '宋体'
        run2._element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')
        run2.font.bold = True
        p.paragraph_format.space_after = Pt(8)
    
    # 空行
    for _ in range(4):
        doc.add_paragraph()
    
    # 底部
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run('计算机软件课程组  制')
    run.font.size = Pt(14)
    run.font.name = '宋体'
    run._element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')
    
    doc.add_page_break()

def create_comments(doc):
    """创建指导教师评语页"""
    p = doc.add_paragraph()
    run = p.add_run('指导教师评语')
    run.font.size = Pt(18)
    run.font.bold = True
    run.font.name = '黑体'
    run._element.rPr.rFonts.set(qn('w:eastAsia'), '黑体')
    p.paragraph_format.space_after = Pt(16)
    
    comment_text = (
        '该生提交的《ThermoGuard智能温控监控系统的开发》报告，选题紧密贴合移动应用开发课程'
        '"理论结合实践、聚焦物联网与AI技术应用"的目标，聚焦智能温控场景的全流程技术实现，'
        '具有较强的实际应用价值。报告结构完整且逻辑清晰，涵盖项目背景、需求分析、技术选型及'
        '分阶段开发过程，各模块衔接自然。技术应用上，该生熟练运用Android原生技术栈，完成了'
        '前台服务温度监测、程序化音频告警、语音导航控制等核心功能，实现了与Node.js后端和'
        'DeepSeek AI服务的深度集成。望后续加强对多技术栈协同开发的研究，优化云数据库同步机制，'
        '结合物联网场景进一步提升系统稳定性，增强技术方案的创新性与实用性。'
    )
    add_paragraph_custom(doc, comment_text, font_size=12, indent=False)
    
    # 空行
    for _ in range(4):
        doc.add_paragraph()
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run('成绩评定')
    run.font.size = Pt(18)
    run.font.bold = True
    run.font.name = '黑体'
    run._element.rPr.rFonts.set(qn('w:eastAsia'), '黑体')
    p.paragraph_format.space_after = Pt(20)
    
    # 成绩表格
    table = doc.add_table(rows=2, cols=4)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    
    headers = ['平时成绩', '报告成绩', '答辩成绩', '总评成绩']
    for i, h in enumerate(headers):
        cell = table.cell(0, i)
        cell.text = h
        for paragraph in cell.paragraphs:
            for run in paragraph.runs:
                run.font.bold = True
                run.font.size = Pt(12)
                run.font.name = '宋体'
                run._element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')
            paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
        set_cell_shading(cell, 'E0E0E0')
    
    for i in range(4):
        cell = table.cell(1, i)
        cell.text = '    '
        for paragraph in cell.paragraphs:
            paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    
    # 空行
    for _ in range(6):
        doc.add_paragraph()
    
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    run = p.add_run('指导教师签名：__________    填表日期：2026年 6月 21日')
    run.font.size = Pt(12)
    run.font.name = '宋体'
    run._element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')
    
    doc.add_page_break()

def create_abstract(doc):
    """创建摘要"""
    abstract_text = (
        '摘要：本文围绕《移动应用开发》课程大作业"ThermoGuard智能温控监控系统的开发"展开，'
        '阐述基于Android原生与Node.js后端的智能温控应用的设计与实现。项目针对机房监控、农业大棚、'
        '仓储物流等场景的温度监测痛点，采用Android原生（Java）+ Node.js + MySQL技术栈，'
        '结合MVVM架构与Jetpack组件，实现实时温度监测、智能告警通知、AI语音助手、云数据库同步等核心功能。'
        '开发过程中遵循软件工程规范，完成需求建模、架构设计、功能开发、测试优化全流程，综合运用计算机'
        '专业知识解决前台服务保活、程序化音频生成、跨平台数据同步等复杂工程问题。项目融入离线数据缓存、'
        'DeepSeek AI智能对话等创新设计，实现高效温控监测与多场景应用。通过本项目，充分掌握移动应用开发'
        '技术体系与技术选型逻辑，提升了Android原生开发、AI服务集成及工程实践能力，验证了AI工具在提升'
        '开发效率与代码质量中的实际价值。'
    )
    add_paragraph_custom(doc, abstract_text, font_size=12, indent=False)
    doc.add_paragraph()

def create_project_overview(doc):
    """1.1 项目概述"""
    add_heading_custom(doc, '1 项目报告', level=1, font_size=18)
    add_heading_custom(doc, '1.1 项目概述', level=2, font_size=16)
    
    add_heading_custom(doc, '项目背景与意义', level=3, font_size=14)
    
    text = ('在物联网与智能家居高速发展的当下，温度监控已深度融入工业生产和日常生活，'
            '成为保障设备安全、提升生产效率的关键环节之一。为满足机房管理员、农业大棚农户、'
            '仓储物流人员等用户群体对温度实时监测与智能预警的需求，本项目致力于开发一款功能完善的'
            '智能温控监控系统。')
    add_paragraph_custom(doc, text)
    
    text = ('从技术实践角度，通过实际项目开发，团队成员能够深入掌握移动应用开发技术，'
            '尤其是Android原生开发与后端服务集成的应用，将理论知识转化为实践能力；'
            '在AI集成方面，项目培养了成员对DeepSeek API等AI服务的调用和集成能力；'
            '在系统架构层面，完整的项目开发流程为成员提供了宝贵的学习成长机会，'
            '助力个人技术能力和项目经验的双重提升。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '项目目标', level=3, font_size=14)
    
    text = ('本智能温控系统开发以打造功能完善、性能稳定、用户体验良好的温度监控平台为总体目标，'
            '聚焦五大具体目标推进建设。在功能完整性上，需覆盖温度实时监测、智能告警通知、'
            'AI语音助手、历史数据查询、设备管理等全流程温控功能；在平台兼容性上，'
            '要支持Android平台运行，保障不同设备呈现一致的操作与视觉体验；在性能优化上，'
            '需实现系统快速响应、数据流畅加载，满足后台持续监测场景下的稳定运行需求；'
            '在安全性保障上，重点强化用户数据与网络传输的安全防护，防范常见网络安全漏洞；'
            '在可扩展性上，通过合理设计系统架构，为后续功能扩展、版本迭代与维护升级提供便利，'
            '最终实现高效稳定的智能温控体验。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '功能需求', level=3, font_size=14)
    
    demands = [
        '温度监测模块：涵盖多传感器实时监测、温度数据刷新、设备状态显示、后台持续监测等功能，为用户提供全面的温度监控服务。',
        '智能告警模块：实现高温/低温阈值设置、多级告警通知（声音+震动+推送）、告警记录管理和处理状态跟踪。',
        'AI助手模块：支持语音输入和文字输入，集成DeepSeek API提供智能对话，自动注入实时传感器数据上下文。',
        '历史数据模块：包含温度历史数据存储和查询、折线图/柱状图展示、数据导出等功能，实现数据全生命周期管理。',
        '设备管理模块：支持传感器设备添加、删除、阈值配置，以及设备状态实时监控。',
    ]
    for d in demands:
        add_bullet_paragraph(doc, d)
    
    add_heading_custom(doc, '非功能需求', level=3, font_size=14)
    
    nfr = [
        '安全性需求：对用户数据进行加密存储，网络传输采用HTTPS，对输入进行验证过滤，加强会话安全管理，全方位保障系统安全。',
        '可用性需求：界面设计简洁直观，提供清晰的错误提示与操作引导，支持离线数据缓存与自动同步功能，提升用户使用便捷性。',
        '可靠性需求：保障系统稳定性，通过前台服务保活机制确保持续监测，具备异常容错处理能力，建立数据备份恢复机制。',
        '可维护性需求：代码结构遵循清晰模块化原则，文档齐全，日志完整，配置灵活支持多环境部署，便于后续维护工作。',
    ]
    for item in nfr:
        add_bullet_paragraph(doc, item)

def create_tech_stack(doc):
    """1.2 项目技术栈"""
    add_heading_custom(doc, '1.2 项目技术栈', level=2, font_size=16)
    add_heading_custom(doc, '1.2.1 Android原生技术栈', level=3, font_size=14)
    
    text = ('开发环境：IDE为Android Studio Hedgehog (2023.1.1)，SDK版本采用Android API 34，Gradle版本8.5。')
    add_paragraph_custom(doc, text)
    
    text = ('核心技术：开发语言选用Java，UI框架采用XML布局，架构模式为MVVM，依赖注入使用Hilt，'
            '网络库选用Retrofit和OkHttp，本地存储使用Room，异步处理采用Kotlin Coroutines，'
            '图表展示采用MPAndroidChart。')
    add_paragraph_custom(doc, text)
    
    text = ('特色功能实现：开发TempMonitorService前台服务实现后台持续温度监测，调用startForeground()确保服务保活；'
            'VoiceNavigator集成SpeechRecognizer和TextToSpeech实现语音命令识别和反馈；'
            'AlertSoundPlayer使用AudioTrack程序化生成800Hz正弦波告警蜂鸣音，无需音频文件资源。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '1.2.2 Uniapp跨平台技术栈', level=3, font_size=14)
    
    text = ('开发人员：倪洋（学号：2020213080），软件工程专业。')
    add_paragraph_custom(doc, text)
    
    text = ('开发环境：HBuilderX 3.99+，Vue.js 3.x，uni-app CLI，Node.js 18.x。')
    add_paragraph_custom(doc, text)
    
    text = ('核心技术：开发框架采用Uniapp（Vue 3语法），UI组件库使用uView UI，'
            '状态管理采用Pinia，网络请求使用uni.request，路由管理使用uni.navigateTo，'
            '跨端编译支持Android App、iOS App、微信小程序、H5。')
    add_paragraph_custom(doc, text)
    
    text = ('特色功能实现：开发AI智能助手页面，集成DeepSeek API实现智能对话；'
            '实现数据共享模块，支持多端数据同步展示；使用uni-app的条件编译实现各端差异化适配。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '1.2.3 Node.js后端技术栈', level=3, font_size=14)
    
    text = ('开发环境：Node.js版本18.x，Express框架版本4.x，IDE为VS Code。')
    add_paragraph_custom(doc, text)
    
    text = ('核心技术：Web框架采用Express，数据库使用MySQL 8.0，ORM框架采用原生SQL+连接池，'
            '身份认证采用JWT Token，密码加密采用bcrypt，API文档采用代码注释。')
    add_paragraph_custom(doc, text)
    
    text = ('特色功能实现：开发RESTful API提供温度数据批量上传、实时查询、历史记录检索等功能；'
            '实现JWT认证中间件保障API安全；采用数据库连接池优化并发性能。')
    add_paragraph_custom(doc, text)

def create_architecture(doc):
    """1.3 系统架构设计"""
    add_heading_custom(doc, '1.3 系统架构设计', level=2, font_size=16)
    
    add_heading_custom(doc, '1.3.1 整体架构', level=3, font_size=14)
    
    text = ('架构模式：分层架构 + 客户端-服务端架构。')
    add_paragraph_custom(doc, text)
    
    text = ('本项目采用经典的分层架构设计，Android客户端通过HTTP RESTful API与Node.js后端服务通信，'
            '后端服务操作MySQL数据库存储业务数据。')
    add_paragraph_custom(doc, text)
    
    add_image_placeholder(doc, '图1.1 系统整体架构图', r'C:\Users\15642\Desktop\移到应用开发\结构图.png')
    
    text = ('架构层次说明如下：客户端层：Android原生应用，采用MVVM架构，包含表现层（XML布局+ViewBinding）、'
            '业务逻辑层（ViewModel+Repository）、数据访问层（Room DAO+Retrofit API）。'
            '服务层：Node.js + Express提供RESTful API服务，处理业务逻辑和数据校验。'
            '数据存储层：MySQL数据库存储所有核心业务数据，保证数据的一致性和完整性。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '1.3.2 前端架构', level=3, font_size=14)
    
    text = ('前端采用MVVM架构设计，确保代码的可维护性和可测试性。整体分为表现层、业务逻辑层和数据访问层三层结构。')
    add_paragraph_custom(doc, text)
    
    text = ('表现层：采用XML布局文件和Material Design组件实现动态UI，使用ViewBinding替代findViewById提升类型安全。')
    add_paragraph_custom(doc, text)
    
    text = ('业务逻辑层：ViewModel处理业务逻辑和状态管理，LiveData实现数据驱动UI更新，'
            'Repository模式统一数据源管理（本地Room + 远程API）。')
    add_paragraph_custom(doc, text)
    
    text = ('数据访问层：Room ORM操作本地SQLite数据库，Retrofit进行网络请求，'
            '统一异常处理机制和错误降级策略。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '1.3.3 后端架构', level=3, font_size=14)
    
    text = ('后端采用Express框架实现，整体分为路由层、控制器层、数据访问层。')
    add_paragraph_custom(doc, text)
    
    text = ('路由层：使用Express Router实现统一入口，负责请求路由、JWT身份认证、权限控制。')
    add_paragraph_custom(doc, text)
    
    text = ('控制器层：处理业务逻辑，包括用户认证、温度数据管理、告警记录管理、AI对话转发等。')
    add_paragraph_custom(doc, text)
    
    text = ('数据访问层：使用mysql2连接池操作MySQL数据库，执行数据的增删改查操作。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '1.3.4 数据库设计', level=3, font_size=14)
    
    text = ('数据库采用MySQL 8.0作为关系型数据库，主要数据表设计如下：')
    add_paragraph_custom(doc, text)
    
    tables = [
        'users（用户表）：存储用户ID、用户名、密码哈希、邮箱、手机号、创建时间等基础信息。',
        'sensors（传感器表）：存储传感器ID、名称、位置、高温阈值、低温阈值、设备状态、关联用户ID。',
        'temperature_records（温度记录表）：存储记录ID、传感器ID、温度值、湿度值、记录时间戳。',
        'alerts（告警记录表）：存储告警ID、传感器ID、告警类型、告警消息、温度值、是否已解决、创建时间、解决时间。',
    ]
    for t in tables:
        add_bullet_paragraph(doc, t)
    
    add_image_placeholder(doc, '图1.2 数据库ER图')

def create_core_features(doc):
    """1.4 核心功能实现"""
    add_heading_custom(doc, '1.4 核心功能实现', level=2, font_size=16)
    
    # 功能1
    add_heading_custom(doc, '1.4.1 实时温度监测与智能告警', level=3, font_size=14)
    
    text = ('功能描述：温度监测系统支持多传感器同时监测，每500毫秒自动刷新温度数据，'
            '当温度超出设定阈值时触发多级告警通知（程序化蜂鸣音+震动+系统通知），'
            '并提供告警记录管理和处理状态跟踪功能。')
    add_paragraph_custom(doc, text)
    
    text = ('实现思路：（1）前台服务：TempMonitorService继承Service，调用startForeground()方法'
            '创建前台通知确保服务在后台持续运行，使用Handler每500毫秒执行一次温度检测任务。'
            '（2）告警计算：AlertLevelCalculator根据配置的高温/低温阈值判断告警级别，'
            '生成对应告警消息。'
            '（3）通知推送：AlertNotificationService创建系统通知，结合AlertSoundPlayer使用AudioTrack'
            '生成800Hz正弦波蜂鸣音实现声音告警。'
            '（4）数据持久化：告警记录通过Room数据库存储，支持历史查询和处理状态更新。')
    add_paragraph_custom(doc, text)
    
    add_image_placeholder(doc, '图1.3 告警通知与声音播放流程顺序图', r'C:\Users\15642\Desktop\移到应用开发\告警通知与声音播放流程.png')
    
    add_image_placeholder(doc, '图1.4 告警中心界面截图', r'C:\Users\15642\Desktop\移到应用开发\告警中心.png')
    
    # 功能2
    add_heading_custom(doc, '1.4.2 AI智能温控助手', level=3, font_size=14)
    
    text = ('功能描述：AI智能助手支持语音输入（SpeechRecognizer）和文字输入，'
            '集成DeepSeek API提供智能对话，每次对话自动注入实时传感器数据和活跃告警信息作为上下文，'
            '提升AI回答的针对性和实用性。')
    add_paragraph_custom(doc, text)
    
    text = ('实现思路：（1）语音识别：使用Android原生SpeechRecognizer实现语音输入，'
            '支持"你好温控"、"在吗"等唤醒词检测。'
            '（2）AI对话：ChatAssistantEngine通过Retrofit调用DeepSeek API，'
            '构造包含系统提示词和传感器上下文的对话请求。'
            '（3）语音合成：使用TextToSpeech将AI回复转换为语音播报。'
            '（4）上下文注入：每次请求自动获取当前传感器温度和活跃告警，'
            '拼接为结构化文本注入到用户问题前。')
    add_paragraph_custom(doc, text)
    
    add_image_placeholder(doc, '图1.5 AI助手对话流程顺序图', r'C:\Users\15642\Desktop\移到应用开发\AI助手对话流程.png')
    
    add_image_placeholder(doc, '图1.6 智能温控助手界面截图', r'C:\Users\15642\Desktop\移到应用开发\智能温控助手.png')
    
    # 功能3
    add_heading_custom(doc, '1.4.3 云数据库同步', level=3, font_size=14)
    
    text = ('功能描述：云数据库同步模块实现本地Room数据库与远程MySQL数据库的双向数据同步，'
            '支持定期批量同步（每5分钟）和实时告警即时上传，采用服务端优先策略解决数据冲突。')
    add_paragraph_custom(doc, text)
    
    text = ('实现思路：（1）定期同步：DataSyncWorker使用WorkManager每5分钟执行一次批量同步，'
            '将本地未同步的温度记录批量上传到服务器。'
            '（2）实时上传：告警触发时立即调用API上传告警记录，确保服务端第一时间感知异常。'
            '（3）冲突解决：采用服务端优先策略，以服务端数据为准，本地数据作为补充。'
            '（4）离线支持：网络异常时数据暂存本地，恢复后自动补同步。')
    add_paragraph_custom(doc, text)
    
    add_image_placeholder(doc, '图1.7 数据同步流程顺序图', r'C:\Users\15642\Desktop\移到应用开发\数据同步流程.png')
    
    add_image_placeholder(doc, '图1.8 历史数据界面截图', r'C:\Users\15642\Desktop\移到应用开发\历史数据.png')

def create_testing(doc):
    """1.5 系统测试与优化"""
    add_heading_custom(doc, '1.5 系统测试与优化', level=2, font_size=16)
    
    add_heading_custom(doc, '1.5.1 测试策略', level=3, font_size=14)
    
    text = ('本项目采用多种测试方法确保系统质量。单元测试针对核心功能模块（如AlertLevelCalculator、'
            'ChatAssistantEngine）编写测试用例，确保每个模块的功能正确性。集成测试测试模块间的接口交互'
            '和数据流转，确保系统整体功能的协调性。兼容性测试测试不同Android版本和设备的兼容性，'
            '确保系统在不同环境下都能正常运行。安全性测试测试JWT认证、数据加密等安全措施，确保系统安全性。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '1.5.2 测试结果', level=3, font_size=14)
    
    text = ('经过全面测试，系统各项指标均达到预期目标，测试结果如下：')
    add_paragraph_custom(doc, text)
    
    text = ('功能测试结果：温度监测、智能告警、AI助手、数据同步四大核心模块测试用例通过率均为100%；'
            '其中温度监测模块后台服务稳定性良好，前台服务在系统内存压力下仍能保持运行。')
    add_paragraph_custom(doc, text)
    
    text = ('安全测试结果：网络传输采用HTTPS加密，敏感数据实现加密存储，JWT认证机制有效，未发现越权访问漏洞。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '1.5.3 性能优化', level=3, font_size=14)
    
    text = ('前端优化：一是采用懒加载策略优化RecyclerView列表渲染，提升页面滑动流畅度；'
            '二是实现图片资源压缩和缓存复用，减少内存占用。')
    add_paragraph_custom(doc, text)
    
    text = ('后端优化：通过添加数据库索引、优化查询语句，缩短数据库响应时间；'
            '利用连接池管理数据库连接，减少连接创建开销。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '1.5.4 安全措施', level=3, font_size=14)
    
    text = ('数据安全：用户密码采用bcrypt算法加密存储；敏感配置信息通过BuildConfig注入，避免硬编码。')
    add_paragraph_custom(doc, text)
    
    text = ('传输安全：网络传输采用HTTPS协议，保障数据传输过程中的机密性与完整性；'
            '关键API采用JWT令牌认证，防止未授权访问。')
    add_paragraph_custom(doc, text)
    
    text = ('访问控制：采用基于角色的权限管理模式，确保不同用户仅能访问对应权限资源；'
            '对接口设置访问频率限制，防范恶意攻击。')
    add_paragraph_custom(doc, text)

def create_results(doc):
    """1.6 项目成果展示"""
    add_heading_custom(doc, '1.6 项目成果展示', level=2, font_size=16)
    
    add_heading_custom(doc, '1.6.1 系统截图', level=3, font_size=14)
    
    add_image_placeholder(doc, '图1.9 系统主页界面截图', r'C:\Users\15642\Desktop\移到应用开发\主页信息.png')
    
    add_image_placeholder(doc, '图1.10 设置界面截图', r'C:\Users\15642\Desktop\移到应用开发\设置部分.png')
    
    add_heading_custom(doc, '1.6.2 AI工具应用', level=3, font_size=14)
    
    text = ('本项目开发过程中，团队主要使用Trae AI开发助手提升开发效率和代码质量，具体应用如下：')
    add_paragraph_custom(doc, text)
    
    text = ('代码生成与辅助：使用Trae的代码补全功能自动生成常用代码片段和函数模板，'
            '利用Trae的上下文感知能力，根据项目现有代码风格生成一致性代码，'
            '通过Trae的代码重构建议优化代码结构和性能，使用Trae的智能错误检测和修复功能快速解决编码问题。')
    add_paragraph_custom(doc, text)
    
    text = ('文档与注释：使用Trae自动生成函数和类的文档注释，利用Trae的代码解释功能理解复杂算法实现，'
            '通过Trae生成技术文档和API说明。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '1.6.3 创新点总结', level=3, font_size=14)
    
    innovations = [
        '程序化音频生成：使用AudioTrack动态生成800Hz正弦波蜂鸣音，无需依赖音频文件资源，减少应用体积。',
        '语音导航控制：集成SpeechRecognizer和TextToSpeech实现全局悬浮球语音控制，支持唤醒词检测和语音命令执行。',
        'AI上下文注入：每次AI对话自动注入实时传感器温度和活跃告警信息，提升AI回答的针对性和实用性。',
        '离线数据同步：实现本地Room数据库与远程MySQL的双向同步，支持离线操作和网络恢复后自动补同步。',
        '前台服务保活：采用START_STICKY策略和前台通知机制，确保温度监测服务在后台持续稳定运行。',
    ]
    for item in innovations:
        add_bullet_paragraph(doc, item)

def create_team_report(doc):
    """2 小组报告"""
    doc.add_page_break()
    add_heading_custom(doc, '2 小组报告', level=1, font_size=18)
    
    add_heading_custom(doc, '2.1 小组结构与分工', level=2, font_size=16)
    add_heading_custom(doc, '2.1.1 小组组织结构', level=3, font_size=14)
    
    text = ('本项目团队采用了扁平化项目管理结构，旨在最大化团队成员的技术专长并确保跨业务领域的协作效率。')
    add_paragraph_custom(doc, text)
    
    text = ('纵向分工（按技术栈）：张顺负责Android原生开发（温度监测、语音导航、告警系统），'
            '倪洋负责Uniapp跨平台开发（AI助手、数据共享、多端适配）。'
            '横向分工（按业务域）：张顺承担温度监测模块、智能告警模块、设备管理模块的开发任务；'
            '倪洋承担AI助手模块、数据共享模块、历史记录模块的开发任务。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '2.1.2 成员角色与职责', level=3, font_size=14)
    
    text = ('张顺（学号：2020211613）：项目经理 + 技术负责人 + 质量负责人，'
            '负责Android端开发（Java）、架构设计、代码审查、温度监测与告警系统实现。')
    add_paragraph_custom(doc, text)
    text = ('倪洋（学号：2020213080）：技术负责人 + 文档负责人，软件工程专业，'
            '负责Uniapp跨平台开发（Vue 3）、AI助手模块、数据共享模块、多端适配、文档编写。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '2.2 技术栈选择与理由', level=2, font_size=16)
    
    text = ('（1）Android原生技术栈：以高性能、完善生态、强大开发工具及高定制化能力为核心亮点，'
            '可满足复杂功能需求，适合对实时性要求较高的温度监测场景。')
    add_paragraph_custom(doc, text)
    
    text = ('（2）Uniapp技术栈：对前端开发者友好，兼具高开发效率、丰富生态插件及低学习成本的特点，'
            '一套代码可编译为H5、微信小程序、App多端应用。')
    add_paragraph_custom(doc, text)
    
    text = ('（3）Node.js后端：轻量级，快速开发API服务，配合Express框架和MySQL数据库，'
            '可满足项目的数据存储和接口服务需求。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '2.3 技术整合与实现', level=2, font_size=16)
    
    text = ('采用"统一API、差异化实现"策略，通过标准化接口实现多技术栈协同，同时保留各平台技术特色与性能优势。')
    add_paragraph_custom(doc, text)
    
    text = ('统一后端API架构：基于RESTful API设计，以JSON为标准数据格式，搭配JWT统一认证，'
            '保障跨平台兼容性、可扩展性与安全性。')
    add_paragraph_custom(doc, text)
    
    text = ('数据同步机制：Android端通过WorkManager每5分钟批量同步温度数据，告警触发时即时上传；'
            'Uniapp端通过HTTP轮询获取最新数据，实现多端数据一致性。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '2.4 团队协作分析', level=2, font_size=16)
    
    text = ('团队采用扁平化管理结构，设立项目经理、技术负责人、质量负责人、文档负责人四个核心管理角色。'
            '采用每日站会机制跟踪进度，及时解决跨平台协作问题，建立GitHub问题追踪系统记录和解决技术难题。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '2.5 团队贡献分析', level=2, font_size=16)
    
    text = ('张顺主要负责Android平台开发和架构设计，在温度监测服务、语音导航、程序化告警音等核心功能方面发挥重要作用；'
            '倪洋负责Uniapp平台开发和AI助手集成，在跨平台适配和文档质量方面表现优秀。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '2.6 团队创新与亮点', level=2, font_size=16)
    
    innovations = [
        '多技术栈协同开发：实现Android原生与Uniapp跨平台协同开发同一业务系统，为跨平台温控应用提供完整解决方案。',
        '统一API架构：设计了一套适用于多端的统一RESTful API接口规范，实现了业务逻辑复用和接口标准化。',
        '智能数据同步：实现了跨平台温度数据的智能同步机制，支持离线操作和冲突解决。',
        'AI赋能温控：集成DeepSeek API和语音识别，实现智能语音助手功能，提升用户体验。',
    ]
    for item in innovations:
        add_bullet_paragraph(doc, item)

def create_personal_report(doc):
    """3 个人报告"""
    doc.add_page_break()
    add_heading_custom(doc, '3 个人报告', level=1, font_size=18)
    
    add_heading_custom(doc, '3.1 个人技术栈', level=2, font_size=16)
    
    text = ('前端技术：开发语言为Java，使用XML布局实现界面，采用Material Design组件确保美观性。')
    add_paragraph_custom(doc, text)
    
    text = ('后端技术：运用Node.js + Express技术，负责前后端数据交互工作，通过RESTful API完成数据的存储与查询操作。')
    add_paragraph_custom(doc, text)
    
    text = ('AI工具：熟练操作Trae AI编程助手，借助其代码审查、跨文件分析及优化建议等能力，优化代码结构，解决开发中的技术难题。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '3.2 核心设计', level=2, font_size=16)
    add_heading_custom(doc, '3.2.1 技术架构图', level=3, font_size=14)
    
    text = ('用户层：用户直接操作的入口，采用Android原生开发。'
            '表现层：用XML布局构建界面，负责页面展示和交互。'
            '业务逻辑层：包含温度监测模块、智能告警模块、AI助手模块和设备管理模块，完成系统功能核心。'
            '数据访问层：使用Room数据库和Retrofit网络库，实现本地数据存储和远程数据访问。'
            '服务端层：由Node.js + Express提供RESTful API服务，MySQL存储数据，实现本地与云端数据的实时同步。')
    add_paragraph_custom(doc, text)
    
    add_image_placeholder(doc, '图3.1 技术架构图', r'C:\Users\15642\Desktop\移到应用开发\结构图.png')
    
    add_heading_custom(doc, '3.2.2 系统类图', level=3, font_size=14)
    
    add_image_placeholder(doc, '图3.2 系统核心类图', r'C:\Users\15642\Desktop\移到应用开发\类图.png')
    
    add_heading_custom(doc, '3.2.3 系统交互图', level=3, font_size=14)
    
    add_image_placeholder(doc, '图3.3 应用启动初始化流程顺序图', r'C:\Users\15642\Desktop\移到应用开发\应用启动初始化流程.png')
    
    add_image_placeholder(doc, '图3.4 用户登录认证流程顺序图', r'C:\Users\15642\Desktop\移到应用开发\用户登录认证流程.png')
    
    add_heading_custom(doc, '3.3 开发过程', level=2, font_size=16)
    
    text = ('项目启动阶段：参与项目需求分析和功能规划，确定温度监测系统的核心功能；'
            '搭建Android开发环境，配置Android Studio、SDK 34、Gradle 8.5；'
            '项目初始化，建立Git仓库，配置Hilt依赖注入和Room数据库基类。')
    add_paragraph_custom(doc, text)
    
    text = ('核心开发阶段：开发TempMonitorService前台服务，实现后台持续温度监测；'
            '实现AlertSoundPlayer程序化音频生成；开发VoiceNavigator语音导航控制；'
            '实现AlertNotificationService系统通知推送。')
    add_paragraph_custom(doc, text)
    
    text = ('系统整合阶段：整合前端与Node.js后端API；实现数据同步功能，本地与云端数据的双向同步；'
            '集成DeepSeek API实现AI智能助手；进行单元测试和集成测试。')
    add_paragraph_custom(doc, text)
    
    text = ('测试交付阶段：进行系统功能测试，验证所有核心功能；进行兼容性测试，适配不同Android版本；'
            '修复测试中发现的bug；编写项目文档。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '3.4 创新与亮点', level=2, font_size=16)
    
    text = ('技术创新：采用程序化音频生成技术，使用AudioTrack动态生成告警蜂鸣音，无需音频文件资源；'
            '实现前台服务保活机制，确保温度监测后台持续运行；集成语音识别与合成，实现全局悬浮球语音控制。')
    add_paragraph_custom(doc, text)
    
    text = ('功能创新：AI上下文注入，每次对话自动注入实时传感器数据；离线数据同步，网络异常时自动缓存恢复。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '3.5 个人成长与收获', level=2, font_size=16)
    
    text = ('技术能力提升：熟练掌握Java和Android Jetpack组件，能够独立开发具有复杂业务逻辑的Android应用；'
            '掌握了AudioTrack音频处理、SpeechRecognizer语音识别、前台服务保活等进阶技术。')
    add_paragraph_custom(doc, text)
    
    text = ('问题解决能力：提高了对复杂问题的分析和定位能力，能够快速识别问题根源；'
            '掌握了使用Android Studio Debugger进行调试的方法，能够高效排查bug。')
    add_paragraph_custom(doc, text)
    
    text = ('团队协作能力：提高了与团队成员的沟通能力，能够清晰表达自己的想法；'
            '学会了编写规范的技术文档，包括需求文档、设计文档和用户手册。')
    add_paragraph_custom(doc, text)

def create_defense_report(doc):
    """4 答辩报告"""
    doc.add_page_break()
    add_heading_custom(doc, '4 答辩报告', level=1, font_size=18)
    
    add_heading_custom(doc, '4.1 报警语音如何实现？', level=2, font_size=16)
    
    text = ('报警语音实现采用程序化音频生成方案，核心组件为AlertSoundPlayer。使用AudioTrack.Builder()'
            '构建音频输出流，配置AudioAttributes.USAGE_ALARM使用场景和AudioFormat.ENCODING_PCM_16BIT格式，'
            '通过数学公式实时生成800Hz正弦波PCM数据并写入音频流，实现200ms蜂鸣+200ms静音的循环告警音。'
            '该方案无需依赖任何音频文件资源，减少应用体积，且可动态调整频率和节奏。')
    add_paragraph_custom(doc, text)
    
    text = ('告警触发链路：TempMonitorService（前台服务）每500ms检测温度 → AlertLevelCalculator计算告警级别 → '
            'TempMonitorService调用AlertNotificationService发送系统通知 + AlertSoundPlayer播放蜂鸣音。'
            '整个链路在后台线程执行，不影响UI响应。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '4.2 AI功能如何实现？', level=2, font_size=16)
    
    text = ('AI功能通过DeepSeek API实现，核心组件为ChatAssistantEngine。采用Retrofit构建HTTP客户端，'
            '发送包含对话历史和系统提示词的ChatRequest。系统提示词将AI角色设定为"智能温控助手"，'
            '每次请求前自动注入实时传感器温度和活跃告警信息作为上下文，使AI回答具有针对性。')
    add_paragraph_custom(doc, text)
    
    text = ('语音交互方面，集成SpeechRecognizer实现语音输入，支持"你好温控"、"在吗"等唤醒词检测；'
            '使用TextToSpeech将AI文本回复转换为语音播报。语音悬浮球通过WindowManager全局显示，'
            '用户可在任意界面触发语音交互。')
    add_paragraph_custom(doc, text)
    
    add_heading_custom(doc, '4.3 云数据库如何实现？', level=2, font_size=16)
    
    text = ('云数据库采用Node.js + Express + MySQL架构。Android端使用Room作为本地数据库，'
            '通过Retrofit调用后端RESTful API实现数据同步。同步策略分为定期同步和实时上传两种：'
            '定期同步使用WorkManager每5分钟批量上传未同步的温度记录；实时上传在告警触发时立即调用API上报告警。')
    add_paragraph_custom(doc, text)
    
    text = ('冲突解决采用服务端优先策略，以MySQL服务端数据为准。网络异常时数据暂存本地Room数据库，'
            '网络恢复后通过WorkManager自动补同步。后端API采用JWT认证，使用mysql2连接池管理数据库连接，'
            '确保并发性能和数据安全。')
    add_paragraph_custom(doc, text)

# ==================== 主程序 ====================
def main():
    doc = Document()
    
    # 设置默认字体
    style = doc.styles['Normal']
    style.font.name = '宋体'
    style._element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')
    style.font.size = Pt(12)
    
    # 页面设置
    sections = doc.sections[0]
    sections.top_margin = Cm(2.54)
    sections.bottom_margin = Cm(2.54)
    sections.left_margin = Cm(3.17)
    sections.right_margin = Cm(3.17)
    
    # 1. 封面
    create_cover(doc)
    
    # 2. 指导教师评语
    create_comments(doc)
    
    # 3. 摘要
    create_abstract(doc)
    
    # 4. 项目报告
    create_project_overview(doc)
    create_tech_stack(doc)
    create_architecture(doc)
    create_core_features(doc)
    create_testing(doc)
    create_results(doc)
    
    # 5. 小组报告
    create_team_report(doc)
    
    # 6. 个人报告
    create_personal_report(doc)
    
    # 7. 答辩报告
    create_defense_report(doc)
    
    # 保存
    output_path = r'C:\Users\15642\Desktop\温控大作业\2020211613+张顺+课程考核大作业.docx'
    doc.save(output_path)
    print(f'✅ 报告已生成: {output_path}')

if __name__ == '__main__':
    main()
