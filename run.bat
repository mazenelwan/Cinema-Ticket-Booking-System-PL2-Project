@echo off
rem Build and start the application (Windows). Needs JDK 11 or newer.
cd /d "%~dp0"
if not exist out mkdir out
javac -encoding UTF-8 -d out -sourcepath src src\app\Main.java || goto :fail
java -cp out app.Main || goto :fail
goto :eof
:fail
pause
