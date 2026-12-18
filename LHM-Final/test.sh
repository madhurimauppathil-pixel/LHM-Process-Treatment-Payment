#!/bin/sh
# Runs all the unit, integration and system tests.
java -cp out:out-test:lib/junit-4.13.2.jar:lib/hamcrest-core-1.3.jar org.junit.runner.JUnitCore lhm.AllTests
