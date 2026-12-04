@echo off
echo Building Lifesteal Effect for all three loaders...
call "%~dp0gradlew.bat" -p forge build
call "%~dp0gradlew.bat" -p neoforge build
call "%~dp0gradlew.bat" -p fabric build
