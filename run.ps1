# PowerShell Launcher for FashionHub (Java 21)
Set-Location -Path $PSScriptRoot

if (Test-Path "C:\Program Files\Java\jdk-21.0.11") {
    $env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.11"
    $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
}

Write-Host "===================================================" -ForegroundColor Cyan
Write-Host "  Starting FashionHub Application (Java 21)" -ForegroundColor Green
Write-Host "  Directory: $(Get-Location)" -ForegroundColor Gray
Write-Host "===================================================" -ForegroundColor Cyan
Write-Host ""

if (Test-Path "target\devops-ecommerce-1.0.0-exec.jar") {
    Write-Host "Launching packaged FashionHub application..." -ForegroundColor Yellow
    java -jar target\devops-ecommerce-1.0.0-exec.jar
} elseif (Test-Path "target\devops-ecommerce-1.0.0.jar") {
    Write-Host "Launching packaged FashionHub application..." -ForegroundColor Yellow
    java -jar target\devops-ecommerce-1.0.0.jar
} elseif (Test-Path ".\mvnw.cmd") {
    .\mvnw.cmd spring-boot:run
} else {
    mvn spring-boot:run
}
