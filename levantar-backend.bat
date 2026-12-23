@echo off
rem Levanta los 4 microservicios de CORPALIV, cada uno en su ventana.
rem Requiere MySQL (XAMPP) encendido en localhost:3306.
rem Si no existe la variable SECRET, se crea una clave para los tokens que dura mientras esten encendidos.
if not defined SECRET for /f %%i in ('powershell -NoProfile -Command "[guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')"') do set SECRET=%%i
start "ms-admin 9093" cmd /k "cd /d %~dp0ms-admin && mvnw.cmd spring-boot:run"
start "ms-contenidos 9091" cmd /k "cd /d %~dp0ms-contenidos && mvnw.cmd spring-boot:run"
start "ms-vinculacion 9092" cmd /k "cd /d %~dp0ms-vinculacion && mvnw.cmd spring-boot:run"
start "ms-catalogo 9094" cmd /k "cd /d %~dp0ms-catalogo && mvnw.cmd spring-boot:run"
