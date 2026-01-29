@echo off 
chcp 65001 >nul 2>&1 
echo Starting the program... 
"D:\Python\Python313\pythonw.exe" "D:\Notes\visualizer_GUI\run.py" 
echo Program started (running in background) 
timeout /t 2 /nobreak   :: Delay 2 seconds before closing window
