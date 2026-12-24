@echo off
rem Abre o Estudio REINOS. Na primeira vez, prepara um Python isolado nesta pasta.
cd /d "%~dp0"
if not exist .venv\Scripts\python.exe (
  echo Preparando o estudio pela primeira vez...
  py -3 -m venv .venv || (echo Instale o Python 3.12 ou mais novo em python.org & pause & exit /b 1)
  .venv\Scripts\python.exe -m pip install --quiet numpy pillow || (echo Nao consegui baixar numpy e pillow. & pause & exit /b 1)
)
.venv\Scripts\python.exe -X utf8 estudio.py %*
if errorlevel 1 pause
