@echo off
echo =========================================================
echo  Creando instalador para Windows (MSI y EXE)
echo =========================================================

echo.
echo Configuracion Java...
set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
echo Ejecutando gradle...
call gradlew.bat :composeApp:packageMsi :composeApp:packageExe

if %errorlevel% neq 0 (
    echo.
    echo [ERROR] Hubo un problema al crear el instalador.
    pause
    exit /b %errorlevel%
)

echo.
echo [EXITO] Los instaladores se crearon correctamente.
echo Puedes encontrarlos en: composeApp\build\compose\binaries\main\
pause
