param(
    [Parameter(Mandatory=$true)][string]$JavaHome,
    [Parameter(Mandatory=$true)][string]$BuildTools,
    [Parameter(Mandatory=$true)][string]$AndroidJar,
    [string]$OutputApk = "$PSScriptRoot/out/拾光相册-0.3.1.apk"
)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
function Run-Tool($program, [string[]]$arguments) {
    & $program @arguments
    if ($LASTEXITCODE -ne 0) { throw "$program failed ($LASTEXITCODE)" }
}
foreach ($file in @("$JavaHome/bin/javac.exe", "$BuildTools/aapt2.exe", $AndroidJar)) {
    if (!(Test-Path -LiteralPath $file)) { throw "Missing tool: $file" }
}
if (Test-Path -LiteralPath $OutputApk) { throw 'Output already exists. Choose a new versioned filename.' }
New-Item -ItemType Directory -Force build/classes,build/dex,build/res,signing | Out-Null
New-Item -ItemType Directory -Force (Split-Path -Parent $OutputApk) | Out-Null
$sources = @(Get-ChildItem src -Filter *.java -Recurse | Select-Object -ExpandProperty FullName)
Run-Tool "$JavaHome/bin/javac.exe" (@('-encoding','UTF-8','--release','8','-cp',$AndroidJar,'-d','build/classes') + $sources)
$classes = @(Get-ChildItem build/classes -Filter *.class -Recurse | Select-Object -ExpandProperty FullName)
Run-Tool "$JavaHome/bin/java.exe" (@('-cp',"$BuildTools/lib/d8.jar",'com.android.tools.r8.D8','--lib',$AndroidJar,'--min-api','30','--output','build/dex') + $classes)
Run-Tool "$BuildTools/aapt2.exe" @('compile','--dir','res','-o','build/res.zip')
Run-Tool "$BuildTools/aapt2.exe" @('link','-I',$AndroidJar,'--manifest','AndroidManifest.xml','-o','build/unsigned.apk','build/res.zip')
Push-Location build/dex
try { Run-Tool "$JavaHome/bin/jar.exe" @('uf','../unsigned.apk','classes.dex') } finally { Pop-Location }
Run-Tool "$BuildTools/zipalign.exe" @('-f','4','build/unsigned.apk','build/aligned.apk')
if (!(Test-Path signing/private.p12)) {
    $signingSecret = [Guid]::NewGuid().ToString('N') + [Guid]::NewGuid().ToString('N')
    Set-Content -LiteralPath signing/password.txt -Value $signingSecret -NoNewline
    Run-Tool "$JavaHome/bin/keytool.exe" @('-genkeypair','-storetype','PKCS12','-keystore','signing/private.p12','-storepass:file','signing/password.txt','-alias','shiguang','-keyalg','RSA','-keysize','2048','-validity','10000','-dname','CN=Shiguang Personal Album')
}
Run-Tool "$JavaHome/bin/java.exe" @('-jar',"$BuildTools/lib/apksigner.jar",'sign','--ks','signing/private.p12','--ks-pass','file:signing/password.txt','--out',$OutputApk,'build/aligned.apk')
Run-Tool "$JavaHome/bin/java.exe" @('-jar',"$BuildTools/lib/apksigner.jar",'verify','--verbose',$OutputApk)
Run-Tool "$BuildTools/aapt2.exe" @('dump','badging',$OutputApk)
Get-FileHash -Algorithm SHA256 -LiteralPath $OutputApk
