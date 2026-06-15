# -*- coding: utf-8 -*-
"""更新文档：完善数据同步部分，插入小组协作图片"""
from docx import Document
from docx.shared import Inches, Pt
from docx.enum.text import WD_ALIGN_PARAGRAPH

DOC_PATH = r'C:\Users\15642\Desktop\温控大作业\2020211613+张顺+《移动应用开发》课程考核大作业.docx'
IMG1 = r'C:\Users\15642\Desktop\移到应用开发\启动服务器图片.png'
IMG2 = r'C:\Users\15642\Desktop\移到应用开发\内网穿透图片.png'

doc = Document(DOC_PATH)

# ============================================================
# 1. 修改 P184 - 数据同步机制的描述
# ============================================================
p184 = doc.paragraphs[184]
for r in p184.runs:
    r.clear()

new_text = (
    '数据同步机制：本项目采用SSH内网穿透技术实现本地服务器到公网的映射，'
    '结合共享组机制完成小组间的实时数据同步。具体实现流程如下：'
    '（1）张顺在本地电脑终端启动Node.js后端服务器（server-mysql.js），'
    '服务器运行在本地端口（如3000）；'
    '（2）打开另一个终端窗口，执行SSH内网穿透指令，将本地服务器部署到公网，'
    '终端生成一个公网可访问的URL地址；'
    '（3）张顺将该URL发送给倪洋，双方均通过该URL登录访问服务器端；'
    '（4）Android端温度监测服务持续采集传感器数据，通过Retrofit调用RESTful API'
    '定时上传至服务器（每5分钟批量同步，告警触发时即时上传）；'
    '（5）张顺在App的用户中心页面点击\u201c共享组\u201d功能，生成一个共享码；'
    '（6）将该共享码发送给倪洋，倪洋在用户中心输入共享码加入共享组；'
    '（7）加入成功后，倪洋即可通过Uniapp端实时调用服务器端的温度监测数据，'
    '实现跨平台、跨网络的数据同步。'
    '该机制有效解决了内网环境下的数据互通问题，'
    '仅需SSH隧道和共享码即可完成多端数据共享。'
)
run = p184.add_run(new_text)
run.font.name = '宋体'
run.font.size = Pt(12)

# ============================================================
# 2. 在 P184 之后插入图片（图片 + 图注）
# ============================================================
p184_element = p184._element

def insert_paragraph_after(after_elem, text, font_name='宋体', font_size=Pt(10.5),
                           alignment=WD_ALIGN_PARAGRAPH.CENTER):
    """在指定元素后插入一个文本段落"""
    new_p = doc.add_paragraph(text)
    new_p.alignment = alignment
    for r in new_p.runs:
        r.font.name = font_name
        r.font.size = font_size
    after_elem.addnext(new_p._element)
    return new_p._element


def insert_image_after(after_elem, img_path, width=Inches(5.0)):
    """在指定元素后插入一个图片段落"""
    img_p = doc.add_paragraph()
    img_p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = img_p.add_run()
    run.add_picture(img_path, width=width)
    after_elem.addnext(img_p._element)
    return img_p._element


# 插入图2.1 启动本地服务器
elem = p184_element
elem = insert_paragraph_after(elem, "图2.1 启动本地服务器")
elem = insert_image_after(elem, IMG1, width=Inches(5.0))

# 插入图2.2 SSH内网穿透部署
elem = insert_paragraph_after(elem, "图2.2 SSH内网穿透部署")
elem = insert_image_after(elem, IMG2, width=Inches(5.0))

# ============================================================
# 3. 保存
# ============================================================
doc.save(DOC_PATH)
import sys
import io
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8', errors='replace')
print("更新完成！")
print("  - P184 数据同步描述已扩充为7步详细流程")
print("  - 已插入图2.1（启动本地服务器）+ 图2.2（SSH内网穿透部署）")