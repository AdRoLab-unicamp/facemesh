@echo off
setlocal

set "ROOT_DIR=%~dp0"
set "PARTS_DIR=%ROOT_DIR%mediapipe-jni-parts"
set "OUTPUT=%ROOT_DIR%app\src\main\jniLibs\libmediapipe_jni.so"
set "TEMP_OUTPUT=%OUTPUT%.tmp"
set "EXPECTED_SHA256=0337f5646e758a715e98eaafa9efed4113fc94cb38a879d80c4aa2b87becc807"

if not exist "%ROOT_DIR%app\src\main\jniLibs" mkdir "%ROOT_DIR%app\src\main\jniLibs"
if exist "%TEMP_OUTPUT%" del "%TEMP_OUTPUT%"

copy /b "%PARTS_DIR%\part-001.bin"+"%PARTS_DIR%\part-002.bin"+"%PARTS_DIR%\part-003.bin"+"%PARTS_DIR%\part-004.bin"+"%PARTS_DIR%\part-005.bin" "%TEMP_OUTPUT%" >nul
if errorlevel 1 goto failed

for /f "usebackq delims=" %%H in (`powershell -NoProfile -Command "(Get-FileHash -Algorithm SHA256 -LiteralPath '%TEMP_OUTPUT%').Hash.ToLower()"`) do set "ACTUAL_SHA256=%%H"
if /i not "%ACTUAL_SHA256%"=="%EXPECTED_SHA256%" goto checksum_failed

move /y "%TEMP_OUTPUT%" "%OUTPUT%" >nul
if errorlevel 1 goto failed
echo Reconstructed and verified: %OUTPUT%
exit /b 0

:checksum_failed
del "%TEMP_OUTPUT%" 2>nul
echo Error: reconstructed file checksum does not match.
exit /b 1

:failed
del "%TEMP_OUTPUT%" 2>nul
echo Error: could not reconstruct the file. Check that all parts are present.
exit /b 1
