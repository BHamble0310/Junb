#!/usr/bin/env python
"""
强制重启脚本 - 停止所有Python进程并重新启动visualizer
"""
import os
import sys
import time
import subprocess
import signal

def kill_all_python():
    """强制停止所有Python进程"""
    print("正在停止所有Python进程...")

    if sys.platform == 'win32':
        # Windows
        try:
            subprocess.run(['taskkill', '/F', '/IM', 'python.exe'],
                         capture_output=True, check=False)
            subprocess.run(['taskkill', '/F', '/IM', 'pythonw.exe'],
                         capture_output=True, check=False)
            print("✓ 已停止所有Python进程")
            return True
        except Exception as e:
            print(f"警告: {e}")
            return False
    else:
        # Linux/Mac
        try:
            subprocess.run(['pkill', '-9', 'python'], check=False)
            print("✓ 已停止所有Python进程")
            return True
        except Exception as e:
            print(f"警告: {e}")
            return False

def start_visualizer():
    """启动visualizer"""
    print("\n正在启动visualizer...")

    if not os.path.exists('visualizer.py'):
        print("错误: 找不到 visualizer.py")
        return False

    try:
        if sys.platform == 'win32':
            # Windows - 在新窗口中启动
            subprocess.Popen(
                ['cmd', '/c', 'start', 'cmd', '/k', 'python', 'visualizer.py'],
                shell=True
            )
        else:
            # Linux/Mac
            subprocess.Popen(['python', 'visualizer.py'])

        print("✓ Visualizer已启动")
        return True
    except Exception as e:
        print(f"错误: {e}")
        return False

def main():
    print("="*60)
    print("数据血缘可视化系统 - 强制重启")
    print("="*60)
    print()
    print("警告: 此脚本将停止所有Python进程！")
    print()

    response = input("确定要继续吗? (y/n): ")
    if response.lower() != 'y':
        print("已取消")
        return

    print()

    # 停止所有Python进程
    kill_all_python()

    # 等待
    print("\n等待3秒...")
    time.sleep(3)

    # 启动新进程
    if start_visualizer():
        print("\n" + "="*60)
        print("✓ 重启完成！")
        print("="*60)
        print("\n访问地址: http://localhost:8051")
        print("\n重要提示:")
        print("1. 在浏览器中按 Ctrl+Shift+R 硬刷新页面")
        print("2. 查看新打开的窗口中的日志")
        print("3. 点击节点或边时应该看到详细的日志输出:")
        print("   - Callback triggered by: lineage-graph.tapNodeData")
        print("   - Node clicked: table_name")
        print("   或")
        print("   - Callback triggered by: lineage-graph.tapEdgeData")
        print("   - Edge clicked: table_a -> table_b")
    else:
        print("\n重启失败")

if __name__ == '__main__':
    try:
        main()
    except KeyboardInterrupt:
        print("\n\n已取消")
    except Exception as e:
        print(f"\n错误: {e}")
        import traceback
        traceback.print_exc()
