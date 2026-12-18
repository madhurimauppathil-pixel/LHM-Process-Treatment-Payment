# LHM Management System – Process Treatment Payment

Applied Software Engineering (CP6UA19O), Assignment 2: Java implementation, OCL rules and JUnit tests
for the use case Process Treatment Payment (designed in Assignment 1 with the Bridge pattern).

Requirements: Java 11 or later and JUnit 4.13.2 (the two jar files are in each `lib` folder).

## Folders
- `LHM-NetBeans` – the Apache NetBeans project (production code in `src`, tests in `test`).
- `LHM-Final` – the same code for the command line (`src/main/java` and `src/test/java`) with scripts.

The Java files in both folders are identical.

## Run in NetBeans
Open `LHM-NetBeans` with File > Open Project. Right-click the project and choose Clean and Build,
then Run (main class `lhm.app.Main`), then Test. Expected result: 145 tests, all pass.

## Run from the command line (in `LHM-Final`)
- Linux/macOS: `./build.sh`, then `./run.sh` and `./test.sh`
- Windows: `build.bat`, then `run.bat` and `test.bat`

Expected test result: `OK (145 tests)`.
