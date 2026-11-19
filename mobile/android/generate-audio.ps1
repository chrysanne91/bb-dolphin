$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Speech
$assetDirectory = Join-Path $PSScriptRoot 'app/src/main/assets'
$audioDirectory = Join-Path $assetDirectory 'audio'
New-Item -ItemType Directory -Force $audioDirectory | Out-Null
$books = Get-Content -LiteralPath (Join-Path $assetDirectory 'lessons.json') -Raw -Encoding UTF8 | ConvertFrom-Json
$roadmap = Get-Content -LiteralPath (Join-Path $PSScriptRoot '../../resources/roadmap.json') -Raw -Encoding UTF8 | ConvertFrom-Json -AsHashtable
$engine = New-Object System.Speech.Synthesis.SpeechSynthesizer
$engine.SelectVoice('Microsoft Zira Desktop')
$format = New-Object System.Speech.AudioFormat.SpeechAudioFormatInfo(16000, [System.Speech.AudioFormat.AudioBitsPerSample]::Eight, [System.Speech.AudioFormat.AudioChannel]::Mono)
$count = 0
try {
    $lines = @($books | ForEach-Object { $_.sentences | ForEach-Object { $_.en } })
    foreach ($chapter in $roadmap) {
        foreach ($topic in $chapter.topics.Values) {
            foreach ($example in $topic[2]) { $lines += $example[0] }
        }
    }
    foreach ($line in $lines) {
            $bytes = [Text.Encoding]::UTF8.GetBytes($line)
            $hash = [Convert]::ToHexString([Security.Cryptography.SHA256]::HashData($bytes)).ToLowerInvariant()
            $destination = Join-Path $audioDirectory ($hash + '.wav')
            if (-not (Test-Path -LiteralPath $destination)) {
                $engine.SetOutputToWaveFile($destination, $format)
                $engine.Speak($line)
                $engine.SetOutputToNull()
            }
            $count++
            if ($count % 50 -eq 0) { Write-Output "Prepared $count offline audio samples" }
    }
} finally { $engine.Dispose() }
Write-Output "Offline audio ready: $count entries"
