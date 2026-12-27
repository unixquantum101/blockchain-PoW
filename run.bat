@echo off
rem Compiles and starts the program. Examples: run.bat   run.bat a   run.bat all
cd /d "%~dp0"
javac -encoding UTF-8 -d out src\pow\*.java && java -cp out pow.Main %*
