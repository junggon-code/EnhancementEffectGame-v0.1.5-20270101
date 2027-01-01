@echo off
setlocal
cd /d "%~dp0"
call gradlew.bat --no-daemon clean assembleDebug
if errorlevel 1 (
  echo.
  echo [FAIL] Debug APK build failed. See the error above.
  pause
  exit /b 1
)
echo.
echo [SUCCESS] APK: app\build\outputs\apk\debug\app-debug.apk
pause
