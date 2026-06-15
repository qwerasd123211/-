# -*- coding: utf-8 -*-
"""Agnes.ai 图片生成脚本"""
import sys, io, os, json, requests, uuid
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

API_KEY = "sk-cJZe05BX0hSZq4WvBphT1i97voraXHJPU0JqbESLzthnupSI"
BASE_URL = "https://apihub.agnes-ai.com"
OUTPUT_DIR = r"C:\Users\15642\Desktop\温控大作业"

def generate_image(prompt, n=1, size="1024x1024"):
    headers = {
        "Authorization": f"Bearer {API_KEY}",
        "Content-Type": "application/json"
    }
    payload = {
        "model": "agnes-image-2.1-flash",
        "prompt": prompt,
        "n": 1,
        "size": size
    }
    url = f"{BASE_URL}/v1/images/generations"
    print(f"🎨 正在调用 Agnes.ai 生成图片...")
    print(f"📝 提示词: {prompt[:60]}...")
    resp = requests.post(url, headers=headers, json=payload, timeout=120)
    if resp.status_code != 200:
        print(f"❌ 请求失败 ({resp.status_code}): {resp.text}")
        return None
    data = resp.json()
    images = data.get("data", [])
    if not images:
        print("❌ 返回数据中没有图片")
        return None
    filename = f"agnes_er_{uuid.uuid4().hex[:8]}.png"
    filepath = os.path.join(OUTPUT_DIR, filename)
    for i, img_data in enumerate(images):
        img_url = img_data.get("url")
        if img_url:
            img_resp = requests.get(img_url, timeout=60)
            if img_resp.status_code == 200:
                path = filepath
                with open(path, "wb") as f:
                    f.write(img_resp.content)
                print(f"✅ 图片已保存: {path}")
                return path
    print("❌ 无法下载图片")
    return None

if __name__ == "__main__":
    import argparse
    parser = argparse.ArgumentParser(description="Agnes.ai 图片生成")
    parser.add_argument("name", help="图片名称")
    parser.add_argument("--prompt", required=True, help="图片描述提示词")
    parser.add_argument("--size", default="1024x1024", help="图片尺寸")
    args = parser.parse_args()
    path = generate_image(args.prompt, size=args.size)
    if path:
        print(f"\n🔗 文件路径: {path}")