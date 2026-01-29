#!/usr/bin/env python
"""
简单的重启脚本 - 不依赖psutil
"""
import os
import sys
import time
import subprocess
import signal

def main():
    print("="*60)
    print("数据血缘可视化系统 - 重启工具")
    print("="*60)
    print()

    print("请按照以下步骤操作:")
    print()
    print("1. 找到运行 visualizer.py 的终端窗口")
    print("2. 按 Ctrl+C 停止应用")
    print("3. 等待应用完全停止")
    print()

    input("完成上述步骤后，按 Enter 继续启动新应用...")

    print("\n正在启动visualizer...")

    # 检查visualizer.py是否存在
    if not os.path.exists('visualizer.py'):
        print("错误: 找不到 visualizer.py 文件")
        print("请确保在项目根目录运行此脚本")
        return

    try:
        # 启动新进程
        if sys.platform == 'win32':
            # Windows
            subprocess.Popen(['python', 'visualizer.py'])
        else:
            # Linux/Mac
            subprocess.Popen(['python', 'visualizer.py'])

        print("\n✓ Visualizer已启动")
        print("\n访问地址: http://localhost:8051")
        print("\n" + "="*60)
        print("重启完成！")
        print("="*60)
        print("\n提示: 刷新浏览器页面以加载新代码")

    except Exception as e:
        print(f"\n错误: 启动失败 - {e}")
        print("\n请手动运行: python visualizer.py")

if __name__ == '__main__':
    try:
        main()
    except KeyboardInterrupt:
        print("\n\n已取消")
