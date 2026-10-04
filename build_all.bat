@echo off
echo ===================================================
echo Compilando para Android (APK Debug)...
echo ===================================================
call gradlew.bat :composeApp:assembleDebug
if %ERRORLEVEL% neq 0 (
    echo.
    echo [ERROR] Fallo la compilacion de Android.
    pause
    exit /b %ERRORLEVEL%
)
echo.
echo [EXITO] APK de Android generado en:
echo composeApp\build\outputs\apk\debug\composeApp-debug.apk
echo.

echo ===================================================
echo Compilando para Windows (Instalador/Ejecutable)...
echo ===================================================
call gradlew.bat :composeApp:packageReleaseDistributionForCurrentOS
if %ERRORLEVEL% neq 0 (
    echo.
    echo [ERROR] Fallo la compilacion de Windows.
    pause
    exit /b %ERRORLEVEL%
)
echo.
echo [EXITO] Instalador/Ejecutable de Windows generado en:
echo composeApp\build\compose\binaries\main\release\
echo ===================================================
echo Todo termino correctamente.
pause
