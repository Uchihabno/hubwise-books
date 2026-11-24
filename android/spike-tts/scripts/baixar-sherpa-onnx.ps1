# Baixa o AAR do sherpa-onnx v1.13.8 (ultima versao 1.x, com espeak-ng) para app\libs\
# e confere tamanho e SHA-256. Pode ser rodado varias vezes: se o arquivo ja existir
# e estiver correto, nada e baixado.
#
# Uso (a partir da raiz do repositorio):
#   powershell -ExecutionPolicy Bypass -File android\spike-tts\scripts\baixar-sherpa-onnx.ps1

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$Versao  = '1.13.8'
$Nome    = "sherpa-onnx-$Versao.aar"
$Url     = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v$Versao/$Nome"
$Tamanho = 50129134
$Sha256  = '633c24321e06b1fe79feafa03ea16cbc0f8a286641e2da3559bac91bdb13bd96'

$Projeto = Split-Path -Parent $PSScriptRoot
$Destino = Join-Path $Projeto 'app\libs'
$Arquivo = Join-Path $Destino $Nome
$Parcial = "$Arquivo.part"

function Falhar([string]$Mensagem) {
    Write-Host "ERRO: $Mensagem" -ForegroundColor Red
    exit 1
}

function Test-ArquivoCorreto([string]$Caminho) {
    if (-not (Test-Path $Caminho)) { return $false }
    if ((Get-Item $Caminho).Length -ne $Tamanho) { return $false }
    $hash = (Get-FileHash -Path $Caminho -Algorithm SHA256).Hash.ToLowerInvariant()
    return ($hash -eq $Sha256)
}

New-Item -ItemType Directory -Force -Path $Destino | Out-Null

if (Test-Path $Arquivo) {
    if (Test-ArquivoCorreto $Arquivo) {
        Write-Host "OK: $Nome ja existe e o SHA-256 confere. Nada a baixar."
        Write-Host "    $Arquivo"
        exit 0
    }
    Write-Host "AVISO: $Nome existe, mas o tamanho ou o SHA-256 nao conferem. Baixando de novo."
    Remove-Item $Arquivo -Force
}

if (Test-Path $Parcial) { Remove-Item $Parcial -Force }

Write-Host "Baixando $Url"
Write-Host "(cerca de 48 MB; pode levar alguns minutos)"
try {
    Invoke-WebRequest -Uri $Url -OutFile $Parcial -UseBasicParsing
}
catch {
    if (Test-Path $Parcial) { Remove-Item $Parcial -Force }
    Falhar "falha de rede ao baixar ${Nome}: $($_.Exception.Message)"
}

$tamanhoBaixado = (Get-Item $Parcial).Length
if ($tamanhoBaixado -ne $Tamanho) {
    Remove-Item $Parcial -Force
    Falhar "tamanho inesperado: $tamanhoBaixado bytes (esperado $Tamanho). Arquivo apagado."
}

$hashBaixado = (Get-FileHash -Path $Parcial -Algorithm SHA256).Hash.ToLowerInvariant()
if ($hashBaixado -ne $Sha256) {
    Remove-Item $Parcial -Force
    Falhar "SHA-256 nao confere: $hashBaixado (esperado $Sha256). Arquivo apagado."
}

Move-Item -Path $Parcial -Destination $Arquivo
Write-Host "OK: $Nome salvo e conferido (SHA-256 $Sha256)."
Write-Host "    $Arquivo"
