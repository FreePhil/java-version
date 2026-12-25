#!/bin/sh
set -eu
cd "$(dirname "$0")"
JAVA_HOME=$(/usr/libexec/java_home -F -v 25)
JAVA17_HOME=$(/usr/libexec/java_home -F -v 17)
JAVA21_HOME=$(/usr/libexec/java_home -F -v 21)
if JAVA20_HOME=$(/usr/libexec/java_home -F -v 20 2>/dev/null); then export JAVA20_HOME; fi
export JAVA_HOME JAVA17_HOME JAVA21_HOME
exec ./gradlew "$@" test
