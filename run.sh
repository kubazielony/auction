#!/bin/zsh
set -e

cd "$(dirname "$0")"

if [ -x "/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin/javac" ]; then
    JAVAC="/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin/javac"
    JAVA="/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin/java"
elif [ -x "/opt/homebrew/opt/openjdk@21/bin/javac" ]; then
    JAVAC="/opt/homebrew/opt/openjdk@21/bin/javac"
    JAVA="/opt/homebrew/opt/openjdk@21/bin/java"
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
