#!/bin/sh
# atalho: ./pv.sh modulo [filtro] [tamanho]
/d/REINOS/workspace/.venv/Scripts/python.exe prova.py "$1" "$2" "${3:-520}" "$(cygpath -w $TEMP/prova.png)"
