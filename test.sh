#!/bin/sh
# Build and run the business-rule tests.
cd "$(dirname "$0")" || exit 1
mkdir -p out && javac -encoding UTF-8 -d out -sourcepath src src/app/Main.java \
  && javac -encoding UTF-8 -cp out -d out test/SystemTest.java && exec java -cp out SystemTest
