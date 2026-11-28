@echo off
title FashionHub E-Commerce Store
cd /d "%~dp0"

echo ===================================================
echo   Starting FashionHub Application (Java 21)
echo   Directory: %CD%
echo ===================================================
echo.

if exist "C:\Program Files\Java\jdk-21.0.11" (
    set "JAVA_HOME=C:\Program Files\Java\jdk-21.0.11"
    set "PATH=%JAVA_HOME%\bin;%PATH%"
)

if exist "target\devops-ecommerce-1.0.0-exec.jar" (
    echo Launching packaged FashionHub application...
    java -jar target\devops-ecommerce-1.0.0-exec.jar
) else if exist "target\devops-ecommerce-1.0.0.jar" (
    echo Launching packaged FashionHub application...
    java -jar target\devops-ecommerce-1.0.0.jar
) else if exist mvnw.cmd (
    call mvnw.cmd spring-boot:run
) else (
    call mvn spring-boot:run
)

pause
