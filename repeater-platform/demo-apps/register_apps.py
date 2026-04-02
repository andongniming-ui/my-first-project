#!/usr/bin/env python3
"""
一键注册两个演示应用到录制回放平台。
运行前请先确认：
  1. 后端已启动：http://localhost:8000
  2. 按需修改下方的 CONFIG 配置（SSH 信息、目标服务器 IP 等）

Usage:
  python3 register_apps.py
  python3 register_apps.py --api http://192.168.1.10:8000  # 自定义后端地址
"""

import json
import sys
import urllib.request
import urllib.error
import argparse

# ─────────────────────────────────────────────────────────────
# 修改这里的配置以匹配你的实际环境
# ─────────────────────────────────────────────────────────────
CONFIG = {
    # 目标服务器（运行 Java 应用的机器）
    "ssh_host": "127.0.0.1",          # ← 改为目标服务器 IP
    "ssh_port": 22,
    "ssh_user": "root",               # ← 改为 SSH 登录用户名

    # 认证方式：KEY（推荐）或 PASSWORD
    "ssh_auth_type": "KEY",
    "ssh_key_path": "/root/.ssh/id_rsa",  # ← 改为平台所在机器的私钥路径
    "ssh_password": None,             # 使用密码时填这里，KEY 方式置 None

    # JVM-Sandbox 安装路径（目标服务器上）
    "sandbox_home": "/root/.sandbox",
    "sandbox_port": 39393,

    # 录制数据存储路径（目标服务器上，通常不需要改）
    "repeater_data_dir": "/root/.sandbox-module/repeater-data/record",
}

# 两个演示应用的定义
APPS = [
    {
        "name": "demo-order-service",
        "description": "演示订单服务 - HTTP CRUD 接口，含订单查询/创建/状态更新",
        "repeater_port": 8081,       # 目标应用监听的 HTTP 端口
        "java_jar_name": "demo-order-service",  # jps 发现 PID 的关键词
        **CONFIG,
    },
    {
        "name": "demo-user-service",
        "description": "演示用户服务 - HTTP CRUD 接口，含用户查询/注册/详情",
        "repeater_port": 8082,
        "java_jar_name": "demo-user-service",
        **CONFIG,
    },
]
# ─────────────────────────────────────────────────────────────


def post_json(url: str, data: dict) -> dict:
    payload = json.dumps(data).encode("utf-8")
    req = urllib.request.Request(
        url,
        data=payload,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=10) as resp:
        return json.loads(resp.read())


def get_json(url: str) -> list:
    with urllib.request.urlopen(url, timeout=10) as resp:
        return json.loads(resp.read())


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--api", default="http://localhost:8000", help="后端地址")
    args = parser.parse_args()
    base = args.api.rstrip("/")

    print(f"正在连接后端：{base}")

    # 检查后端是否可用
    try:
        get_json(f"{base}/api/v1/applications")
    except Exception as e:
        print(f"[错误] 无法连接后端 {base}：{e}")
        print("请确认后端已启动：uvicorn main:app --reload --port 8000")
        sys.exit(1)

    # 获取已注册的应用名称，避免重复注册
    existing = get_json(f"{base}/api/v1/applications")
    existing_names = {a["name"] for a in existing}

    for app_def in APPS:
        name = app_def["name"]
        if name in existing_names:
            print(f"[跳过] {name} 已存在，不重复注册")
            continue

        try:
            result = post_json(f"{base}/api/v1/applications", app_def)
            app_id = result["id"]
            print(f"[成功] 注册应用：{name}")
            print(f"       ID: {app_id}")
            print(f"       SSH: {app_def['ssh_user']}@{app_def['ssh_host']}:{app_def['ssh_port']}")
            print(f"       HTTP 端口: {app_def['repeater_port']}")
            print()
        except urllib.error.HTTPError as e:
            body = e.read().decode()
            print(f"[失败] 注册 {name} 失败：HTTP {e.code} - {body}")
        except Exception as e:
            print(f"[失败] 注册 {name} 异常：{e}")

    print("─" * 50)
    print("注册完成！接下来：")
    print("1. 打开平台首页：http://localhost:5173")
    print("2. 进入「应用管理」确认两个应用已出现")
    print("3. 点击应用详情 → 「测试 SSH」验证连通性")
    print("4. 参考操作手册完成挂载 Agent → 录制 → 回放流程")


if __name__ == "__main__":
    main()
