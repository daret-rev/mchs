@echo off
echo Building...
call gradlew.bat clean
if errorlevel 1 exit /b 1

call gradlew.bat packageMsi
if errorlevel 1 exit /b 1

if not exist installer mkdir installer
copy /Y build\compose\binaries\main\msi\*.msi installer\
if errorlevel 1 exit /b 1

echo Installer in installer\
if not defined CI pause