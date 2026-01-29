"""Azkaban .flow 文件转内部 YAML 配置格式"""

import argparse
import re
import sys
from pathlib import Path
from typing import Any

import yaml


def parse_command(command: str) -> dict[str, Any]:
    """从 spark-submit 命令中解析参数"""
    result = {
        "driver": {},
        "executor": {},
        "app": {},
    }

    # 解析 spark 参数
    if m := re.search(r"--driver-memory\s+(\S+)", command):
        result["driver"]["memory"] = m.group(1)
    if m := re.search(r"--executor-memory\s+(\S+)", command):
        result["executor"]["memory"] = m.group(1)
    if m := re.search(r"--num-executors\s+(\d+)", command):
        result["executor"]["executors"] = int(m.group(1))
    if m := re.search(r"--executor-cores\s+(\d+)", command):
        result["executor"]["cores"] = int(m.group(1))

    # 解析应用参数
    if m := re.search(r"--job-name\s+(\S+)", command):
        result["job_name"] = m.group(1)
    if m := re.search(r"--app-author\s+(\S+)", command):
        result["app"]["author"] = m.group(1)
    if m := re.search(r"--flow-name\s+(\S+)", command):
        result["flow_name"] = m.group(1)

    # 解析 start-time 和 end-time 组合成 param
    start_time = end_time = None
    if m := re.search(r"--start-time\s+(\S+)", command):
        start_time = m.group(1)
    if m := re.search(r"--end-time\s+(\S+)", command):
        end_time = m.group(1)
    if start_time and end_time:
        result["app"]["param"] = f"--start-time {start_time} --end-time {end_time}"

    # 最后一个非选项参数通常是 app name
    # 匹配命令末尾的单词（不以 - 开头）
    words = command.strip().split()
    if words and not words[-1].startswith("-"):
        result["app"]["name"] = words[-1]

    # 清理空字典
    result = {k: v for k, v in result.items() if v}

    return result


def parse_flow_file(path: Path) -> dict[str, Any]:
    """解析单个 .flow 文件"""
    content = yaml.safe_load(path.read_text(encoding="utf-8"))
    if not content:
        return {}

    flow_config = content.get("config", {})
    nodes = content.get("nodes", [])

    # 提取全局配置
    result = {
        "config": {},
        "driver": {},
        "executor": {},
        "app": {"deploy-mode": flow_config.get("deploy_mode", "client")},
        "nodes": [],
    }

    # 从 flow config 提取
    if "retries" in flow_config or "retry.backoff" in flow_config:
        result["config"]["retry"] = flow_config.get("retries", 0)
    if "failure.emails" in flow_config:
        result["config"]["email"] = flow_config["failure.emails"]

    # 解析每个 node
    for node in nodes:
        node_name = node.get("name", "")
        node_config = node.get("config", {})
        command = node_config.get("command", "")

        parsed = parse_command(command)

        node_result = {
            "name": node_name,
            "job": {"name": parsed.get("job_name", node_name)},
            "app": {"name": parsed.get("app", {}).get("name", node_name)},
        }

        # 添加 app 参数
        if param := parsed.get("app", {}).get("param"):
            node_result["app"]["param"] = param
        if author := parsed.get("app", {}).get("author"):
            node_result["app"]["author"] = author

        # 添加资源配置（如果与默认不同）
        if parsed.get("driver"):
            node_result["driver"] = parsed["driver"]
        if parsed.get("executor"):
            node_result["executor"] = parsed["executor"]

        # 处理依赖
        if "dependsOn" in node:
            node_result["depends-on"] = node["dependsOn"]

        result["nodes"].append(node_result)

    # 尝试从第一个节点获取 flow name
    if nodes and result["nodes"]:
        first_parsed = parse_command(nodes[0].get("config", {}).get("command", ""))
        if flow_name := first_parsed.get("flow_name"):
            result["name"] = flow_name

    return result


def collect_flows(directory: Path, recursive: bool = False) -> list[dict]:
    """收集目录下所有 .flow 文件"""
    pattern = "**/*.flow" if recursive else "*.flow"
    flows = []

    for flow_file in sorted(directory.glob(pattern)):
        parsed = parse_flow_file(flow_file)
        if parsed:
            # 如果没有从命令中解析出 name，使用文件名
            if "name" not in parsed:
                parsed["name"] = flow_file.stem
            flows.append(parsed)

    return flows


def export_to_yaml(
    flow_dir: Path,
    output: Path,
    project_name: str,
    project_desc: str = "",
    author: str = "",
    recursive: bool = False,
) -> None:
    """导出为内部 YAML 格式"""
    flows = collect_flows(flow_dir, recursive)

    if not flows:
        print(f"警告: {flow_dir} 下未找到 .flow 文件", file=sys.stderr)
        return

    # 构建输出结构
    data = {
        "gradle": {
            "name": project_name,
            "desc": project_desc,
        },
        "azkaban": {
            "config": {
                "retry": 2,
                "email": "shuyw@gzjunbo.net",
            },
            "driver": {"memory": "5G"},
            "executor": {
                "memory": "3G",
                "executors": 3,
                "cores": 3,
            },
        },
        "app": {
            "author": author or "未知",
            "version": "1.0.0",
            "date": "2025-01-01",
            "alert": {
                "open": True,
                "type": "feishu",
                "config": {
                    "feishu": {
                        "token": "0e4e1ce5-3352-4d41-b013-bb1d6916a557",
                        "keyword": "分析告警",
                        "at": [],
                    }
                },
            },
        },
        "flows": [],
    }

    # 转换每个 flow
    for flow in flows:
        flow_entry = {"name": flow.get("name", "unnamed")}

        if flow.get("config"):
            flow_entry["config"] = flow["config"]
        if flow.get("app"):
            flow_entry["app"] = flow["app"]

        # 转换 nodes
        flow_nodes = []
        for node in flow.get("nodes", []):
            node_entry = {
                "name": node["name"],
                "job": node.get("job", {"name": node["name"]}),
                "app": node.get("app", {"name": node["name"]}),
            }

            if "depends-on" in node:
                node_entry["depends-on"] = node["depends-on"]
            if "driver" in node:
                node_entry["driver"] = node["driver"]
            if "executor" in node:
                node_entry["executor"] = node["executor"]

            flow_nodes.append(node_entry)

        flow_entry["nodes"] = flow_nodes
        data["flows"].append(flow_entry)

    output.write_text(
        yaml.dump(data, allow_unicode=True, sort_keys=False, default_flow_style=False),
        encoding="utf-8",
    )

    print(f"导出完成: {output} ({len(flows)} 个 flow)")


def main():
    parser = argparse.ArgumentParser(description="Azkaban .flow 文件转内部 YAML 格式")
    parser.add_argument("directory", type=Path, help="包含 .flow 文件的目录")
    parser.add_argument(
        "-o", "--output", type=Path, default=Path("project.yaml"), help="输出文件路径"
    )
    parser.add_argument("-n", "--name", default="项目名称", help="项目名称")
    parser.add_argument("-d", "--desc", default="", help="项目描述")
    parser.add_argument("-a", "--author", default="", help="默认作者")
    parser.add_argument("-r", "--recursive", action="store_true", help="递归搜索子目录")

    args = parser.parse_args()

    if not args.directory.is_dir():
        print(f"错误: {args.directory} 不是有效目录", file=sys.stderr)
        sys.exit(1)

    export_to_yaml(
        args.directory, args.output, args.name, args.desc, args.author, args.recursive
    )


if __name__ == "__main__":
    main()

    
