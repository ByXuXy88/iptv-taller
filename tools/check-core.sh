#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p .build/core-tests
javac -encoding UTF-8 -d .build/core-tests \
  app/src/main/java/es/xuxym/iptvtaller/Core.java \
  app/src/main/java/es/xuxym/iptvtaller/Presets.java \
  test/CoreSelfTest.java
java -cp .build/core-tests es.xuxym.iptvtaller.CoreSelfTest
