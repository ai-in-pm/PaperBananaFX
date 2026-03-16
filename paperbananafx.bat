@echo off
setlocal

set "SCRIPT_DIR=%~dp0"
pushd "%SCRIPT_DIR%" >nul

if not exist "mvnw.cmd" (
  echo [PaperBananaFX] mvnw.cmd not found in "%CD%".
  popd >nul
  exit /b 1
)

if not exist "pom.xml" (
  echo [PaperBananaFX] pom.xml not found in "%CD%".
  popd >nul
  exit /b 1
)

set "MODE=%~1"
if "%MODE%"=="" set "MODE=run"

if /I "%MODE%"=="run" goto :run
if /I "%MODE%"=="test" goto :test
if /I "%MODE%"=="clean-run" goto :cleanrun
if /I "%MODE%"=="help" goto :help

echo [PaperBananaFX] Unknown command: %MODE%
goto :help

:run
call ".\mvnw.cmd" javafx:run
goto :done

:test
call ".\mvnw.cmd" test
goto :done

:cleanrun
call ".\mvnw.cmd" clean javafx:run
goto :done

:help
echo Usage: paperbananafx.bat [run, test, clean-run, help]
echo   run       Launch the JavaFX app (default)
echo   test      Run unit tests
echo   clean-run Clean build and launch app

:done
set "EXIT_CODE=%ERRORLEVEL%"
popd >nul
exit /b %EXIT_CODE%
