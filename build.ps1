param([string]$Sdk=$env:ANDROID_HOME,[string]$BuildTools="build-tools\35.0.0",[string]$Platform="platforms\android-35",[string]$KeyStore="saathi.p12")
$ErrorActionPreference="Stop"
$bt=Join-Path $Sdk $BuildTools
$jar=Join-Path $Sdk "$Platform\android.jar"
Set-Location $PSScriptRoot
function Confirm-Exit { if ($LASTEXITCODE -ne 0) { throw "Tool failed $LASTEXITCODE" } }
$dir="build-"+[System.Guid]::NewGuid().ToString("N").Substring(0,8)
New-Item -ItemType Directory "$dir/classes","$dir/dex" | Out-Null
& "$bt\aapt2.exe" compile --dir res -o "$dir/res.zip"
Confirm-Exit
& "$bt\aapt2.exe" link -I $jar --manifest AndroidManifest.xml -o "$dir/raw.apk" --java $dir "$dir/res.zip"
Confirm-Exit
$files=(Get-ChildItem src,$dir -Recurse -Filter *.java).FullName
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -bootclasspath "$jar;$bt\core-lambda-stubs.jar" -cp "vendor/*" -d "$dir/classes" $files
Confirm-Exit
jar cf "$dir/code.jar" -C "$dir/classes" .
Confirm-Exit
java -cp "$bt\lib\d8.jar" com.android.tools.r8.D8 --release --lib $jar --min-api 26 --output "$dir/dex" "$dir/code.jar" vendor/tensorflow-lite.jar vendor/tensorflow-lite-api.jar
Confirm-Exit
jar uf "$dir/raw.apk" -C "$dir/dex" classes.dex -C vendor lib -C . assets
Confirm-Exit
& "$bt\zipalign.exe" -f 4 "$dir/raw.apk" "$dir/aligned.apk"
Confirm-Exit
if(!$env:SAATHI_PASS){throw "Set SAATHI_PASS to your private signing password"}
if(!(Test-Path $KeyStore)){
 keytool -genkeypair -keystore $KeyStore -alias saathi -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Saathi Local" -storepass:env SAATHI_PASS
 Confirm-Exit
}
java -jar "$bt\lib\apksigner.jar" sign --ks $KeyStore --ks-pass env:SAATHI_PASS --out Saathi.apk "$dir/aligned.apk"
Confirm-Exit
java -jar "$bt\lib\apksigner.jar" verify --verbose Saathi.apk
Confirm-Exit
Get-Item Saathi.apk | Select-Object Name,Length
