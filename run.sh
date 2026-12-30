#!/bin/zsh
set -e

cd "$(dirname "$0")"

JAVA_BIN="/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin"
if [ -x "$JAVA_BIN/javac" ]; then
    JAVAC="$JAVA_BIN/javac"
    JAVA="$JAVA_BIN/java"
else
    JAVAC="javac"
    JAVA="java"
fi

pkill -f "server.Server" 2>/dev/null || true

rm -rf bin
mkdir -p bin
"$JAVAC" -d bin $(find src -name '*.java')

"$JAVA" -cp bin server.Server &
SERVER_PID=$!
trap 'kill $SERVER_PID 2>/dev/null || true' EXIT

sleep 0.5
"$JAVA" -cp bin client.Client
