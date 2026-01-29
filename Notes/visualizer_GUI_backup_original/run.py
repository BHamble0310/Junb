import multiprocessing 
from visualizer import run_app
from auto_git_pull import auto_pull

if __name__ == "__main__":
    # 创建两个进程，分别绑定两个函数
    process1 = multiprocessing.Process(target=run_app)
    process2 = multiprocessing.Process(target=auto_pull)

    # 启动进程
    process1.start()
    process2.start()