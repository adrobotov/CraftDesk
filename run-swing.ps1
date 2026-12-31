# Запуск Swing-клиента CraftDesk
# Требования: JDK 21+, Maven, настроенная база данных

$ErrorActionPreference = "Stop"

Write-Host "=== CraftDesk Swing Client ===" -ForegroundColor Cyan
Write-Host ""

# Сборка и установка всех модулей в локальный репозиторий
Write-Host "Сборка проекта..." -ForegroundColor Yellow
cmd /c "mvn clean install -q"

if ($LASTEXITCODE -ne 0) {
    Write-Host "Ошибка сборки!" -ForegroundColor Red
    exit 1
}

Write-Host "Сборка завершена." -ForegroundColor Green
Write-Host ""

# Запуск Swing-клиента
Write-Host "Запуск Swing-клиента..." -ForegroundColor Yellow
cmd /c "mvn -f craftdesk-app/pom.xml exec:java -Dexec.mainClass=org.avdrobotov.craftdesk.CraftDeskApp"
