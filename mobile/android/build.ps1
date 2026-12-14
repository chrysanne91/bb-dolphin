param([switch]$SkipChecks)
$ErrorActionPreference = 'Stop'
$projectDirectory = $PSScriptRoot
$toolchainDirectory = Join-Path $projectDirectory '.toolchain'
$jdkDirectory = Get-ChildItem (Join-Path $toolchainDirectory 'java') -Directory | Select-Object -First 1
if ($jdkDirectory) { $env:JAVA_HOME = $jdkDirectory.FullName }
if (-not $env:JAVA_HOME) { throw 'Cần JDK 17 trở lên hoặc bộ JDK local trong .toolchain/java.' }
$env:ANDROID_HOME = Join-Path $toolchainDirectory 'sdk'
$env:GRADLE_USER_HOME = Join-Path $toolchainDirectory 'gradle-cache'
$gradleExecutable = Join-Path $toolchainDirectory 'gradle/gradle-8.14.3/bin/gradle.bat'
if (-not (Test-Path -LiteralPath $gradleExecutable)) { throw 'Thiếu Gradle 8.14.3 trong .toolchain/gradle.' }
$keyFile = Join-Path $toolchainDirectory 'bb-dolphin-release.jks'
$signingFile = Join-Path $toolchainDirectory 'signing.properties'
if (-not (Test-Path -LiteralPath $keyFile)) {
    if (Test-Path -LiteralPath $signingFile) { throw 'Có cấu hình ký nhưng thiếu keystore. Khôi phục khóa trước khi build.' }
    $keyPassword = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
    $env:BB_DOLPHIN_KEYPASS = $keyPassword
    try {
        & (Join-Path $env:JAVA_HOME 'bin/keytool.exe') -genkeypair -keystore $keyFile -storetype PKCS12 -alias bb-dolphin -keyalg RSA -keysize 3072 -validity 10000 -storepass:env BB_DOLPHIN_KEYPASS -keypass:env BB_DOLPHIN_KEYPASS -dname 'CN=BB Dolphin Offline,O=BB Dolphin,C=VN' -noprompt
        if ($LASTEXITCODE -ne 0) { throw 'Không tạo được khóa ký APK.' }
        @("storePassword=$keyPassword", "keyPassword=$keyPassword") | Set-Content -LiteralPath $signingFile -Encoding ascii
    } finally { Remove-Item Env:\BB_DOLPHIN_KEYPASS -ErrorAction SilentlyContinue; $keyPassword = $null }
}
if (-not (Test-Path -LiteralPath $signingFile)) { throw 'Thiếu cấu hình ký. Không tạo khóa mới đè lên khóa cũ.' }
$tasks = @(':app:assembleRelease')
if (-not $SkipChecks) { $tasks += ':app:testReleaseUnitTest', ':app:lintRelease' }
& $gradleExecutable -p $projectDirectory @tasks --no-daemon --no-watch-fs --max-workers=1 --console=plain
if ($LASTEXITCODE -ne 0) { throw 'Build APK không thành công; xem lỗi Gradle phía trên.' }
$outputDirectory = Join-Path $projectDirectory '../../output/apk'
New-Item -ItemType Directory -Force $outputDirectory | Out-Null
$destination = Join-Path $outputDirectory 'BB-Dolphin-1.6.19.apk'
Copy-Item -LiteralPath (Join-Path $projectDirectory 'app/build/outputs/apk/release/app-release.apk') -Destination $destination -Force
Get-FileHash -LiteralPath $destination -Algorithm SHA256
