@echo off
setlocal EnableExtensions
set "GRADLE_VERSION=8.9"
set "GRADLE_HOME_BOOT=%USERPROFILE%\.gradle\bootstrap\gradle-%GRADLE_VERSION%"
set "GRADLE_EXE=%GRADLE_HOME_BOOT%\bin\gradle.bat"
if exist "%GRADLE_EXE%" goto runGradle
if not exist "%USERPROFILE%\.gradle\bootstrap" mkdir "%USERPROFILE%\.gradle\bootstrap"
echo [EnhancementEffectGame] Gradle %GRADLE_VERSION% 다운로드 및 준비 중...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $v='%GRADLE_VERSION%'; $root=Join-Path $env:USERPROFILE '.gradle\bootstrap'; $zip=Join-Path $root ('gradle-'+$v+'-bin.zip'); $url='https://services.gradle.org/distributions/gradle-'+$v+'-bin.zip'; Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $zip; Expand-Archive -LiteralPath $zip -DestinationPath $root -Force; Remove-Item $zip -Force"
if errorlevel 1 (
  echo [ERROR] Gradle 다운로드 실패. 인터넷 연결 및 PowerShell 실행 정책을 확인하세요.
  exit /b 1
)
:runGradle
call "%GRADLE_EXE%" %*
exit /b %ERRORLEVEL%
