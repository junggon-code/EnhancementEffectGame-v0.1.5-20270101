@echo off
setlocal
cd /d "%~dp0"
call gradlew.bat --no-daemon clean assembleRelease
if errorlevel 1 (
  echo.
  echo [FAIL] Release APK build failed. See the error above.
  pause
  exit /b 1
)
echo.
echo [SUCCESS] Unsigned release APK: app\build\outputs\apk\release\app-release-unsigned.apk
echo This APK must be signed before distribution.
pause
