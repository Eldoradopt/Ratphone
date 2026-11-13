@echo off
echo Building Ratphone Server executable...
echo.

python -m PyInstaller ratphone.spec --clean

echo.
echo Done! Executable in dist/RatphoneServer.exe
pause
