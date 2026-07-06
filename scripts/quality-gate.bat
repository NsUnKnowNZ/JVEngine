@echo off
setlocal enabledelayedexpansion

echo ============================================
echo  JVEngine Release Quality Gate
echo  %DATE% %TIME%
echo ============================================
echo.

set PASS_COUNT=0
set FAIL_COUNT=0
set TOTAL=0

:: ---- Gate 1: Clean Build ----
echo [Gate 1] Clean Build
echo ----------------------------------------
call gradlew clean build >nul 2>&1
set /a TOTAL+=1
if %ERRORLEVEL% EQU 0 (
    echo   PASS - All 8 modules built successfully
    set /a PASS_COUNT+=1
) else (
    echo   FAIL - Build failed. Run 'gradlew clean build' to see errors.
    set /a FAIL_COUNT+=1
)
echo.

:: ---- Gate 2: Unit Tests ----
echo [Gate 2] Unit Tests
echo ----------------------------------------
call gradlew test >nul 2>&1
set /a TOTAL+=1
if %ERRORLEVEL% EQU 0 (
    echo   PASS - All tests passed
    set /a PASS_COUNT+=1
) else (
    echo   FAIL - Tests failed. See: engine-core\build\reports\tests\test\index.html
    set /a FAIL_COUNT+=1
)
echo.

:: ---- Gate 3: Example Plugin Build ----
echo [Gate 3] Example Plugin JAR
echo ----------------------------------------
call gradlew :examples-example-plugin:jar >nul 2>&1
set /a TOTAL+=1
if %ERRORLEVEL% EQU 0 (
    echo   PASS - Plugin JAR built
    set /a PASS_COUNT+=1
) else (
    echo   FAIL - Plugin build failed
    set /a FAIL_COUNT+=1
)
echo.

:: ---- Gate 4: Distribution Packages ----
echo [Gate 4] Distribution Packages
echo ----------------------------------------
call gradlew :engine-editor:distZip :engine-launcher:distZip >nul 2>&1
set /a TOTAL+=1
if %ERRORLEVEL% EQU 0 (
    echo   PASS - Editor and launcher dist ZIPs created
    set /a PASS_COUNT+=1
) else (
    echo   FAIL - Distribution packaging failed
    set /a FAIL_COUNT+=1
)
echo.

:: ---- Summary ----
echo ============================================
echo  RESULTS: %PASS_COUNT%/%TOTAL% gates passed
echo ============================================
if %FAIL_COUNT% GTR 0 (
    echo  STATUS: FAIL
    echo.
    echo  Fix the failing gates before proceeding
    echo  to manual smoke tests.
    exit /b 1
) else (
    echo  STATUS: PASS
    echo.
    echo  Automated gates passed. Proceed to manual
    echo  smoke tests (see docs/RELEASE_QUALITY_GATE.md
    echo  Section 3).
    echo.
    echo  Quick smoke commands:
    echo    gradlew :engine-launcher:run
    echo    gradlew :engine-launcher:run --args="2d"
    echo    gradlew :engine-editor:run
    exit /b 0
)
