@echo off
setlocal
set "ROOT=%~dp0.."
for %%I in ("%ROOT%") do set "ROOT=%%~fI"
cd /d "%ROOT%" || exit /b 1

if not defined JAVA_HOME (
  echo ERRO: defina JAVA_HOME para um JDK 25 antes de executar este script.
  exit /b 2
)
if not exist "%JAVA_HOME%\bin\jpackage.exe" (
  echo ERRO: jpackage.exe nao encontrado em "%JAVA_HOME%\bin".
  exit /b 2
)
where mvn >nul 2>nul || (echo ERRO: Maven nao encontrado no PATH.& exit /b 2)
where candle >nul 2>nul || (echo ERRO: candle.exe nao encontrado. Instale WiX Toolset 3.14.1 e adicione sua pasta bin ao PATH.& exit /b 2)
where light >nul 2>nul || (echo ERRO: light.exe nao encontrado. Instale WiX Toolset 3.14.1 e adicione sua pasta bin ao PATH.& exit /b 2)

call mvn -B clean package org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/jpackage-input/lib
if errorlevel 1 exit /b %errorlevel%
if not exist target\jpackage-input mkdir target\jpackage-input
copy /Y target\naja-normalizador-auditor-java-2.0.0.jar target\jpackage-input\ >nul
if errorlevel 1 exit /b %errorlevel%

if exist target\dist\windows rmdir /S /Q target\dist\windows
mkdir target\dist\windows

set "JFX_JMODS=C:\Java\javafx-jmods-25.0.5"
if not exist "%JFX_JMODS%\javafx.controls.jmod" (
  echo ERRO: JMODs do JavaFX nao encontrados em "%JFX_JMODS%".
  exit /b 2
)

call mvn -B clean package
if errorlevel 1 exit /b %errorlevel%

if exist target\jpackage-input rmdir /S /Q target\jpackage-input
mkdir target\jpackage-input
copy /Y target\naja-normalizador-auditor-java-2.0.0.jar target\jpackage-input\ >nul

if exist target\dist\windows rmdir /S /Q target\dist\windows
mkdir target\dist\windows

"%JAVA_HOME%\bin\jpackage.exe" ^
  --type exe ^
  --name "NAJA - Normalizador e auditor Java" ^
  --app-version 2.0.0 ^
  --vendor "William Lima" ^
  --description "Normalizador e auditor de projetos Java" ^
  --input target\jpackage-input ^
  --main-jar naja-normalizador-auditor-java-2.0.0.jar ^
  --main-class org.springframework.boot.loader.launch.JarLauncher ^
  --module-path "%JFX_JMODS%" ^
  --add-modules javafx.controls,jdk.compiler,java.sql,java.naming,java.management,java.desktop,java.instrument,java.xml,java.net.http,java.security.jgss,jdk.unsupported ^
  --dest target\dist\windows ^
  --icon assets\naja.ico ^
  --win-menu ^
  --win-menu-group "NAJA" ^
  --win-shortcut ^
  --win-per-user-install
if errorlevel 1 exit /b %errorlevel%
if errorlevel 1 exit /b %errorlevel%
echo Empacotamento concluido. Saida: target\dist\windows
endlocal
