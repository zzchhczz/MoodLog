@echo off
chcp 65001 >nul
rem MoodLog: быстрая сборка APK (Windows).
rem   build.bat          - debug APK в dist\
rem   build.bat release  - release APK в dist\
rem   build.bat test     - сначала юнит-тесты, потом debug APK
rem Нужны JDK 17+ и Android SDK. Скрипт сам ищет JDK/SDK и при необходимости создаёт local.properties.
setlocal
cd /d "%~dp0"
set "MODE=%~1"
if "%MODE%"=="" set "MODE=debug"

rem --- JDK ---
if not defined JAVA_HOME if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"
if not defined JAVA_HOME if exist "%ProgramFiles%\Android\Android Studio1\jbr\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Android\Android Studio1\jbr"
if not defined JAVA_HOME if exist "%LOCALAPPDATA%\Programs\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=%LOCALAPPDATA%\Programs\Android Studio\jbr"
if defined JAVA_HOME echo JDK: %JAVA_HOME%

rem --- Android SDK ---
if exist local.properties goto have_sdk
set "SDK=%ANDROID_HOME%"
if not defined SDK set "SDK=%ANDROID_SDK_ROOT%"
if not defined SDK if exist "%LOCALAPPDATA%\Android\Sdk\platforms" set "SDK=%LOCALAPPDATA%\Android\Sdk"
if not defined SDK goto no_sdk
set "SDK=%SDK:\=/%"
> local.properties echo sdk.dir=%SDK%
echo SDK: %SDK%
:have_sdk

rem --- Gradle ---
if exist gradlew.bat goto use_wrapper
where gradle.bat >nul 2>nul
if not errorlevel 1 goto use_gradle
echo Нет gradlew.bat и нет gradle в PATH
exit /b 1
:use_wrapper
set "GRADLE=gradlew.bat"
goto tasks
:use_gradle
set "GRADLE=gradle.bat"

:tasks
if /i not "%MODE%"=="test" goto build
echo == юнит-тесты ==
call "%GRADLE%" :app:testDebugUnitTest --console=plain
if errorlevel 1 echo [WARN] тесты упали — собираю APK всё равно

:build
if /i "%MODE%"=="release" goto rel
call "%GRADLE%" :app:assembleDebug --console=plain
if errorlevel 1 goto fail
set "APKDIR=debug"
goto copy
:rel
call "%GRADLE%" :app:assembleRelease --console=plain
if errorlevel 1 goto fail
set "APKDIR=release"

:copy
if not exist dist mkdir dist
copy /y "app\build\outputs\apk\%APKDIR%\*.apk" "dist\" >nul
echo.
echo Готово: dist\
dir /b dist\*.apk
exit /b 0

:fail
echo.
echo ===== СБОРКА НЕ УДАЛАСЬ =====
exit /b 1

:no_sdk
echo Android SDK не найден — установите Android Studio или задайте ANDROID_HOME / local.properties
exit /b 1
