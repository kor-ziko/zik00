param(
    [ValidateSet('Start','Stop','Restart','Status')][string]$Action='Status',
    [ValidateSet('All','Backend','Client','Admin')][string]$Service='All',
    [switch]$BuildBackend,
    [switch]$Plan
)
$ErrorActionPreference='Stop'
$workspace=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$runtime=Join-Path $workspace '.codex_tmp/services'
function Assert-WorkspacePath([string]$path){
    $full=[IO.Path]::GetFullPath($path)
    if(-not $full.StartsWith($workspace+[IO.Path]::DirectorySeparatorChar,[StringComparison]::OrdinalIgnoreCase)){throw 'zik00 외부 경로는 사용할 수 없습니다.'}
    $check=$full
    while(-not $check.Equals($workspace,[StringComparison]::OrdinalIgnoreCase)){
        if((Test-Path -LiteralPath $check) -and ((Get-Item -LiteralPath $check).Attributes -band [IO.FileAttributes]::ReparsePoint)){throw '링크 경로는 사용할 수 없습니다.'}
        $check=Split-Path $check -Parent
    }
    return $full
}
[void](Assert-WorkspacePath $runtime)
[void][IO.Directory]::CreateDirectory($runtime)
$services=@(
    @{Name='Backend';Port=8080;Directory=$workspace;Marker='(?:com\.zik00\.shop\.ShopApplication|shop-.*\.jar)'},
    @{Name='Client';Port=5174;Directory=(Join-Path $workspace 'client-frontend');Marker='client-frontend[\\/].*vite'},
    @{Name='Admin';Port=5173;Directory=(Join-Path $workspace 'admin-frontend');Marker='admin-frontend[\\/].*vite'}
)|Where-Object {$Service -eq 'All' -or $_.Name -eq $Service}
function Listener($config){
    $ids=@(Get-NetTCPConnection -LocalPort $config.Port -State Listen -ErrorAction SilentlyContinue|Select-Object -ExpandProperty OwningProcess -Unique)
    if($ids.Count -eq 0){return $null}
    if($ids.Count -ne 1){throw "$($config.Name): 여러 프로세스가 포트를 사용합니다. 자동 조작하지 않습니다."}
    $process=Get-CimInstance Win32_Process -Filter "ProcessId=$($ids[0])"
    $escaped=[regex]::Escape($workspace)+'[\\/]'
    $owned=$process -and $process.CommandLine -match $escaped -and $process.CommandLine -match $config.Marker
    return [pscustomobject]@{Pid=$ids[0];Owned=[bool]$owned;Created=$process.CreationDate}
}
function Java-Executable{
    $candidates=@()
    if($env:JAVA_HOME){$candidates+=Join-Path $env:JAVA_HOME 'bin/java.exe'}
    $command=Get-Command java.exe -ErrorAction SilentlyContinue
    if($command){$candidates+=$command.Source}
    $jdkHome=Join-Path $env:USERPROFILE '.jdks'
    if(Test-Path -LiteralPath $jdkHome){$candidates+=Get-ChildItem -LiteralPath $jdkHome -Directory|Where-Object {$_.Name -match '26'}|ForEach-Object {Join-Path $_.FullName 'bin/java.exe'}}
    foreach($candidate in $candidates){if(Test-Path -LiteralPath $candidate){return $candidate}}
    throw 'JDK 26을 찾지 못했습니다. JAVA_HOME을 설정하세요.'
}
function Tracked-Process($config){
    $recordPath=Assert-WorkspacePath (Join-Path $runtime ($config.Name.ToLower()+'.json'))
    if(-not (Test-Path -LiteralPath $recordPath)){return $null}
    try{
        $record=Get-Content -LiteralPath $recordPath -Raw|ConvertFrom-Json
        $process=Get-CimInstance Win32_Process -Filter "ProcessId=$([int]$record.pid)"
        if(-not $process -or $process.CommandLine -notmatch ([regex]::Escape($workspace)+'[\\/]') -or $process.CommandLine -notmatch $config.Marker){return $null}
        if([Math]::Abs(($process.CreationDate.ToUniversalTime()-[DateTime]::Parse($record.created).ToUniversalTime()).TotalSeconds) -gt 1){return $null}
        return [pscustomobject]@{Pid=$process.ProcessId;Created=$process.CreationDate}
    }catch{return $null}
}
function Start-ServiceProcess($config){
    $current=Listener $config
    if($current){if(-not $current.Owned){throw "$($config.Name): 포트 $($config.Port)를 다른 프로그램이 사용합니다. 종료하지 않습니다."};Write-Output "$($config.Name): 이미 실행 중 (PID $($current.Pid))";return}
    if(Tracked-Process $config){throw "$($config.Name): 관리 중인 프로세스가 있지만 포트를 수신하지 않습니다. 로그를 확인하고 -Action Restart -Service $($config.Name)를 실행하세요."}
    if($config.Name -eq 'Backend'){
        $java=Java-Executable
        $jar=Assert-WorkspacePath (Join-Path $workspace 'build/libs/shop-0.0.1-SNAPSHOT.jar')
        $needsBuild=$BuildBackend -or -not (Test-Path -LiteralPath $jar)
        if(-not $needsBuild){$jarTime=(Get-Item -LiteralPath $jar).LastWriteTimeUtc;$needsBuild=@(Get-ChildItem (Join-Path $workspace 'src/main') -File -Recurse|Where-Object {$_.LastWriteTimeUtc -gt $jarTime}).Count -gt 0}
        if($needsBuild){$previousJava=$env:JAVA_HOME;try{$env:JAVA_HOME=Split-Path (Split-Path $java -Parent) -Parent;Push-Location $workspace;try{& .\gradlew.bat bootJar --console=plain;if($LASTEXITCODE -ne 0){throw '백엔드 빌드 실패'}}finally{Pop-Location}}finally{$env:JAVA_HOME=$previousJava}}
        $executable=$java;$arguments=@('-jar',('"'+$jar+'"'))
    }else{
        $command=Get-Command node.exe -ErrorAction SilentlyContinue
        if(-not $command){throw 'Node.js가 필요합니다.'}
        $executable=$command.Source
        $vite=Assert-WorkspacePath (Join-Path $config.Directory 'node_modules/vite/bin/vite.js')
        if(-not (Test-Path -LiteralPath $vite)){throw "$($config.Name): 의존성이 없습니다. 해당 프런트 폴더에서 npm ci를 실행하세요."}
        $arguments=@(('"'+$vite+'"'),'--host','127.0.0.1','--port',([string]$config.Port),'--strictPort')
    }
    $out=Assert-WorkspacePath (Join-Path $runtime ($config.Name.ToLower()+'.stdout.log'))
    $err=Assert-WorkspacePath (Join-Path $runtime ($config.Name.ToLower()+'.stderr.log'))
    $started=Start-Process -FilePath $executable -ArgumentList $arguments -WorkingDirectory $config.Directory -WindowStyle Hidden -RedirectStandardOutput $out -RedirectStandardError $err -PassThru
    $record=[pscustomobject]@{pid=$started.Id;created=$started.StartTime.ToUniversalTime().ToString('o');port=$config.Port}
    [IO.File]::WriteAllText((Join-Path $runtime ($config.Name.ToLower()+'.json')),($record|ConvertTo-Json))
    for($i=0;$i -lt 40;$i++){
        Start-Sleep -Milliseconds 500
        $started.Refresh();if($started.HasExited){throw "$($config.Name): 시작 실패. 로그 확인: $err"}
        try{
            $path=if($config.Name -eq 'Backend'){'/api/discovery/capabilities'}else{'/'}
            $response=Invoke-WebRequest ("http://127.0.0.1:"+$config.Port+$path) -Headers @{Origin='https://client.zikmarket.com';Referer='https://client.zikmarket.com/'} -TimeoutSec 1 -UseBasicParsing
            if($response.StatusCode -eq 200){Write-Output "$($config.Name): 준비 완료, 포트 $($config.Port), PID $($started.Id)";return}
        }catch{}
    }
    throw "$($config.Name): 준비 시간 초과. 프로세스는 유지되며 로그를 확인하세요: $out"
}
function Stop-ServiceProcess($config){
    $current=Listener $config
    if(-not $current){
        $tracked=Tracked-Process $config
        if($tracked){$again=Tracked-Process $config;if(-not $again -or $again.Pid -ne $tracked.Pid -or $again.Created -ne $tracked.Created){throw '프로세스 상태가 바뀌었습니다.'};Stop-Process -Id $tracked.Pid -Force -ErrorAction Stop;Write-Output "$($config.Name): 포트를 수신하지 않는 관리 프로세스 정리 완료"}
        else{Write-Output "$($config.Name): 이미 중지됨"};return
    }
    if(-not $current.Owned){throw "$($config.Name): zik00 프로세스로 확인되지 않아 종료하지 않습니다."}
    # Recheck identity immediately before termination to protect against PID reuse.
    $again=Listener $config
    if(-not $again -or -not $again.Owned -or $again.Pid -ne $current.Pid -or $again.Created -ne $current.Created){throw '프로세스 상태가 바뀌어 종료를 중단했습니다.'}
    Stop-Process -Id $current.Pid -Force -ErrorAction Stop
    for($i=0;$i -lt 20;$i++){if(-not (Listener $config)){Write-Output "$($config.Name): 중지 완료";return};Start-Sleep -Milliseconds 200}
    throw "$($config.Name): 포트 해제를 확인할 수 없습니다."
}
if($Plan){$services|ForEach-Object {Write-Output "$Action $($_.Name) 127.0.0.1:$($_.Port)"};exit 0}
foreach($config in $services){
    switch($Action){
        'Status' {$current=Listener $config;if(-not $current){$tracked=Tracked-Process $config;if($tracked){Write-Output "$($config.Name): 프로세스 PID $($tracked.Pid)는 있으나 포트 $($config.Port) 미수신. 로그를 확인하세요."}else{Write-Output "$($config.Name): 중지됨 ($($config.Port))"}}elseif($current.Owned){Write-Output "$($config.Name): 실행 중, 포트 $($config.Port), PID $($current.Pid)"}else{Write-Output "$($config.Name): 다른 프로그램이 포트 사용 중, 자동 종료하지 않음"}}
        'Start' {Start-ServiceProcess $config}
        'Stop' {Stop-ServiceProcess $config}
        'Restart' {Stop-ServiceProcess $config;Start-ServiceProcess $config}
    }
}
Write-Output '사용자: http://127.0.0.1:5174 / 관리자: http://127.0.0.1:5173'
