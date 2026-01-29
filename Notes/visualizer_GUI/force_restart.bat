@echo off
chcp 65001 >nul
echo ========================================
echo 强制重启数据血缘可视化系统
echo ========================================
echo.

echo [1/4] 正在查找并停止所有Python进程...
tasklist | findstr /i "python.exe pythonw.exe" >nul
if %errorlevel% == 0 (
    echo 找到Python进程，正在停止...
    taskkill /F /IM python.exe 2>nul
    taskkill /F /IM pythonw.exe 2>nul
    echo 已停止所有Python进程
) else (
    echo 没有找到运行中的Python进程
)

echo.
echo [2/4] 等待3秒确保进程完全停止...
timeout /t 3 /nobreak >nul

echo.
echo [3/4] 正在启动新应用...
start "Data Lineage Visualizer" cmd /k "python visualizer.py"

echo.
echo [4/4] 等待2秒让应用启动...
timeout /t 2 /nobreak >nul

echo.
echo ========================================
echo ✓ 应用已重启！
echo ========================================
echo.
echo 访问地址: http://localhost:8051
echo.
echo 重要提示:
echo 1. 在浏览器中按 Ctrl+Shift+R 硬刷新页面
echo 2. 查看新打开的窗口中的日志
echo 3. 点击节点或边时应该看到详细的日志输出
echo.
echo 按任意键关闭此窗口...
pause >nul
