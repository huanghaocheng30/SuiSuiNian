$ErrorActionPreference = 'Stop'
Set-Location "$PSScriptRoot/.."
New-Item -Force -ItemType Directory .test | Out-Null
if (!(Test-Path .test/json.jar)) {
    Invoke-WebRequest https://repo.maven.apache.org/maven2/org/json/json/20250517/json-20250517.jar -OutFile .test/json.jar
}
$src='app/src/main/java/org/suisuinian/birthday'
if ((Get-FileHash .test/json.jar -Algorithm SHA256).Hash -ne '3EA61B2A06E31EDF1C91134FE9106B0EBB16628BE169F3DB75BC7A2B06B45796') {
    throw 'Unexpected org.json JAR checksum'
}
$cp=@('app/libs/lunar-1.8.2.jar','.test/json.jar','.test') -join [IO.Path]::PathSeparator
& "$env:JAVA_HOME/bin/javac" -encoding UTF-8 -cp $cp -d .test "$src/Birthdays.java" "$src/Book.java" tests/Checks.java
if ($LASTEXITCODE) { throw 'compile error' }
& "$env:JAVA_HOME/bin/java" -cp $cp org.suisuinian.birthday.Checks
if ($LASTEXITCODE) { throw 'check failed' }
