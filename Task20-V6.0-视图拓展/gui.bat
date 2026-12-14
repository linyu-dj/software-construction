@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist out mkdir out

rem 与 run.bat 同样的做法：参数文件里只写相对路径，避开中文路径编码问题。
setlocal enabledelayedexpansion
set "PREFIX=%CD%\"
break > sources.txt
for /f "delims=" %%i in ('dir /s /b src\*.java') do (
    set "line=%%i"
    set "line=!line:%PREFIX%=!"
    echo !line!>> sources.txt
)

javac -encoding UTF-8 -d out @sources.txt
if errorlevel 1 (
    echo Build failed.
    pause
    exit /b 1
)

java -Dfile.encoding=UTF-8 -cp out campus.gui.GuiMain
pause
