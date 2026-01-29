@echo off
echo ========================================
echo 重启数据血缘可视化系统
echo ========================================
echo.

echo 正在停止现有进程...
taskkill /F /IM python.exe /FI "WINDOWTITLE eq visualizer*" 2>nul
taskkill /F /IM pythonw.exe /FI "WINDOWTITLE eq visualizer*" 2>nul

echo 等待2秒...
timeout /t 2 /nobreak >nul

echo.
echo 正在启动应用...
start "Data Lineage Visualizer" python visualizer.py

echo.
echo ========================================
echo 应用已启动！
echo 访问地址: http://localhost:8051
echo ========================================
echo.
echo 按任意键关闭此窗口...
pause >nul
