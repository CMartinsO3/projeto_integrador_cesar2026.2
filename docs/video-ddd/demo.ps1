<#
  Demonstracao guiada para o screencast do HemoFlow refatorado com DDD.

  Uso (na pasta raiz do projeto):
    .\docs\video-ddd\demo.ps1 -Preparar    # antes de gravar: sobe API + PostgreSQL (build ~5 min)
    .\docs\video-ddd\demo.ps1              # durante a gravacao: passos 1 a 4, Enter entre eles
    .\docs\video-ddd\demo.ps1 -Passo 4     # roda so um passo
    .\docs\video-ddd\demo.ps1 -Url https://minha-app.onrender.com   # passo 4 contra a versao publicada
    .\docs\video-ddd\demo.ps1 -Encerrar    # depois de gravar: derruba tudo
#>
param(
    [switch]$Preparar,
    [switch]$Encerrar,
    [int]$Passo = 0,
    [string]$Url = "http://localhost:8080",
    [switch]$SemPausa
)

$ErrorActionPreference = "Stop"
$raiz = Resolve-Path (Join-Path $PSScriptRoot "..\..")
Set-Location $raiz
$projeto = "hemoflow-demo"
$Url = $Url.TrimEnd("/")

function Titulo($texto) {
    Write-Host ""
    Write-Host ("=" * 70) -ForegroundColor DarkCyan
    Write-Host "  $texto" -ForegroundColor Cyan
    Write-Host ("=" * 70) -ForegroundColor DarkCyan
}

function Pausa {
    if ($SemPausa) { return }
    Write-Host ""
    Read-Host "  [Enter para continuar]" | Out-Null
}

function Mostrar($rotulo, $valor) {
    Write-Host ("  {0,-46} " -f $rotulo) -NoNewline -ForegroundColor Gray
    Write-Host $valor -ForegroundColor White
}

function Chamar-Api([string]$metodo, [string]$caminho, $corpo = $null, $sessao = $null) {
    $p = @{ Uri = "$Url$caminho"; Method = $metodo; UseBasicParsing = $true; ContentType = "application/json" }
    if ($corpo -ne $null) { $p.Body = [Text.Encoding]::UTF8.GetBytes(($corpo | ConvertTo-Json -Compress)) }
    if ($sessao -ne $null) { $p.WebSession = $sessao }
    try {
        $r = Invoke-WebRequest @p
        # Le os bytes crus em UTF-8: o PowerShell 5.1 devolve bytes ou erra o acento conforme o content-type
        $texto = [Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray())
        return [pscustomobject]@{ Status = [int]$r.StatusCode; Corpo = $texto }
    } catch {
        $resp = $_.Exception.Response
        if ($resp -eq $null) { throw }
        $leitor = New-Object IO.StreamReader($resp.GetResponseStream(), [Text.Encoding]::UTF8)
        return [pscustomobject]@{ Status = [int]$resp.StatusCode; Corpo = $leitor.ReadToEnd() }
    }
}

function Subir-Stack {
    Titulo "Preparando: build da imagem (roda os testes) + API + PostgreSQL"
    $ErrorActionPreference = "Continue"  # docker escreve o progresso no stderr
    docker info *> $null
    if ($LASTEXITCODE -ne 0) { throw "Docker nao esta rodando. Abra o Docker Desktop e tente de novo." }
    $env:GIT_SHA = (git rev-parse HEAD)
    $env:SPRING_PROFILES_ACTIVE = "postgres"
    $env:SPRING_DATASOURCE_URL = "jdbc:postgresql://db:5432/hemoflow"
    docker compose -p $projeto up -d --build 2>&1 | ForEach-Object { "$_" }
    if ($LASTEXITCODE -ne 0) { throw "Falha no docker compose up" }
    Write-Host "  Aguardando a API ficar saudavel..." -ForegroundColor Gray
    for ($i = 0; $i -lt 60; $i++) {
        $estado = docker inspect --format "{{.State.Health.Status}}" hemoflow-api 2>$null
        if ($estado -eq "healthy") { Write-Host "  Pronto: $Url" -ForegroundColor Green; return }
        Start-Sleep -Seconds 5
    }
    throw "A API nao ficou saudavel. Veja: docker compose -p $projeto logs api"
}

function Passo1-Commits {
    Titulo "1. TDD: commits RED -> GREEN e o resto da entrega"
    git --no-pager log --reverse --format="  %h  %s" origin/main..HEAD
    Write-Host ""
    Mostrar "Evidencia RED:" "docs/evidencias/ddd/tdd-red.txt (41 de 42 falhando)"
    Mostrar "Evidencia GREEN:" "docs/evidencias/ddd/tdd-green.txt (42 de 42 passando)"
}

function Passo2-TestesDominio {
    Titulo "2. Testes unitarios do dominio, da aplicacao e da arquitetura (sem Spring)"
    Remove-Item -Recurse -Force target\surefire-reports -ErrorAction SilentlyContinue
    .\mvnw.cmd -B -q test "-Dgroups=dominio | aplicacao | arquitetura"
    if ($LASTEXITCODE -ne 0) { throw "Testes do dominio falharam" }
    $total = 0
    Get-ChildItem target\surefire-reports\*.txt | ForEach-Object {
        $linha = (Get-Content $_.FullName | Select-String "Tests run: (\d+)").Matches
        if ($linha -and [int]$linha[0].Groups[1].Value -gt 0) {
            $nome = $_.BaseName -replace "com\.hemoflow\.hemoflow\.alocacao\.", ""
            Mostrar $nome ("{0} testes OK" -f $linha[0].Groups[1].Value)
            $total += [int]$linha[0].Groups[1].Value
        }
    }
    Write-Host ""
    Write-Host "  TOTAL: $total testes, 0 falhas" -ForegroundColor Green
}

function Passo3-Cucumber {
    Titulo "3. Cenario Gherkin executado com Cucumber"
    $ErrorActionPreference = "Continue"  # o Java escreve avisos no stderr
    $saida = .\mvnw.cmd -B test -Dtest=CucumberAcceptanceTest 2>&1
    $saida | ForEach-Object { "$_" } |
        Where-Object { $_ -match "^(Cen|  (Dado|E |Quando|Ent))|Scenarios|Steps \(" } |
        ForEach-Object { ($_ -replace "\s+#.*$", "") } |
        ForEach-Object {
            if ($_ -match "^Cen") { Write-Host ""; Write-Host "  $_" -ForegroundColor Yellow }
            elseif ($_ -match "passed") { Write-Host "  $_" -ForegroundColor Green }
            else { Write-Host "  $_" }
        }
    if ($LASTEXITCODE -ne 0) { throw "Cucumber falhou" }
}

function Passo4-VersaoNoAr {
    Titulo "4. Versao nova rodando: $Url"
    Mostrar "GET /actuator/health" (Chamar-Api GET "/actuator/health").Corpo
    $info = (Chamar-Api GET "/actuator/info").Corpo | ConvertFrom-Json
    Mostrar "GET /actuator/info -> versao" $info.app.version
    Mostrar "GET /actuator/info -> commit" $info.app."git-sha"
    Mostrar "POST /api/v1/alocacoes sem login" ("HTTP " + (Chamar-Api POST "/api/v1/alocacoes" @{ requisicaoId = 1 }).Status)
    Pausa

    $s = New-Object Microsoft.PowerShell.Commands.WebRequestSession
    $usuario = if ($env:HEMOFLOW_DEMO_USUARIO) { $env:HEMOFLOW_DEMO_USUARIO } else { "admin" }
    $senha = if ($env:HEMOFLOW_DEMO_SENHA) { $env:HEMOFLOW_DEMO_SENHA } else { "admin" }
    $login = Chamar-Api POST "/api/v1/auth/login-admin" @{ usuario = $usuario; senha = $senha } $s
    Mostrar "Login como administrador" ("HTTP " + $login.Status)
    if ($login.Status -ne 200) { throw "Login falhou" }

    $hospitais = (Chamar-Api GET "/api/v1/hospitais" $null $s).Corpo | ConvertFrom-Json
    $hospital = $hospitais | Where-Object { $_.nome -like "*Restaura*" } | Select-Object -First 1
    if ($hospital -eq $null) { $hospital = $hospitais | Select-Object -First 1 }
    $janela = (Get-Date).AddDays(1).ToString("yyyy-MM-ddT14:00:00")

    $req = (Chamar-Api POST "/api/v1/requisicoes" @{
        hospitalId = $hospital.id; tipoSanguineo = "A_POS"; hemocomponente = "HEMACIAS"
        quantidade = 2; janelaEntrega = $janela } $s).Corpo | ConvertFrom-Json
    Mostrar "Requisicao aberta" ("#{0}: {1} pede 2 bolsas A+ de hemacias" -f $req.id, $hospital.nome)

    $r = Chamar-Api POST "/api/v1/alocacoes" @{ requisicaoId = $req.id } $s
    $aloc = $r.Corpo | ConvertFrom-Json
    Write-Host ""
    Mostrar "POST /api/v1/alocacoes" ("HTTP {0} -> {1}" -f $r.Status, $aloc.status)
    foreach ($item in $aloc.itens) {
        Mostrar ("   {0}a bolsa (FEFO)" -f $item.ordem) ("{0}  tipo {1}  vence {2}" -f $item.bolsa, $item.tipoRotulo, $item.validade)
    }
    Pausa

    $grande = (Chamar-Api POST "/api/v1/requisicoes" @{
        hospitalId = $hospital.id; tipoSanguineo = "AB_NEG"; hemocomponente = "HEMACIAS"
        quantidade = 99; janelaEntrega = $janela } $s).Corpo | ConvertFrom-Json
    $r2 = Chamar-Api POST "/api/v1/alocacoes" @{ requisicaoId = $grande.id } $s
    Mostrar "Pedido de 99 bolsas AB-" ("HTTP {0} -> {1}" -f $r2.Status, ($r2.Corpo | ConvertFrom-Json).status)
    $statusReq = ((Chamar-Api GET "/api/v1/requisicoes/$($grande.id)" $null $s).Corpo | ConvertFrom-Json).status
    Mostrar "   requisicao passou para" $statusReq

    $c = Chamar-Api POST "/api/v1/alocacoes/$($aloc.id)/cancelamento" @{ motivo = "Paciente transferido" } $s
    Mostrar "Cancelar a 1a alocacao" ("HTTP {0} -> {1}, bolsas liberadas" -f $c.Status, ($c.Corpo | ConvertFrom-Json).status)

    if ($Url -like "http://localhost*") {
        Pausa
        Titulo "Tabelas do contexto Alocacao no PostgreSQL"
        docker exec hemoflow-db psql -U hemoflow -d hemoflow -c "select left(id,8) as id, requisicao_id, status, quantidade from alocacao order by data_decisao, status;" -c "select ordem, bolsa_codigo, tipo_sanguineo, validade from alocacao_item order by alocacao_id, ordem;"
    }
}

if ($Encerrar) {
    Titulo "Encerrando a demonstracao"
    $ErrorActionPreference = "Continue"
    docker compose -p $projeto down -v 2>&1 | ForEach-Object { "$_" }
    exit 0
}
if ($Preparar) { Subir-Stack; exit 0 }

$passos = @{ 1 = { Passo1-Commits }; 2 = { Passo2-TestesDominio }; 3 = { Passo3-Cucumber }; 4 = { Passo4-VersaoNoAr } }
if ($Passo -gt 0) { & $passos[$Passo]; exit 0 }
foreach ($n in 1..4) {
    & $passos[$n]
    if ($n -lt 4) { Pausa }
}
Titulo "Fim da demonstracao"
