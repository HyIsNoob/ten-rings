@echo off
cd /d "%~dp0"
rem Shows the four files first. Nothing is uploaded until you press Y.
python tools\release.py || (pause & exit /b 1)
choice /c YN /m "Upload these four files to CurseForge"
if errorlevel 2 exit /b
python tools\release.py --upload
pause
