"""Azkaban .job 文件转 YAML 导出工具"""

import argparse
import sys
from datetime import datetime
from pathlib import Path
from typing import Any

import yaml


def parse_job_file(path: Path) -> dict[str, Any]:
    """解析单个 .job 文件"""
    config = {}

    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith("#"):
            continue

        if "=" not in line:
            continue

        key, _, value = line.partition("=")
        key, value = key.strip(), value.strip()

        if key == "dependencies":
            config[key] = [d.strip() for d in value.split(",") if d.strip()]
        elif value.lstrip("-").isdigit():
            config[key] = int(value)
        else:
            config[key] = value

    return config


def collect_jobs(directory: Path, recursive: bool = False) -> dict[str, dict]:
    """收集目录下所有 .job 文件"""
    pattern = "**/*.job" if recursive else "*.job"
    jobs = {}

    for job_file in sorted(directory.glob(pattern)):
        job_name = job_file.stem
        jobs[job_name] = parse_job_file(job_file)

    return jobs


def export_to_yaml(
    job_dir: Path,
    output: Path,
    project_name: str,
    description: str = "",
    recursive: bool = False,
) -> None:
    """导出为 YAML 文件"""
    jobs = collect_jobs(job_dir, recursive)

    if not jobs:
        print(f"警告: {job_dir} 下未找到 .job 文件", file=sys.stderr)
        return

    data = {
        "project": {
            "name": project_name,
            "description": description,
            "export_time": datetime.now().strftime("%Y-%m-%d %H:%M:%S"),
        },
        "jobs": jobs,
    }

    output.write_text(
        yaml.dump(data, allow_unicode=True, sort_keys=False, default_flow_style=False),
        encoding="utf-8",
    )

    print(f"导出完成: {output} ({len(jobs)} 个任务)")


def main():
    parser = argparse.ArgumentParser(description="Azkaban .job 文件转 YAML")
    parser.add_argument("directory", type=Path, help="包含 .job 文件的目录")
    parser.add_argument("-o", "--output", type=Path, default=Path("azkaban.yaml"), help="输出文件路径")
    parser.add_argument("-n", "--name", default="azkaban_project", help="项目名称")
    parser.add_argument("-d", "--desc", default="", help="项目描述")
    parser.add_argument("-r", "--recursive", action="store_true", help="递归搜索子目录")

    args = parser.parse_args()

    if not args.directory.is_dir():
        print(f"错误: {args.directory} 不是有效目录", file=sys.stderr)
        sys.exit(1)

    export_to_yaml(args.directory, args.output, args.name, args.desc, args.recursive)


if __name__ == "__main__":
    main()
