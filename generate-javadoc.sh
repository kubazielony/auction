#!/bin/zsh
set -e

cd "$(dirname "$0")"

if [ -x "/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin/javadoc" ]; then
    JAVADOC="/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin/javadoc"
elif [ -x "/opt/homebrew/opt/openjdk@21/bin/javadoc" ]; then
    JAVADOC="/opt/homebrew/opt/openjdk@21/bin/javadoc"
else
    JAVADOC="javadoc"
fi

rm -rf docs
mkdir -p docs
"$JAVADOC" -d docs -encoding UTF-8 -charset UTF-8 -docencoding UTF-8 -Xdoclint:all,-missing -sourcepath src -subpackages model:server:client
echo "Dokumentacja Javadoc wygenerowana w folderze: docs/index.html"
