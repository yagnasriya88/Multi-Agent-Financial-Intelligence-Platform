@REM Maven Wrapper script for Windows
@echo off
setlocal

set "MAVEN_PROJECTBASEDIR=%~dp0"
set "MAVEN_CMD=mvn"

if exist "%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.jar" (
    set "MAVEN_CMD=java -jar \"%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.jar\""
)

%MAVEN_CMD% %*
