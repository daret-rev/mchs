@echo off
echo Building...
call gradlew.bat clean
call gradlew.bat packageUberJarForCurrentOS
if errorlevel 1 exit /b 1
for /r build\compose\jars %%f in (*.jar) do set JAR=%%~nf%%~xf
jpackage --type msi --input build\compose\jars --main-jar %JAR% --name MCHS --vendor "Daret (daret-rev)" --win-shortcut --win-menu --dest installer
if errorlevel 1 exit /b 1
echo Installer in installer\
if not defined CI pause