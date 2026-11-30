# Roda o benchmark de CPU (sequencial x paralelo) e salva o resultado em docs\evidencias\.
#   .\scripts\benchmark.ps1 [-Threads 8] [-Repeticoes 5]
param([int]$Threads = 0, [int]$Repeticoes = 5)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\ambiente.ps1"
Initialize-Java
Set-Location $Raiz
if ($Threads -le 0) { $Threads = [Environment]::ProcessorCount }

& .\mvnw.cmd -q -f relatorio-service\pom.xml compile
New-Item -ItemType Directory -Force docs\evidencias | Out-Null
$java = Join-Path $env:JAVA_HOME 'bin\java.exe'
& $java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp relatorio-service\target\classes `
    com.origem.relatorio.benchmark.BenchmarkCpu docs\evidencias\benchmark-cpu.csv $Threads $Repeticoes |
    Tee-Object -FilePath docs\evidencias\benchmark-cpu.txt
