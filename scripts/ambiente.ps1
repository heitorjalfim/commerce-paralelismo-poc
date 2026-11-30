# Funcoes compartilhadas pelos scripts. Uso: . "$PSScriptRoot\ambiente.ps1"

$script:Raiz = Split-Path -Parent $PSScriptRoot

# Garante um JAVA_HOME valido (somente para este processo). Se o atual nao existe, procura um JDK >= 17.
function Initialize-Java {
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) { return }
    $candidatos = Get-ChildItem 'C:\Program Files\Java', 'C:\Program Files\Eclipse Adoptium', 'C:\Program Files\Microsoft' -Directory -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -match '(\d+)' -and [int]$Matches[1] -ge 17 -and (Test-Path (Join-Path $_.FullName 'bin\java.exe')) } |
        Sort-Object Name -Descending
    if (-not $candidatos) { throw 'Nenhum JDK 17+ encontrado. Instale o JDK 17 ou superior e defina JAVA_HOME.' }
    $env:JAVA_HOME = $candidatos[0].FullName
    Write-Host "JAVA_HOME ajustado para esta execucao: $env:JAVA_HOME"
}

# Devolve a porta preferida se estiver livre; senao a proxima livre. (Em algumas maquinas a 8080 ja e usada por outro programa.)
function Get-PortaLivre([int]$Preferida) {
    foreach ($porta in $Preferida..($Preferida + 50)) {
        $emUso = Get-NetTCPConnection -State Listen -LocalPort $porta -ErrorAction SilentlyContinue
        if (-not $emUso) { return $porta }
    }
    throw "Nenhuma porta livre a partir de $Preferida"
}

function Wait-Url([string]$Url, [int]$TimeoutSeconds = 120) {
    $limite = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $limite) {
        try { Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 3 | Out-Null; return } catch { Start-Sleep -Milliseconds 700 }
    }
    throw "Tempo esgotado aguardando $Url"
}
