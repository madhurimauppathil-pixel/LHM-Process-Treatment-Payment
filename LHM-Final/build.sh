#!/bin/sh
# Compiles the program and the tests (needs JDK 11 or later). Run from this folder.
set -e
LIB=lib/junit-4.13.2.jar:lib/hamcrest-core-1.3.jar
rm -rf out out-test
mkdir out out-test
javac --release 11 -d out $(find src/main -name "*.java")
javac --release 11 -cp out:$LIB -d out-test $(find src/test -name "*.java")
echo "Build finished."
