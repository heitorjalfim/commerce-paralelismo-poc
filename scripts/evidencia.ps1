# Gera a evidencia de que os modulos se comunicam de verdade: sobe os DOIS processos, faz chamadas
# reais backend -> relatorio-service e depois derruba o servico para mostrar a falha controlada (503).
# Saidas em docs\evidencias\: execucao-comunicacao.txt, backend.log e relatorio-service.log.
param([int]$Quantidade = 1000)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\ambiente.ps1"
Initialize-Java
Set-Location $Raiz
$dir = Join-Path $Raiz 'docs\evidencias'
New-Item -ItemType Directory -Force $dir | Out-Null
$saida = New-Object System.Collections.Generic.List[string]
function Registrar([string]$texto) { Write-Host $texto; $saida.Add($texto) }

Registrar "Evidencia gerada em $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss') | processadores logicos: $([Environment]::ProcessorCount) | $((Get-CimInstance Win32_OperatingSystem).Caption)"
& .\mvnw.cmd -q -DskipTests package
& .\mvnw.cmd -q -DskipTests -f relatorio-service\pom.xml package

$java = Join-Path $env:JAVA_HOME 'bin\java.exe'
$enc = '-Dfile.encoding=UTF-8', '-Dstdout.encoding=UTF-8'
$svc = Start-Process $java -ArgumentList ($enc + @('-jar', 'relatorio-service\target\relatorio-service-0.0.1-SNAPSHOT.jar')) `
    -RedirectStandardOutput "$dir\relatorio-service.log" -RedirectStandardError "$dir\relatorio-service.err.log" -PassThru -WindowStyle Hidden
$api = $null
try {
    Wait-Url 'http://localhost:8081/relatorios/saude'
    # A porta do backend e escolhida depois de o servico subir, para nunca colidir com a 8081.
    $portaApi = Get-PortaLivre 8080
    $base = "http://localhost:$portaApi"
    Registrar "backend na porta $portaApi; relatorio-service na porta 8081"
    $api = Start-Process $java -ArgumentList ($enc + @('-jar', 'target\commerce-0.0.1-SNAPSHOT.jar', '--spring.profiles.active=demo',
            "--app.demo.quantidade=$Quantidade", "--server.port=$portaApi")) `
        -RedirectStandardOutput "$dir\backend.log" -RedirectStandardError "$dir\backend.err.log" -PassThru -WindowStyle Hidden
    Wait-Url "$base/produtos"
    # O catalogo demo e carregado logo depois de o servidor subir; espera terminar para a evidencia ficar completa.
    $limite = (Get-Date).AddSeconds(60)
    while ((Invoke-RestMethod "$base/produtos").Count -lt $Quantidade -and (Get-Date) -lt $limite) { Start-Sleep -Milliseconds 500 }

    Registrar ''
    Registrar '== 1. relatorio-service (processo separado, porta 8081) esta no ar =='
    Registrar ((Invoke-RestMethod 'http://localhost:8081/relatorios/saude') | ConvertTo-Json -Compress)

    Registrar ''
    Registrar "== 2. backend (porta $portaApi) tem $((Invoke-RestMethod "$base/produtos").Count) produtos no H2 =="

    foreach ($modo in 'sequencial', 'paralelo', 'sequencial', 'paralelo') {
        Registrar ''
        Registrar "== 3. GET /api/relatorios/paralelo?modo=$modo  (backend -> HTTP -> relatorio-service) =="
        $t = [Diagnostics.Stopwatch]::StartNew()
        $texto = Invoke-RestMethod "$base/api/relatorios/paralelo?modo=$modo"
        $t.Stop()
        Registrar $texto
        Registrar "tempo total da requisicao vista pelo cliente: $($t.ElapsedMilliseconds) ms"
    }

    Registrar ''
    Registrar '== 4. Resposta JSON completa (pares mais parecidos) =='
    Registrar ((Invoke-RestMethod "$base/api/relatorios/duplicidades?modo=paralelo") | ConvertTo-Json -Depth 5)

    Registrar ''
    Registrar '== 5. Derrubando o relatorio-service para provar a falha controlada =='
    Stop-Process -Id $svc.Id -Force
    Start-Sleep -Seconds 2
    try {
        Invoke-RestMethod "$base/api/relatorios/paralelo?modo=paralelo" | Out-Null
        Registrar 'ERRO: deveria ter falhado'
    } catch {
        $codigo = [int]$_.Exception.Response.StatusCode
        Registrar "HTTP $codigo (esperado 503) - o backend continua no ar e responde ao catalogo:"
        Registrar "GET /produtos continua funcionando: $((Invoke-RestMethod "$base/produtos").Count) produtos"
    }
}
finally {
    foreach ($p in $api, $svc) { if ($p -and -not $p.HasExited) { Stop-Process -Id $p.Id -Force } }
    Start-Sleep -Milliseconds 500
    Set-Content -Path "$dir\execucao-comunicacao.txt" -Value $saida -Encoding UTF8
    Write-Host "Evidencias salvas em $dir"
}
