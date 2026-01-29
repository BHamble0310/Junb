#!/usr/bin/env python3
"""
Word to Markdown Converter
将Word文档(.docx)转换为Markdown格式

依赖安装:
pip install mammoth python-docx
"""

import os
import sys
import argparse
from pathlib import Path


def convert_word_to_md_mammoth(docx_path, md_path=None):
    """
    使用mammoth库将Word文档转换为Markdown

    Args:
        docx_path: Word文档路径
        md_path: 输出的Markdown文件路径（可选）

    Returns:
        转换后的Markdown文本
    """
    try:
        import mammoth
    except ImportError:
        print("错误: 未安装mammoth库，请运行: pip install mammoth")
        sys.exit(1)

    docx_path = Path(docx_path)

    if not docx_path.exists():
        raise FileNotFoundError(f"文件不存在: {docx_path}")

    if not docx_path.suffix.lower() in ['.docx', '.doc']:
        raise ValueError(f"不支持的文件格式: {docx_path.suffix}")

    # 如果未指定输出路径，使用相同名称但扩展名为.md
    if md_path is None:
        md_path = docx_path.with_suffix('.md')
    else:
        md_path = Path(md_path)

    print(f"正在转换: {docx_path.name}")

    # 转换文档
    with open(docx_path, "rb") as docx_file:
        result = mammoth.convert_to_markdown(docx_file)
        markdown_text = result.value

        # 显示警告信息
        if result.messages:
            print(f"  警告信息:")
            for message in result.messages:
                print(f"    - {message}")

    # 保存Markdown文件
    with open(md_path, 'w', encoding='utf-8') as md_file:
        md_file.write(markdown_text)

    print(f"  ✓ 已保存到: {md_path}")
    return markdown_text


def convert_directory(input_dir, output_dir=None, recursive=False):
    """
    批量转换目录中的所有Word文档

    Args:
        input_dir: 输入目录
        output_dir: 输出目录（可选，默认为输入目录）
        recursive: 是否递归处理子目录
    """
    input_dir = Path(input_dir)

    if not input_dir.is_dir():
        raise NotADirectoryError(f"不是有效的目录: {input_dir}")

    # 设置输出目录
    if output_dir is None:
        output_dir = input_dir
    else:
        output_dir = Path(output_dir)
        output_dir.mkdir(parents=True, exist_ok=True)

    # 查找所有Word文档
    pattern = '**/*.docx' if recursive else '*.docx'
    docx_files = list(input_dir.glob(pattern))

    if not docx_files:
        print(f"在 {input_dir} 中未找到.docx文件")
        return

    print(f"找到 {len(docx_files)} 个Word文档\n")

    success_count = 0
    fail_count = 0

    for docx_file in docx_files:
        try:
            # 计算相对路径以保持目录结构
            if recursive:
                rel_path = docx_file.relative_to(input_dir)
                md_path = output_dir / rel_path.with_suffix('.md')
                md_path.parent.mkdir(parents=True, exist_ok=True)
            else:
                md_path = output_dir / docx_file.with_suffix('.md').name

            convert_word_to_md_mammoth(docx_file, md_path)
            success_count += 1

        except Exception as e:
            print(f"  ✗ 转换失败: {e}")
            fail_count += 1

    print(f"\n转换完成! 成功: {success_count}, 失败: {fail_count}")


def main():
    parser = argparse.ArgumentParser(
        description='将Word文档转换为Markdown格式',
        formatter_class=argparse.RawDescriptionHelpFormatter,
        epilog="""
示例:
  转换单个文件:
    python word_to_md.py document.docx

  指定输出文件:
    python word_to_md.py document.docx -o output.md

  批量转换目录:
    python word_to_md.py -d ./docs

  递归转换子目录:
    python word_to_md.py -d ./docs -r

  指定输出目录:
    python word_to_md.py -d ./docs -o ./markdown_output
        """
    )

    parser.add_argument('input', nargs='?', help='输入的Word文档路径')
    parser.add_argument('-o', '--output', help='输出的Markdown文件路径或目录')
    parser.add_argument('-d', '--directory', help='批量转换指定目录中的所有Word文档')
    parser.add_argument('-r', '--recursive', action='store_true',
                        help='递归处理子目录（仅在使用-d时有效）')

    args = parser.parse_args()

    try:
        if args.directory:
            # 目录模式
            convert_directory(args.directory, args.output, args.recursive)
        elif args.input:
            # 单文件模式
            convert_word_to_md_mammoth(args.input, args.output)
        else:
            parser.print_help()
            sys.exit(1)

    except KeyboardInterrupt:
        print("\n\n操作已取消")
        sys.exit(1)
    except Exception as e:
        print(f"\n错误: {e}")
        sys.exit(1)


if __name__ == '__main__':
    main()
