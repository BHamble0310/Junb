@echo off
chcp 65001 >nul 2>&1  :: Enable UTF-8 encoding
cls

:: ==================== Please modify to your actual paths ====================
set "python_path=D:\Python\Python313\pythonw.exe"  :: Python interpreter path (use pythonw.exe for no console window)
set "script_path=D:\Notes\visualizer_GUI\run.py"  :: Your Python script path
:: =============================================================================

:: Check if Python interpreter exists
if not exist "%python_path%" (
    echo Error: Python interpreter not found!
    echo Please check the path: %python_path%
    pause
    exit /b 1
)

:: Check if Python script exists
if not exist "%script_path%" (
    echo Error: Python script not found!
    echo Please check the path: %script_path%
    pause
    exit /b 1
)

:: Create a batch script to launch the Python program (run_my_program.bat)
set "run_bat_path=%~dp0run_my_program.bat"  :: Generated launch script (in the same directory as this script)
echo @echo off > "%run_bat_path%"
echo chcp 65001 ^>nul 2^>^&1 >> "%run_bat_path%"
echo echo Starting the program... >> "%run_bat_path%"
echo "%python_path%" "%script_path%" >> "%run_bat_path%"
echo echo Program started (running in background) >> "%run_bat_path%"
echo timeout /t 2 /nobreak >nul 2>&1 >> "%run_bat_path%"  :: Delay 2 seconds before closing window

:: ------------------- Key change: Use default startup folder path directly -------------------
:: Replace original registry query logic, directly specify default startup folder path for current user
set "startup_folder=%APPDATA%\Microsoft\Windows\Start Menu\Programs\Startup"
:: --------------------------------------------------------------------------------------------

:: Check if startup folder exists; if not, create it manually
if not exist "%startup_folder%" (
    echo Info: Startup folder does not exist, creating it now...
    md "%startup_folder%"  :: Automatically create the folder
)

:: Create a shortcut in the startup folder
set "shortcut_path=%startup_folder%\run_my_program.lnk"
powershell -Command "$OutputEncoding = [System.Text.Encoding]::UTF8; $WshShell = New-Object -ComObject WScript.Shell; $shortcut = $WshShell.CreateShortcut('%shortcut_path%'); $shortcut.TargetPath = '%run_bat_path%'; $shortcut.WorkingDirectory = '%~dp0'; $shortcut.Save()" >nul 2>&1

:: Verify result
if exist "%shortcut_path%" (
    echo Setup successful!
    echo 1. Launch script has been created: %run_bat_path%
    echo 2. Auto-start shortcut has been added (location: %startup_folder%)
    echo You can double-click %run_bat_path% to test the program launch
) else (
    echo Error: Failed to create auto-start shortcut!
    pause
    exit /b 1
)

pause