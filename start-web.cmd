@echo off
cd /d "%~dp0"
python scripts\run_web.py
if errorlevel 1 pause
