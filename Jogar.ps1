param([switch] $SomenteCompilar, [switch] $SaidaEclipse)

$ErrorActionPreference = 'Stop'

try {
    $compilador = $null
    if ($env:JAVA_HOME) {
        $compiladorConfigurado = Join-Path $env:JAVA_HOME 'bin/javac.exe'
        if (Test-Path -LiteralPath $compiladorConfigurado -PathType Leaf) {
            $compilador = $compiladorConfigurado
        }
    }
    if (!$compilador) {
        $pastaJava = Join-Path $env:ProgramFiles 'Java'
        $compilador = Get-ChildItem -LiteralPath $pastaJava -Directory -Filter 'jdk-*' -ErrorAction SilentlyContinue |
            Where-Object {
                $_.Name -match '^jdk-(\d+)' -and [int] $Matches[1] -ge 21 -and
                (Test-Path -LiteralPath (Join-Path $_.FullName 'bin/javac.exe') -PathType Leaf)
            } |
            Sort-Object { [int] ([regex]::Match($_.Name, '^jdk-(\d+)').Groups[1].Value) } -Descending |
            Select-Object -First 1 |
            ForEach-Object { Join-Path $_.FullName 'bin/javac.exe' }
    }
    if (!$compilador) {
        $compilador = Get-Command javac.exe -CommandType Application -ErrorAction SilentlyContinue |
            Select-Object -First 1 -ExpandProperty Source
    }
    if (!$compilador) {
        throw 'JDK 21 ou superior nao encontrado. Configure JAVA_HOME ou coloque javac no PATH.'
    }

    $javaJogo = Join-Path (Split-Path -Parent $compilador) 'java.exe'
    if (!(Test-Path -LiteralPath $javaJogo -PathType Leaf)) {
        throw 'O JDK encontrado nao contem java.exe ao lado de javac.exe.'
    }

    Push-Location -LiteralPath $PSScriptRoot
    try {
        $saida = if ($SaidaEclipse) { 'bin' } else { '.build/windows/classes' }
        $argumentos = if ($SaidaEclipse) { '.build/windows/eclipse-fontes.txt' } else { '.build/windows/fontes.txt' }
        [void] [IO.Directory]::CreateDirectory((Join-Path $PSScriptRoot $saida))
        [void] [IO.Directory]::CreateDirectory((Join-Path $PSScriptRoot '.build/windows'))
        $fontes = Get-ChildItem -LiteralPath 'src' -Recurse -File -Filter '*.java' |
            ForEach-Object { '"' + $_.FullName.Substring($PSScriptRoot.Length + 1).Replace('\', '/') + '"' }
        [IO.File]::WriteAllLines((Join-Path $PSScriptRoot $argumentos), [string[]] $fontes, [Text.UTF8Encoding]::new($false))

        & $compilador --release 21 -encoding UTF-8 -cp 'src/lib/*' -d $saida "@$argumentos"
        if ($LASTEXITCODE -ne 0) {
            exit $LASTEXITCODE
        }
        if (!(Test-Path -LiteralPath "$saida/main/Game.class" -PathType Leaf)) {
            throw 'A compilacao nao produziu a classe principal main.Game.'
        }
        if ($SaidaEclipse) {
            Copy-Item -LiteralPath 'src/res' -Destination $saida -Recurse -Force
            Get-ChildItem -LiteralPath 'src/audios' -Recurse -File |
                Where-Object { $_.Extension -ne '.java' } |
                ForEach-Object {
                    $onde = Join-Path $saida $_.FullName.Substring($PSScriptRoot.Length + 5)
                    [void] [IO.Directory]::CreateDirectory((Join-Path $PSScriptRoot (Split-Path -Parent $onde)))
                    Copy-Item -LiteralPath $_.FullName -Destination $onde -Force
                }
        }
        if (!$SomenteCompilar) {
            & $javaJogo -cp "$saida;src;src/lib/*" main.Game
            exit $LASTEXITCODE
        }
    } finally {
        Pop-Location
    }
} catch {
    Write-Error -ErrorAction Continue $_
    exit 1
}
