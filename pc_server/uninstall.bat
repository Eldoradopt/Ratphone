@echo off
echo Uninstalling Ratphone Server...
echo.

echo Stopping server...
taskkill /F /IM RatphoneServer.exe 2>nul
echo.

echo Removing from startup...
python install_autostart.py remove
echo.

echo Uninstallation complete!
pause
