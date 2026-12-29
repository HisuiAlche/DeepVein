@echo off
setlocal
pushd "%~dp0" || exit /b 1
java -jar "DeepVein-Desktop-@VERSION@.jar"
set "rc=%errorlevel%"
popd
if not "%rc%"=="0" pause
exit /b %rc%
