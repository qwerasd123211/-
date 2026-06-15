# -*- coding: utf-8 -*-
"""插入指导教师评语到文档"""
import sys, io
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8', errors='replace')

from docx import Document
from docx.shared import Pt

DOC_PATH = r'C:\Users\15642\Desktop\温控大作业\2020211613+张顺+《移动应用开发》课程考核大作业.docx'
doc = Document(DOC_PATH)

# 评语内容
evaluation = (
    "该生完成的《ThermoGuard智能温控监控系统》选题贴合实际应用需求，"
    "具有一定的工程实践价值。系统采用Android原生（Java）+ Node.js后端的技术架构，"
    "实现了温度实时监测、智能告警、语音导航、AI智能助手、云数据库同步等核心功能，"
    "功能完整度较高。"
    "\n\n"
    "项目亮点突出：一是基于AudioTrack实现程序化告警音频生成，无需依赖外部音频文件，"
    "展现出扎实的底层编程能力；二是集成DeepSeek大模型API并注入传感器上下文，"
    "实现了具备温度感知能力的智能对话助手；三是在小组协作中采用SSH内网穿透技术"
    "打通本地服务与公网通信，结合共享组机制实现了跨平台实时数据同步。"
    "\n\n"
    "文档撰写规范，结构清晰，代码注释完整，测试用例覆盖了核心功能模块且通过率100%。"
    "建议在告警策略的智能化分级、传感器数据的历史趋势分析等方面进一步深入优化。"
    "\n\n"
    "综合评定，该生项目完成度良好，技术方案合理，工作量饱满，"
    "达到了课程考核的各项要求。"
)

# 找到P22（评语标题下方的空白段落），填入内容
p22 = doc.paragraphs[22]
p22.text = ''
run = p22.add_run(evaluation)
run.font.name = '宋体'
run.font.size = Pt(12)

doc.save(DOC_PATH)
print("评语已写入P22位置！")
print("指导教师：刘东良")
print("填表日期：2026年6月21日")