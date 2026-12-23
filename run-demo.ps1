param(
    [ValidateRange(1024, 65535)][int]$WebPort = 8090,
    [ValidateRange(1024, 65535)][int]$DbPort = 55490,
    [string]$Java,
    [string]$PgBin
)

$ErrorActionPreference = 'Stop'

function Find-Java {
    $candidates = @()
    if ($Java) {
        $candidates += $Java
    } else {
        if ($env:JAVA_HOME) { $candidates += Join-Path $env:JAVA_HOME 'bin\java.exe' }
        $jdkRoots = @((Join-Path $env:USERPROFILE '.jdks'), (Join-Path $env:ProgramFiles 'Java'),
                      (Join-Path $env:ProgramFiles 'Eclipse Adoptium'), (Join-Path $env:ProgramFiles 'Microsoft'))
        foreach ($folder in $jdkRoots) {
            $candidates += @(Get-ChildItem -LiteralPath $folder -Directory -ErrorAction SilentlyContinue |
                Sort-Object Name -Descending | ForEach-Object { Join-Path $_.FullName 'bin\java.exe' })
        }
        $candidates += @(Get-Command java.exe -All -CommandType Application -ErrorAction SilentlyContinue |
            Select-Object -ExpandProperty Source)
    }
    foreach ($candidate in $candidates) {
        if (!(Test-Path -LiteralPath $candidate -PathType Leaf)) { continue }
        $version = & $candidate --version 2>$null | Select-Object -First 1
        if ($version -match '^(openjdk|java)\s+(\d+)' -and [int]$Matches[2] -ge 17) { return $candidate }
    }
    throw 'Java 17 or newer is required. Set JAVA_HOME or pass -Java with the path to java.exe.'
}

function Find-Postgres([string]$AppRoot) {
    $candidates = @()
    if ($PgBin) {
        $candidates += $PgBin
    } else {
        $candidates += Join-Path $AppRoot 'runtime\pgsql\bin'
        if ($env:PG_BIN) { $candidates += $env:PG_BIN }
        $candidates += @(Get-Command pg_ctl.exe -All -CommandType Application -ErrorAction SilentlyContinue |
            ForEach-Object { Split-Path -Parent $_.Source })
        $postgresRoot = Join-Path $env:ProgramFiles 'PostgreSQL'
        $candidates += @(Get-ChildItem -LiteralPath $postgresRoot -Directory -ErrorAction SilentlyContinue |
            Sort-Object Name -Descending | ForEach-Object { Join-Path $_.FullName 'bin' })
        $candidates += Join-Path ([IO.Path]::GetPathRoot($PSScriptRoot)) 'Programs\Postgres\bin'
    }
    foreach ($candidate in $candidates) {
        if (Test-Path -LiteralPath (Join-Path $candidate 'initdb.exe') -PathType Leaf) {
            return (Resolve-Path -LiteralPath $candidate).ProviderPath
        }
    }
    throw 'PostgreSQL is required. Set PG_BIN or pass -PgBin with the PostgreSQL bin folder.'
}

$javaExe = Find-Java
$jar = Join-Path $PSScriptRoot 'runtime\kindergarten-menu.jar'
if (!(Test-Path -LiteralPath $jar -PathType Leaf)) {
    $jar = Join-Path $PSScriptRoot 'target\kindergarten-menu.jar'
}
if (!(Test-Path -LiteralPath $jar -PathType Leaf)) {
    throw 'JAR not found. Run mvn package in this folder.'
}
$root = $PSScriptRoot
$local = Join-Path $root '.local'
[IO.Directory]::CreateDirectory($local) | Out-Null
try {
    $lockPath = Join-Path $local 'run.lock'
    $lock = [IO.File]::Open($lockPath, 'OpenOrCreate', 'ReadWrite', 'None')
} catch [IO.IOException] {
    throw 'A launcher is already running in this installation, or the data directory is locked.'
}
$drive = $null
$startedHere = $false
$pgStopped = $true
try {
    if ($root -match '[^\x20-\x7e]') {
        $occupied = [IO.DriveInfo]::GetDrives().Name
        foreach ($letterCode in (90..80)) {
            $name = "$([char]$letterCode):"
            if ($occupied -contains "$name\") { continue }
            & subst.exe $name $root
            if ($LASTEXITCODE -eq 0) {
                $drive = $name
                $root = "$name\"
                $local = Join-Path $root '.local'
                break
            }
        }
        if (!$drive) { throw 'Could not assign an ASCII drive path for PostgreSQL.' }
    }

    $pg = Find-Postgres $root
    if ($WebPort -eq $DbPort) { throw 'Choose different ports for the application and PostgreSQL.' }
    $data = Join-Path $local 'pgdata'
    $pwFile = Join-Path $local 'db-password.txt'
    if (!(Test-Path -LiteralPath $pwFile)) {
        if (Test-Path -LiteralPath (Join-Path $data 'PG_VERSION')) {
            throw 'The existing demo database requires .local\db-password.txt.'
        }
        [IO.File]::WriteAllText($pwFile, [guid]::NewGuid().ToString('N') + [Environment]::NewLine)
    }
    $password = [IO.File]::ReadAllText($pwFile).Trim()
    if (!(Test-Path -LiteralPath (Join-Path $data 'PG_VERSION'))) {
        & (Join-Path $pg 'initdb.exe') -D $data -U menu_demo --encoding=UTF8 --locale=C --auth=scram-sha-256 "--pwfile=$pwFile"
        if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL initdb failed.' }
    }
    $pgctl = Join-Path $pg 'pg_ctl.exe'
    $pgLog = Join-Path $local 'postgres.log'
    & $pgctl -D $data status | Out-Null
    if ($LASTEXITCODE -eq 0) {
        $pgStopped = $false
    } else {
        & $pgctl -D $data -l $pgLog -o "-p $DbPort -h 127.0.0.1" -w start
        if ($LASTEXITCODE -ne 0) { throw "PostgreSQL start failed. See $pgLog." }
        $startedHere = $true
        $pgStopped = $false
    }

    $env:PGPASSWORD = $password
    $env:PGCONNECT_TIMEOUT = 4
    $db = 'kindergarten_menu'
    $exists = & (Join-Path $pg 'psql.exe') -h 127.0.0.1 -p $DbPort -U menu_demo -d postgres -tAc "select 1 from pg_database where datname='$db'"
    if ($LASTEXITCODE -ne 0) { throw "Could not connect to the demo database on port $DbPort." }
    if ("$exists".Trim() -ne '1') {
        & (Join-Path $pg 'createdb.exe') -h 127.0.0.1 -p $DbPort -U menu_demo $db
        if ($LASTEXITCODE -ne 0) { throw 'Could not create the demo database.' }
    }

    $env:MENU_PORT = "$WebPort"
    $env:MENU_DB_URL = "jdbc:postgresql://127.0.0.1:$DbPort/$db"
    $env:MENU_DB_USER = 'menu_demo'
    $env:MENU_DB_PASSWORD = $password
    if (!$env:MENU_PLANNER_PASSWORD) { $env:MENU_PLANNER_PASSWORD = 'PlanDemo23!' }
    if (!$env:MENU_KITCHEN_PASSWORD) { $env:MENU_KITCHEN_PASSWORD = 'KitchenDemo23!' }
    Write-Host "Web: http://127.0.0.1:$WebPort/menus"
    Write-Host 'Keep this window open. Press Ctrl+C to stop.'
    & $javaExe '-Dfile.encoding=UTF-8' -jar $jar
    if ($LASTEXITCODE -ne 0) { throw "Java stopped with code $LASTEXITCODE." }
} finally {
    if ($startedHere) {
        & $pgctl -D $data -m fast -w stop
        $pgStopped = $LASTEXITCODE -eq 0
    }
    $lock.Dispose()
    if ($drive -and $pgStopped) {
        & subst.exe $drive /D
    }
}
