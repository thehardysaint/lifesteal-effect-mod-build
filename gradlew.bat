@echo off
setlocal
set "GRADLE_VERSION=8.8"
set "GRADLE_HOME=%USERPROFILE%\.gradle\manual\gradle-%GRADLE_VERSION%"
set "GRADLE_BASE=%USERPROFILE%\.gradle\manual"
if exist "%GRADLE_HOME%\bin\gradle.bat" goto run_gradle
if not exist "%GRADLE_BASE%" mkdir "%GRADLE_BASE%"
echo Gradle %GRADLE_VERSION% not found. Downloading it now...
set "GRADLE_ZIP=%TEMP%\gradle-%GRADLE_VERSION%-bin.zip"
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%GRADLE_ZIP%'; Expand-Archive -LiteralPath '%GRADLE_ZIP%' -DestinationPath '%GRADLE_BASE%' -Force"
if errorlevel 1 (
  echo Could not download Gradle. Check your internet connection and try again.
  exit /b 1
)
:run_gradle
call "%GRADLE_HOME%\bin\gradle.bat" %*
exit /b %ERRORLEVEL%
