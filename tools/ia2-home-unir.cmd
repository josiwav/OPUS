@echo off
setlocal
pushd "%~dp0" || exit /b 1
if exist OPUS-Inicio-IA2.apk (
  echo Ya existe OPUS-Inicio-IA2.apk. Muevelo antes de continuar.
  goto fin
)
for %%N in (01 02 03 04 05 06) do (
  if not exist "OPUS-Inicio-%%N.part" (
    echo Falta OPUS-Inicio-%%N.part en esta carpeta.
    goto fin
  )
)
set "tmpfile=OPUS-Inicio-%RANDOM%-%RANDOM%.tmp"
if exist "%tmpfile%" goto fin
copy /b OPUS-Inicio-01.part+OPUS-Inicio-02.part+OPUS-Inicio-03.part+OPUS-Inicio-04.part+OPUS-Inicio-05.part+OPUS-Inicio-06.part "%tmpfile%" >nul
if errorlevel 1 goto fallo
powershell.exe -NoProfile -NonInteractive -Command "if ((Get-FileHash -LiteralPath $env:tmpfile -Algorithm SHA256).Hash -ne 'EXPECTED_SHA256') {exit 1}"
if errorlevel 1 goto fallo
ren "%tmpfile%" OPUS-Inicio-IA2.apk
if errorlevel 1 goto fallo
echo Listo. OPUS-Inicio-IA2.apk verificado.
goto fin
:fallo
echo No se pudo verificar. Comprueba las seis partes y el espacio disponible.
if exist "%tmpfile%" del "%tmpfile%"
:fin
popd
pause
