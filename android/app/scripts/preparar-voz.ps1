# Baixa a voz Piper faber e coloca em android\app\voz-embutida (fora do Git),
# de onde o Gradle empacota no APK. Uso, na raiz do repositório:
#   powershell -ExecutionPolicy Bypass -File android\app\scripts\preparar-voz.ps1
# Se você já tem a voz do spike, copiar também serve:
#   android\spike-tts\modelos\piper-faber  →  android\app\voz-embutida\vozes\piper-faber
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$app = Split-Path -Parent $PSScriptRoot
$dest = Join-Path $app 'voz-embutida\vozes\piper-faber'
$pkg = 'vits-piper-pt_BR-faber-medium'
$url = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/$pkg.tar.bz2"
$sha = '7ADD3F923AD6BC25CA8A192805FD1A64D1B3893E4611C4A9719545A825039A83'
if ((Test-Path (Join-Path $dest 'pt_BR-faber-medium.onnx')) -and (Test-Path (Join-Path $dest 'espeak-ng-data\phontab'))) { Write-Host "Voz já preparada em $dest"; exit 0 }
$tmp = Join-Path ([IO.Path]::GetTempPath()) ("voz-" + [guid]::NewGuid())
New-Item -ItemType Directory $tmp | Out-Null
try {
  $file = Join-Path $tmp 'voz.tar.bz2'
  Write-Host "Baixando $url"
  Invoke-WebRequest -Uri $url -OutFile $file
  if ((Get-FileHash $file -Algorithm SHA256).Hash -ne $sha) { throw 'SHA-256 não confere: download corrompido.' }
  tar -xjf $file -C $tmp
  New-Item -ItemType Directory -Force $dest | Out-Null
  Copy-Item (Join-Path $tmp "$pkg\pt_BR-faber-medium.onnx"), (Join-Path $tmp "$pkg\tokens.txt") $dest
  Copy-Item (Join-Path $tmp "$pkg\espeak-ng-data") $dest -Recurse
  Write-Host "Voz pronta em $dest"
} finally { Remove-Item $tmp -Recurse -Force }
