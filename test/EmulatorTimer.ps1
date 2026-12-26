# Smoke test for a disposable Android 11 emulator at 960x480, 240 dpi, English.
# Use only with a fresh install. Leaves the app with no running timer.
param([string]$Serial="emulator-5582", [string]$Adb="adb.exe")
$ErrorActionPreference = "Stop"
if ($Serial -notmatch '^emulator-[0-9]+$') { throw 'Emulator only' }
function Invoke-EmulatorShell {
    & $Adb -s $Serial shell @args
    if ($LASTEXITCODE -ne 0) { throw 'ADB command failed' }
}
function Read-SaathiUi {
    Invoke-EmulatorShell uiautomator dump /data/local/tmp/saathi-test.xml | Out-Null
    return (Invoke-EmulatorShell cat /data/local/tmp/saathi-test.xml) -join ""
}
function Send-CommandText([string]$Words) {
    Invoke-EmulatorShell input tap 145 410
    Invoke-EmulatorShell input text ($Words.Replace(' ','%s'))
    Invoke-EmulatorShell input keyevent 66
}
Invoke-EmulatorShell am start -W -n in.saathi.voice/.Main
Start-Sleep -Seconds 1
if ((Read-SaathiUi) -notmatch 'Tap to speak') { throw 'Expected English Saathi home screen' }
Send-CommandText "set time for 5 min"
$xml=Read-SaathiUi
if ($xml -notmatch 'Timer set for 5 minutes' -or $xml -notmatch '(05:00|04:5[0-9]) left') {
    throw 'Expected a five minute countdown'
}
$details = (Invoke-EmulatorShell dumpsys alarm) -join [Environment]::NewLine
if ($details -notmatch 'ELAPSED_WAKEUP.*in.saathi.voice|ELAPSED_REALTIME_WAKEUP.*in.saathi.voice') {
    throw 'Expected an elapsed-time wakeup'
}
Write-Output 'Five minute timer scheduled'
Invoke-EmulatorShell input tap 602 423
Start-Sleep -Milliseconds 500
Send-CommandText "timer 5 seconds"
Start-Sleep -Seconds 7
if ((Read-SaathiUi) -notmatch 'Ringing') { throw 'Short timer did not ring' }
Invoke-EmulatorShell cmd statusbar collapse
Invoke-EmulatorShell input tap 602 423
if ((Read-SaathiUi) -notmatch 'Timer stopped') { throw 'Timer did not stop' }
Write-Output 'Five second timer rang and stopped'
