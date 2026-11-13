@echo off
echo Creating Ratphone release package...
echo.

echo Checking for executable...
if not exist "dist\RatphoneServer.exe" (
    echo Error: RatphoneServer.exe not found!
    echo Please run build_exe.bat first.
    pause
    exit /b 1
)

echo Copying files...
if exist release rmdir /s /q release
mkdir release
copy dist\RatphoneServer.exe release\
copy install.bat release\
copy uninstall.bat release\
copy README_INSTALL.md release\
mkdir release\APK
copy ..\app\build\outputs\apk\release\app-release.apk release\APK\Ratphone-v1.0.apk 2>nul
if not exist "release\APK\Ratphone-v1.0.apk" (
    echo Warning: APK not found. Please build the APK first.
    echo Run: cd .. && ./gradlew assembleRelease
)

echo.
echo Creating ZIP...
powershell Compress-Archive -Path release -DestinationPath Ratphone-v1.0.zip -Force

echo.
echo Release package created: Ratphone-v1.0.zip
echo.
echo Contents:
echo - RatphoneServer.exe (Windows server)
echo - install.bat (Auto-start installer)
echo - uninstall.bat (Uninstaller)
echo - README_INSTALL.md (User instructions)
echo - APK/Ratphone-v1.0.apk (Android app)
echo.
pause
