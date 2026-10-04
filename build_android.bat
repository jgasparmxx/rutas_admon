@echo off
setlocal

echo ===================================================
echo Compilando aplicacion para Android (APK Debug)...
echo ===================================================

if "%JAVA_HOME%"=="" (
    if exist "C:\Program Files\Android\Android Studio\jbr" (
        set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
    ) else if exist "C:\Program Files\Android\openjdk\jdk-21.0.8" (
        set "JAVA_HOME=C:\Program Files\Android\openjdk\jdk-21.0.8"
    )
)

if defined JAVA_HOME (
    set "PATH=%JAVA_HOME%\bin;%PATH%"
)

call gradlew.bat :composeApp:assembleDebug

if errorlevel 1 goto :build_error

echo(
echo [EXITO] La compilacion de Android termino correctamente.
echo Puedes encontrar tu archivo APK listo para instalar en:
echo composeApp\build\outputs\apk\debug\composeApp-debug.apk
echo(
pause
exit /b 0

:build_error
echo(
echo [ERROR] Ocurrio un problema al compilar para Android.
echo Revisa el mensaje de error de arriba.
echo(
pause
exit /b 1
