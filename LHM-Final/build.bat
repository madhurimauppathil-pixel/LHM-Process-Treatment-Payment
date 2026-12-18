@echo off
rem Compiles the program and the tests on Windows (JDK 11 or later). Run from this folder.
if exist out rmdir /s /q out
if exist out-test rmdir /s /q out-test
mkdir out
mkdir out-test
dir /s /b src\main\java\*.java > main-files.txt
dir /s /b src\test\java\*.java > test-files.txt
javac --release 11 -d out @main-files.txt
javac --release 11 -cp out;lib\junit-4.13.2.jar;lib\hamcrest-core-1.3.jar -d out-test @test-files.txt
del main-files.txt test-files.txt
echo Build finished.
