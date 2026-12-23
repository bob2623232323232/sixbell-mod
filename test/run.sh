#!/bin/sh
# Tests for the plain-Java parts. No Minecraft needed.
set -e
cd "$(dirname "$0")/.."
out=$(mktemp -d)
javac -d "$out" src/main/java/dev/esscodes/BalParser.java src/main/java/dev/esscodes/SafeFiles.java \
    src/main/java/dev/packtoggles/PrivateChat.java src/main/java/dev/packtoggles/Alerts.java test/dev/packtoggles/AlertsTest.java test/dev/esscodes/ParserTest.java test/dev/packtoggles/PrivateChatTest.java
java -cp "$out" dev.esscodes.ParserTest
java -cp "$out" dev.packtoggles.PrivateChatTest
java -cp "$out" dev.packtoggles.AlertsTest
