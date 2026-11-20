$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Speech
$root = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$source = Join-Path $root 'resources/lessons/a1-welcome-card.json'
$lesson = Get-Content -LiteralPath $source -Raw -Encoding UTF8 | ConvertFrom-Json
$directory = Join-Path $root 'public/pilot-audio'
New-Item -ItemType Directory -Force $directory | Out-Null
$lines = @($lesson.dialogue | ForEach-Object {$_.text})
$lines += @($lesson.steps | ForEach-Object {if($_.audio){$_.audio};if($_.question){$_.question}})
$lines += @('card','name','orange','green',"I'm Mai.","I'm Leo.",'I am Mai.','I am Leo.','My name is Mai.','My name is Leo.')
foreach($colour in @('orange','green')) { $lines += "My card is $colour.","It's $colour.","It is $colour." }
$lines = @($lines | Sort-Object -Unique)
$engine = New-Object System.Speech.Synthesis.SpeechSynthesizer
$format = New-Object System.Speech.AudioFormat.SpeechAudioFormatInfo(16000,[System.Speech.AudioFormat.AudioBitsPerSample]::Eight,[System.Speech.AudioFormat.AudioChannel]::Mono)
$clips = [ordered]@{}
try {
    $engine.Rate = -1
    foreach($line in $lines) {
        $hash = [Convert]::ToHexString([Security.Cryptography.SHA256]::HashData([Text.Encoding]::UTF8.GetBytes($line))).ToLowerInvariant()
        $file = $hash+'.wav';$destination = Join-Path $directory $file
        # Giữ chính xác câu trong JSON, cùng SHA-256 mà AudioCoach dùng khi phát.
        if(!(Test-Path -LiteralPath $destination)) {
            $engine.SelectVoice($(if($line -match 'Leo|green'){'Microsoft David Desktop'}else{'Microsoft Zira Desktop'}))
            $engine.SetOutputToWaveFile($destination,$format);$engine.Speak($line);$engine.SetOutputToNull()
        }
        $clips[$line] = $file
    }
} finally {$engine.Dispose()}
$lesson | Add-Member -NotePropertyName clips -NotePropertyValue $clips -Force
$json = $lesson | ConvertTo-Json -Depth 30
[IO.File]::WriteAllText($source,$json+"`n",[Text.UTF8Encoding]::new($false))
'Pilot samples: '+$clips.Count
'Total size: {0:N1} KB' -f ((Get-ChildItem -LiteralPath $directory -File | Measure-Object Length -Sum).Sum/1KB)
