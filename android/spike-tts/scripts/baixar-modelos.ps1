# Baixa, confere e extrai os 4 pacotes de voz do release "tts-models" do sherpa-onnx
# para android\spike-tts\modelos\ (pasta ignorada pelo Git). Depois e so copiar as
# pastas para o celular (Device Explorer ou adb push), como explica o README.
#
# Pode ser rodado varias vezes: um modelo ja extraido e completo nao e baixado de novo.
# Total aproximado: 590 MB de download.
#
# Uso (a partir da raiz do repositorio):
#   powershell -ExecutionPolicy Bypass -File android\spike-tts\scripts\baixar-modelos.ps1
#   powershell -ExecutionPolicy Bypass -File android\spike-tts\scripts\baixar-modelos.ps1 -Modelo piper-faber
#
# Valores aceitos em -Modelo: todos, piper-faber, piper-cadu, kokoro, kokoro-int8

param(
    [ValidateSet('todos', 'piper-faber', 'piper-cadu', 'kokoro', 'kokoro-int8')]
    [string]$Modelo = 'todos'
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$UrlBase = 'https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models'
$Espeak  = @('espeak-ng-data/phontab', 'espeak-ng-data/phonindex', 'espeak-ng-data/phondata', 'espeak-ng-data/intonations')

# Nomes, tamanhos e SHA-256 conferidos na API do release (ver design.md, secao 3.5).
$Catalogo = @(
    @{ Id = 'piper-faber'; Pacote = 'vits-piper-pt_BR-faber-medium'; Pasta = 'piper-faber'
       Tamanho = 67183065; Sha256 = '7add3f923ad6bc25ca8a192805fd1a64d1b3893e4611c4a9719545a825039a83'
       Arquivos = @('pt_BR-faber-medium.onnx', 'tokens.txt') + $Espeak },
    @{ Id = 'piper-cadu'; Pacote = 'vits-piper-pt_BR-cadu-medium'; Pasta = 'piper-cadu'
       Tamanho = 67207562; Sha256 = 'aba78157d4b89acc17ddef15a70f4b2474f4c189d4de6035002ac7fec9d5d303'
       Arquivos = @('pt_BR-cadu-medium.onnx', 'tokens.txt') + $Espeak },
    @{ Id = 'kokoro'; Pacote = 'kokoro-multi-lang-v1_0'; Pasta = 'kokoro-multi-lang-v1_0'
       Tamanho = 349886476; Sha256 = '60703707bc05ccd48d60e1eb723f38b07d6e474795a0b6a588d7220400e0f7a4'
       Arquivos = @('model.onnx', 'voices.bin', 'tokens.txt') + $Espeak },
    @{ Id = 'kokoro-int8'; Pacote = 'kokoro-int8-multi-lang-v1_0'; Pasta = 'kokoro-int8-multi-lang-v1_0'
       Tamanho = 132353410; Sha256 = '72c347230107ef8a31098ec4d468a605244beef5f1ed00db97efa13518800653'
       Arquivos = @('model.int8.onnx', 'voices.bin', 'tokens.txt') + $Espeak }
)

$Projeto   = Split-Path -Parent $PSScriptRoot
$Raiz      = Join-Path $Projeto 'modelos'
$Downloads = Join-Path $Raiz '_downloads'
$Extraindo = Join-Path $Raiz '_extraindo'

# Usa o tar do Windows (bsdtar), que entende caminhos C:\ e arquivos .tar.bz2.
$Tar = Join-Path $env:SystemRoot 'System32\tar.exe'
if (-not (Test-Path $Tar)) { $Tar = 'tar' }

function Falhar([string]$Mensagem) {
    Write-Host "ERRO: $Mensagem" -ForegroundColor Red
    exit 1
}

function Get-Faltantes([string]$Pasta, [string[]]$Arquivos) {
    $faltam = @()
    foreach ($a in $Arquivos) {
        if (-not (Test-Path -PathType Leaf (Join-Path $Pasta $a))) { $faltam += $a }
    }
    return ,$faltam
}

function Get-TamanhoMb([string]$Pasta) {
    $soma = (Get-ChildItem -Path $Pasta -Recurse -File | Measure-Object -Property Length -Sum).Sum
    return [math]::Round($soma / 1MB, 1)
}

function Test-PacoteCorreto([string]$Caminho, [long]$Tamanho, [string]$Sha256) {
    if (-not (Test-Path $Caminho)) { return $false }
    if ((Get-Item $Caminho).Length -ne $Tamanho) { return $false }
    $hash = (Get-FileHash -Path $Caminho -Algorithm SHA256).Hash.ToLowerInvariant()
    return ($hash -eq $Sha256)
}

function Get-Pacote($m) {
    $arquivo = Join-Path $Downloads "$($m.Pacote).tar.bz2"
    if (Test-PacoteCorreto $arquivo $m.Tamanho $m.Sha256) {
        Write-Host "  Pacote ja baixado e conferido."
        return $arquivo
    }
    $parcial = "$arquivo.part"
    if (Test-Path $arquivo) { Remove-Item $arquivo -Force }
    if (Test-Path $parcial) { Remove-Item $parcial -Force }

    $url = "$UrlBase/$($m.Pacote).tar.bz2"
    $mb = [math]::Round($m.Tamanho / 1MB, 1)
    Write-Host "  Baixando $url ($mb MB)"
    try {
        Invoke-WebRequest -Uri $url -OutFile $parcial -UseBasicParsing
    }
    catch {
        if (Test-Path $parcial) { Remove-Item $parcial -Force }
        Falhar "falha de rede ao baixar $($m.Pacote): $($_.Exception.Message)"
    }
    $tamanho = (Get-Item $parcial).Length
    if ($tamanho -ne $m.Tamanho) {
        Remove-Item $parcial -Force
        Falhar "$($m.Pacote): tamanho $tamanho bytes, esperado $($m.Tamanho). Arquivo apagado."
    }
    $hash = (Get-FileHash -Path $parcial -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($hash -ne $m.Sha256) {
        Remove-Item $parcial -Force
        Falhar "$($m.Pacote): SHA-256 nao confere. Arquivo apagado."
    }
    Move-Item -Path $parcial -Destination $arquivo
    Write-Host "  Download conferido (tamanho e SHA-256)."
    return $arquivo
}

$selecionados = if ($Modelo -eq 'todos') { $Catalogo } else { @($Catalogo | Where-Object { $_.Id -eq $Modelo }) }

New-Item -ItemType Directory -Force -Path $Downloads | Out-Null
$resumo = @()

foreach ($m in $selecionados) {
    Write-Host ""
    Write-Host "== $($m.Id) ($($m.Pacote))"
    $pasta = Join-Path $Raiz $m.Pasta

    if ((Test-Path $pasta) -and ((Get-Faltantes $pasta $m.Arquivos).Count -eq 0)) {
        Write-Host "  OK: ja extraido e completo. Nada a fazer."
        $resumo += [pscustomobject]@{ Voz = $m.Id; Pasta = $m.Pasta; MB = (Get-TamanhoMb $pasta) }
        continue
    }

    $pacote = Get-Pacote $m

    Write-Host "  Extraindo..."
    if (Test-Path $Extraindo) { Remove-Item $Extraindo -Recurse -Force }
    New-Item -ItemType Directory -Force -Path $Extraindo | Out-Null
    & $Tar -xf $pacote -C $Extraindo
    if ($LASTEXITCODE -ne 0) { Falhar "tar falhou ao extrair $pacote (codigo $LASTEXITCODE)." }

    $extraida = Join-Path $Extraindo $m.Pacote
    if (-not (Test-Path $extraida)) { Falhar "a pasta $($m.Pacote) nao apareceu depois da extracao." }

    if (Test-Path $pasta) { Remove-Item $pasta -Recurse -Force }
    Move-Item -Path $extraida -Destination $pasta
    Remove-Item $Extraindo -Recurse -Force

    $faltam = Get-Faltantes $pasta $m.Arquivos
    if ($faltam.Count -gt 0) { Falhar "$($m.Id): faltam arquivos depois da extracao: $($faltam -join ', ')" }

    $mbPasta = Get-TamanhoMb $pasta
    Write-Host "  OK: extraido em $pasta ($mbPasta MB)."
    $resumo += [pscustomobject]@{ Voz = $m.Id; Pasta = $m.Pasta; MB = $mbPasta }
}

Write-Host ""
Write-Host "Tamanho de cada modelo (anote no RESULTADOS.md):"
$resumo | Format-Table -AutoSize | Out-String | Write-Host
Write-Host "Modelos prontos em: $Raiz"
Write-Host "Os pacotes .tar.bz2 ficam em $Downloads e podem ser apagados para liberar espaco."
