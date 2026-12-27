param([int]$width=960,[string]$frames='0,44,55,92,144,190,235,305,354,397,453,488,520,570,594,650,715,762,830,870,938,1010,1100,1145')
$base="$HOME\.gradle\caches\modules-2\files-2.1"
$libs=Get-ChildItem "$base\org.lwjgl\lwjgl*\3.3.1\*\*.jar","$base\org.joml\joml\1.10.5\*\*.jar" | Where-Object Name -Match '^(lwjgl(-glfw|-opengl)?-3.3.1(-natives-windows)?|joml-1.10.5).jar$'
$cp=($libs.FullName -join ';') + ';src/main/resources;work/classes'
New-Item -Type Directory -Force work/classes,work/stills,outputs | Out-Null
$jdk="C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot\bin"
if (!(Test-Path -LiteralPath "$jdk\java.exe")) { $jdk=Join-Path $env:JAVA_HOME 'bin' }
& "$jdk\javac.exe" --release 17 -cp $cp -d work/classes src/main/java/dev/tenrings/Form.java src/main/java/dev/tenrings/Orbit.java src/main/java/dev/tenrings/Stage.java tools/Preview.java
if($LASTEXITCODE){exit 1}
& "$jdk\java.exe" -Xmx256m -cp $cp dev.tenrings.Preview $width $frames
exit $LASTEXITCODE
