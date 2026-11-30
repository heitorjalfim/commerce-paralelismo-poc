# Sobe tudo para teste manual: relatorio-service (8081), backend principal (8080, perfil demo)
# e, opcionalmente, o frontend (5173). Se a 8080 estiver ocupada, usa a proxima porta livre.
#   .\scripts\run-all.ps1                    # catalogo demo com 1000 produtos
#   .\scripts\run-all.ps1 -Quantidade 3      # apenas 3 produtos
#   .\scripts\run-all.ps1 -SemFrontend
# Para parar: feche as janelas abertas ou use Ctrl+C em cada uma.
param([int]$Quantidade = 1000, [switch]$SemFrontend)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\ambiente.ps1"
Initialize-Java
Set-Location $Raiz

Write-Host 'Compilando os dois servicos...'
& .\mvnw.cmd -q -DskipTests package
& .\mvnw.cmd -q -DskipTests -f relatorio-service\pom.xml package

$java = Join-Path $env:JAVA_HOME 'bin\java.exe'
Start-Process $java -ArgumentList '-jar', 'relatorio-service\target\relatorio-service-0.0.1-SNAPSHOT.jar'
Wait-Url 'http://localhost:8081/relatorios/saude'
Write-Host 'relatorio-service no ar: http://localhost:8081'

# Porta do backend escolhida depois do servico, para nunca colidir com a 8081.
$portaApi = Get-PortaLivre 8080
$base = "http://localhost:$portaApi"

Start-Process $java -ArgumentList '-jar', 'target\commerce-0.0.1-SNAPSHOT.jar', '--spring.profiles.active=demo', "--app.demo.quantidade=$Quantidade", "--server.port=$portaApi"
Wait-Url "$base/produtos"
Write-Host "backend no ar: $base"

if (-not $SemFrontend) {
    Start-Process cmd.exe -ArgumentList '/k', "cd /d `"$Raiz\commerce-frontend`" && set BACKEND_URL=$base&& npm run dev"
    Write-Host 'frontend: http://localhost:5173 (use Relatorios; compras e relatorios usam o backend real)'
}
Write-Host ''
Write-Host 'Teste rapido:'
Write-Host "  Invoke-RestMethod `"$base/api/relatorios/paralelo?modo=sequencial`""
Write-Host "  Invoke-RestMethod `"$base/api/relatorios/paralelo?modo=paralelo`""
