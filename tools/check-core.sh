#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p .build/core-tests
javac -encoding UTF-8 -d .build/core-tests \
  app/src/main/java/es/xuxym/iptvtaller/Core.java \
  app/src/main/java/es/xuxym/iptvtaller/Streaming.java \
  app/src/main/java/es/xuxym/iptvtaller/Network.java \
  app/src/main/java/es/xuxym/iptvtaller/Presets.java \
  test/CoreSelfTest.java test/StreamingSelfTest.java test/NetworkSelfTest.java test/GuideSelfTest.java
java -cp .build/core-tests es.xuxym.iptvtaller.CoreSelfTest
java -Xmx96m -cp .build/core-tests es.xuxym.iptvtaller.StreamingSelfTest --scale
java -cp .build/core-tests es.xuxym.iptvtaller.NetworkSelfTest
java -Xmx96m -cp .build/core-tests es.xuxym.iptvtaller.GuideSelfTest
