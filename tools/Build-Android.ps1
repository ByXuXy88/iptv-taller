param(
 [string]$JdkRoot=$env:JAVA_HOME,
 [string]$SdkRoot=$env:ANDROID_HOME,
 [switch]$Check,
 [switch]$Release,
 [switch]$Offline
)
$ErrorActionPreference='Stop'
$tallerRoot=Split-Path $PSScriptRoot -Parent
if(-not $JdkRoot -or -not (Test-Path (Join-Path $JdkRoot 'bin/java.exe'))){throw 'Indica un JDK 17 con -JdkRoot o JAVA_HOME.'}
if(-not $SdkRoot -or -not (Test-Path $SdkRoot)){throw 'Indica el SDK con -SdkRoot o ANDROID_HOME.'}
$env:JAVA_HOME=(Resolve-Path $JdkRoot).Path
$env:ANDROID_HOME=(Resolve-Path $SdkRoot).Path
Push-Location $tallerRoot
try {
 if($Check){
  New-Item -ItemType Directory -Path .build/core-tests -Force | Out-Null
  & (Join-Path $env:JAVA_HOME 'bin/javac.exe') -encoding UTF-8 -d .build/core-tests app/src/main/java/es/xuxym/iptvtaller/Core.java app/src/main/java/es/xuxym/iptvtaller/Streaming.java app/src/main/java/es/xuxym/iptvtaller/Network.java app/src/main/java/es/xuxym/iptvtaller/Presets.java test/CoreSelfTest.java test/StreamingSelfTest.java test/NetworkSelfTest.java test/GuideSelfTest.java
  if($LASTEXITCODE -ne 0){throw 'No se pudieron compilar las comprobaciones.'}
  & (Join-Path $env:JAVA_HOME 'bin/java.exe') -cp .build/core-tests es.xuxym.iptvtaller.CoreSelfTest
  if($LASTEXITCODE -ne 0){throw 'Las comprobaciones no pasaron.'}
  & (Join-Path $env:JAVA_HOME 'bin/java.exe') -Xmx96m -cp .build/core-tests es.xuxym.iptvtaller.StreamingSelfTest --scale
  if($LASTEXITCODE -ne 0){throw 'La prueba de escala no pasó.'}
  & (Join-Path $env:JAVA_HOME 'bin/java.exe') -cp .build/core-tests es.xuxym.iptvtaller.NetworkSelfTest
  if($LASTEXITCODE -ne 0){throw 'Las pruebas de red no pasaron.'}
  & (Join-Path $env:JAVA_HOME 'bin/java.exe') -Xmx96m -cp .build/core-tests es.xuxym.iptvtaller.GuideSelfTest
  if($LASTEXITCODE -ne 0){throw 'Las pruebas XMLTV no pasaron.'}
 }
 $tallerArgs=@('--no-daemon')
 if($Offline){$tallerArgs+='--offline'}
 if($Release){$tallerArgs+=@('assembleRelease','lintVitalRelease')}else{$tallerArgs+=@('assembleDebug','lintDebug')}
 & ./gradlew.bat @tallerArgs
 if($LASTEXITCODE -ne 0){throw 'La compilación no terminó correctamente.'}
}finally{Pop-Location}
