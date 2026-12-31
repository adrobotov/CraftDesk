# Запуск JavaFX-клиента CraftDesk
# Требования: JDK 21+, Maven, настроенная база данных

$ErrorActionPreference = "Stop"

Write-Host "=== CraftDesk JavaFX Client ===" -ForegroundColor Cyan
Write-Host ""

# Сборка проекта
Write-Host "Сборка проекта..." -ForegroundColor Yellow
mvn clean compile -q

if ($LASTEXITCODE -ne 0) {
    Write-Host "Ошибка сборки!" -ForegroundColor Red
    exit 1
}

Write-Host "Сборка завершена." -ForegroundColor Green
Write-Host ""

# Запуск JavaFX-клиента (cmd /c для обхода проблем PowerShell с аргументами)
Write-Host "Запуск JavaFX-клиента..." -ForegroundColor Yellow
cmd /c "mvn -f craftdesk-fxapp/pom.xml javafx:run"
