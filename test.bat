@echo off
rem Compiles and runs all tests.
cd /d "%~dp0"
javac -encoding UTF-8 -d out src\pow\*.java test\pow\*.java && java -cp out pow.AllTests
