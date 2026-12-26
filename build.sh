#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
mkdir -p build/main build/test
javac --release 17 -Xlint:all -Werror -d build/main src/main/java/io/github/srktnc/AarDoctor.java
jar --create --file build/aar-doctor.jar --main-class io.github.srktnc.AarDoctor -C build/main .
javac --release 17 -cp build/aar-doctor.jar -d build/test tests/Check.java examples/Scan.java
java --class-path build/aar-doctor.jar tests/Check.java
java -jar build/aar-doctor.jar scan build/aar-doctor.jar
