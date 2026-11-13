@echo off
echo Installing Ratphone Server...
echo.

echo Adding to Windows startup...
python install_autostart.py
echo.

echo Starting server...
start RatphoneServer.exe
echo.

echo Installation complete!
echo Ratphone Server will start automatically when Windows starts.
pause
