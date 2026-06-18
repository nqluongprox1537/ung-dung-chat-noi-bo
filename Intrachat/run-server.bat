@echo off
cd /d %~dp0\server
call mvn clean package
java -jar target\intrachat-server.jar
pause