#!/bin/sh
# Build and start the application (Linux / macOS). Needs JDK 11 or newer.
cd "$(dirname "$0")" || exit 1
mkdir -p out && javac -encoding UTF-8 -d out -sourcepath src src/app/Main.java && exec java -cp out app.Main
