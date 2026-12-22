param([ValidateSet('iniciar','detener','estado','ttl')][string]$Accion='iniciar')
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$usuario = Join-Path $PSScriptRoot 'usuario-service'
$catalogo = Join-Path $PSScriptRoot 'catalogo-service'
$comunidad = Join-Path $PSScriptRoot 'ComunidadService'
$u = @('-p','aula2-usuario','-f','compose.usuario.yml')
$c = @('-p','aula2-catalogo','-f','compose.catalogo.yml','--profile','api')
$a = @('-p','aula2-comunidad','-f','compose.yaml','-f','compose.auth.yaml','-f','compose.derechos.yaml','-f','compose.progreso.yaml','--profile','front','--profile','eventos')

function Invoke-CursosDocker {
    & docker @args
    if ($LASTEXITCODE -ne 0) { throw "Docker no pudo completar el paso. Revisa el error anterior." }
}
function New-CursosSecret {
    $bytes = New-Object byte[] 32
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    return [BitConverter]::ToString($bytes).Replace('-','')
}
function Get-CursosValue($dir,$name) {
    $path = Join-Path $dir '.env'
    if (Test-Path -LiteralPath $path) {
        $line = Get-Content -LiteralPath $path | Where-Object { $_ -match "^$name=" } | Select-Object -Last 1
        if ($line) { return $line.Substring($name.Length+1).Trim().Trim('"').Trim("'") }
    }
    return ''
}
function Initialize-CursosEnv($dir,$values) {
    $file = Join-Path $dir '.env'
    if (!(Test-Path -LiteralPath $file)) {
        $raw = [IO.File]::ReadAllText((Join-Path $dir '.env.example'))
        foreach ($name in $values.Keys) {
            $raw = [regex]::Replace($raw,"(?m)^$name=[^\r\n]*",([string]$name+'='+$values[$name].Replace('$','$$')))
        }
        [IO.File]::WriteAllText($file,$raw,(New-Object System.Text.UTF8Encoding($false)))
    }
    foreach ($name in $values.Keys) {
        if (!(Get-CursosValue $dir $name)) { throw "Completa $name en $file. Se ha conservado tu archivo existente." }
    }
}
function Wait-CursosUrl($url,$pattern) {
    $motivo = 'Sin respuesta'
    for ($n=0; $n -lt 50; $n++) {
        try {
            $r = Invoke-WebRequest -UseBasicParsing -Uri $url -TimeoutSec 4 -Headers @{Accept='application/json'}
            $body = $r.Content
            if ($body -is [byte[]]) { $body = [Text.Encoding]::UTF8.GetString($body) }
            $doc = ConvertFrom-Json -InputObject $body
            $ok = switch ($pattern) {
                'UP' { $doc.status -eq 'UP' }
                '"keys"' { $null -ne $doc.keys -and $doc.keys.Count -gt 0 }
                '"items"' { $null -ne $doc.items }
                '"connected"' { $doc.database -eq 'connected' }
                default { $false }
            }
            if ($r.StatusCode -eq 200 -and $ok) {
                Write-Host "OK  $url" -ForegroundColor Green
                return
            }
            $motivo = "HTTP $($r.StatusCode), respuesta distinta de la esperada"
        } catch {
            $motivo = $_.Exception.Message
        }
        if ($n % 5 -eq 0) { Write-Host "Esperando $url - $motivo" }
        if ($pattern -eq 'UP' -and $n % 5 -eq 0) {
            $estado = docker inspect --format '{{.State.Status}}' aula2-catalogo-catalogo-service-1 2>$null
            if ($estado -in @('exited','dead')) { break }
        }
        Start-Sleep -Seconds 3
    }
    if ($pattern -eq 'UP') {
        docker compose @c ps -a
        Write-Host 'Consulta la causa con docker logs --tail 150 aula2-catalogo-catalogo-service-1'
    }
    throw "No hubo respuesta correcta de $url. Detalle: $motivo"
}

Invoke-CursosDocker info --format '{{.ServerVersion}}'
Invoke-CursosDocker compose version
if ($Accion -eq 'iniciar') {
    if ((Test-Path "$usuario/.secrets/usuario-signing.p12") -and !(Test-Path "$usuario/.env")) {
        throw 'Recupera el .env original de Usuario para conservar la clave de firma.'
    }
    $volumes = Invoke-CursosDocker volume ls --format '{{.Name}}'
    foreach ($pair in @(
        @{Dir=$usuario; Name='aula2-usuario_usuario_data'},
        @{Dir=$catalogo; Name='aula2-catalogo_catalogo_data'},
        @{Dir=$comunidad; Name='aula2-comunidad_comunidad_data'},
        @{Dir=$comunidad; Name='aula2-comunidad_comunidad_rabbitmq'}
    )) {
        if (($volumes -contains $pair.Name) -and !(Test-Path (Join-Path $pair.Dir '.env'))) {
            throw "Hay datos anteriores en $($pair.Name). Recupera el .env original en $($pair.Dir) antes de iniciar."
        }
    }
    $shared = Get-CursosValue $catalogo 'COMUNIDAD_CATALOGO_SERVICE_TOKEN'
    if (!$shared) { $shared = Get-CursosValue $comunidad 'COMUNIDAD_CATALOGO_SERVICE_TOKEN' }
    if (!$shared) { $shared = New-CursosSecret }
    Initialize-CursosEnv $usuario @{USUARIO_DB_PASSWORD=(New-CursosSecret); AUTH_KEYSTORE_PASSWORD=(New-CursosSecret)}
    Initialize-CursosEnv $catalogo @{CATALOGO_DB_PASSWORD=(New-CursosSecret); COMUNIDAD_CATALOGO_SERVICE_TOKEN=$shared}
    Initialize-CursosEnv $comunidad @{COMUNIDAD_DB_PASSWORD=(New-CursosSecret); COMUNIDAD_RABBITMQ_PASSWORD=(New-CursosSecret); COMUNIDAD_CATALOGO_SERVICE_TOKEN=$shared}
    if ((Get-CursosValue $comunidad 'COMUNIDAD_CATALOGO_SERVICE_TOKEN') -cne $shared) {
        throw 'Iguala COMUNIDAD_CATALOGO_SERVICE_TOKEN en los archivos .env de Catalogo y Comunidad.'
    }
}
if ($Accion -eq 'detener' -or $Accion -eq 'estado') {
    $op = if ($Accion -eq 'detener') {'stop'} else {'ps'}
    Set-Location $comunidad
    Invoke-CursosDocker compose @a $op
    Set-Location $catalogo
    Invoke-CursosDocker compose @c $op
    Set-Location $usuario
    Invoke-CursosDocker compose @u $op
    exit 0
}
if ($Accion -eq 'ttl') {
    Set-Location $comunidad
    Invoke-CursosDocker compose @a run --rm --no-deps prueba-ttl
    exit 0
}
Write-Host '[1/4] Usuario y PostgreSQL'
Set-Location $usuario
& .\scripts\02-generar-claves.ps1
Invoke-CursosDocker compose @u up -d --build
Wait-CursosUrl 'http://localhost:8081/oauth2/jwks' '"keys"'
Write-Host '[2/4] Catalogo y PostgreSQL'
Set-Location $catalogo
Invoke-CursosDocker compose @c up -d --build
Wait-CursosUrl 'http://localhost:8082/actuator/health' 'UP'
Write-Host '[3/4] Comunidad, PostgreSQL, RabbitMQ y Angular con Nginx'
Set-Location $comunidad
$userAmqp = [Uri]::EscapeDataString((Get-CursosValue $comunidad 'COMUNIDAD_RABBITMQ_USER'))
$passAmqp = [Uri]::EscapeDataString((Get-CursosValue $comunidad 'COMUNIDAD_RABBITMQ_PASSWORD'))
$hostAmqp = [Uri]::EscapeDataString((Get-CursosValue $comunidad 'COMUNIDAD_RABBITMQ_VHOST'))
$env:CURSOS_AMQP_URL = "amqp://${userAmqp}:${passAmqp}@comunidad-rabbitmq:5672/$hostAmqp"
Invoke-CursosDocker compose @a build comunidadservice frontservice
Invoke-CursosDocker compose @a up -d --wait comunidad-db comunidad-rabbitmq
Invoke-CursosDocker compose @a run --rm --no-deps comunidadservice python -m alembic upgrade head
Invoke-CursosDocker compose @a up -d --no-build comunidadservice comunidad-worker frontservice
Invoke-CursosDocker compose @a exec -T frontservice nginx -t
Invoke-CursosDocker compose @a exec -T frontservice nginx -s reload
$frontPort = Get-CursosValue $comunidad 'FRONT_PORT'
if (!$frontPort) { $frontPort = '4200' }
Wait-CursosUrl "http://localhost:$frontPort/api/comunidad/api/v1/resenas?curso_id=1" '"items"'
Write-Host "Abre http://localhost:$frontPort/usuarios/ingreso" -ForegroundColor Green
Write-Host '[4/4] Progreso y MongoDB'
Invoke-CursosDocker compose @a up -d --build progresoservice
Wait-CursosUrl 'http://localhost:3003/api/health' '"connected"'
Invoke-CursosDocker compose @a ps
Write-Host 'Servicios iniciados. Pago no tiene backend. La autorizacion de lecciones de Progreso sigue pendiente.'
