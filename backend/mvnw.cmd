@echo off
setlocal
set "MAVEN_LOCAL=C:\Users\kirth\.m2\wrapper\dists\apache-maven-3.9.16\0daed3be3ebd1c706f0e69e8b07c6b73f5cc4ea3dfce72a8d0ec2e849ca2ddb0\bin\mvn.cmd"
if exist "%MAVEN_LOCAL%" (
  call "%MAVEN_LOCAL%" %*
  exit /b %ERRORLEVEL%
)
where mvn >nul 2>nul
if %ERRORLEVEL%==0 (
  call mvn %*
  exit /b %ERRORLEVEL%
)
echo Maven not found. Please install Maven 3.9+ or configure MAVEN_HOME.
exit /b 1
