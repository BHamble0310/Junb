#!/usr/bin/env python
"""
重启数据血缘可视化系统
"""
import os
import sys
import time
import subprocess
import psutil

def find_visualizer_processes():
    """查找正在运行的visualizer进程"""
    processes = []
    for proc in psutil.process_iter(['pid', 'name', 'cmdline']):
        try:
            cmdline = proc.info['cmdline']
            if cmdline and 'visualizer.py' in ' '.join(cmdline):
                processes.append(proc)
        except (psutil.NoSuchProcess, psutil.AccessDenied):
            pass
    return processes

def stop_visualizer():
    """停止所有visualizer进程"""
    processes = find_visualizer_processes()
    if not processes:
        print("没有找到正在运行的visualizer进程")
        return True

    print(f"找到 {len(processes)} 个visualizer进程，正在停止...")
    for proc in processes:
        try:
            print(f"  停止进程 PID={proc.pid}")
            proc.terminate()
        except Exception as e:
            print(f"  警告: 无法停止进程 {proc.pid}: {e}")

    # 等待进程结束
    time.sleep(2)

    # 检查是否还有进程
    remaining = find_visualizer_processes()
    if remaining:
        print(f"警告: 仍有 {len(remaining)} 个进程未停止，尝试强制结束...")
        for proc in remaining:
            try:
                proc.kill()
            except Exception as e:
                print(f"  错误: 无法强制结束进程 {proc.pid}: {e}")
        time.sleep(1)

    return len(find_visualizer_processes()) == 0

def start_visualizer():
    """启动visualizer"""
    print("\n正在启动visualizer...")

    # 检查visualizer.py是否存在
    if not os.path.exists('visualizer.py'):
        print("错误: 找不到 visualizer.py 文件")
        return False

    try:
        # 启动新进程
        if sys.platform == 'win32':
            # Windows: 使用 pythonw 在后台运行
            subprocess.Popen(
                ['pythonw', 'visualizer.py'],
                creationflags=subprocess.CREATE_NEW_CONSOLE
            )
        else:
            # Linux/Mac: 使用 nohup 在后台运行
            subprocess.Popen(
                ['nohup', 'python', 'visualizer.py', '&'],
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL
            )

        print("✓ Visualizer已启动")
        print("\n访问地址: http://localhost:8051")
        return True
    except Exception as e:
        print(f"错误: 启动失败 - {e}")
        return False

def main():
    print("="*60)
    print("数据血缘可视化系统 - 重启工具")
    print("="*60)
    print()

    # 停止现有进程
    if not stop_visualizer():
        print("\n警告: 无法完全停止所有进程")
        response = input("是否继续启动新进程? (y/n): ")
        if response.lower() != 'y':
            print("已取消")
            return
    else:
        print("✓ 所有进程已停止")

    # 等待一下
    print("\n等待2秒...")
    time.sleep(2)

    # 启动新进程
    if start_visualizer():
        print("\n" + "="*60)
        print("重启完成！")
        print("="*60)
    else:
        print("\n重启失败，请手动启动: python visualizer.py")

if __name__ == '__main__':
    try:
        main()
    except KeyboardInterrupt:
        print("\n\n已取消")
    except Exception as e:
        print(f"\n错误: {e}")
        import traceback
        traceback.print_exc()
