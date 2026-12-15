#!/bin/sh

APP_NAME="Gradle"
APP_BASE_NAME=`basename "$0"`
APP_HOME=$(cd "$(dirname "$0")" && pwd)

warn () {
    echo "$*"
} >&2

die () {
    echo
    echo "$*"
    echo
    exit 1
} >&2

if [ -z "$JAVA_HOME" ]; then
    javaExecutable="java"
else
    javaExecutable="$JAVA_HOME/bin/java"
fi

if [ ! -x "$javaExecutable" ]; then
    die "JAVA_HOME is not set or is invalid: $JAVA_HOME"
fi

CLASSPATH=$APP_HOME/gradle/wrapper/*
exec "$javaExecutable" -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
