param([int]$Port=8080)
$ErrorActionPreference='Stop'
$listeners=@(Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue)
if(-not $listeners.Count){throw "Backend port $Port is not listening."}
if(@($listeners|Where-Object {$_.LocalAddress -notin @('127.0.0.1','::1')}).Count){throw 'Backend is listening outside loopback.'}
$addresses=@(Get-NetIPAddress -AddressFamily IPv4|Where-Object {$_.IPAddress -ne '127.0.0.1' -and $_.IPAddress -notlike '169.254.*'}|Select-Object -ExpandProperty IPAddress -Unique)
foreach($address in $addresses){
    $client=[Net.Sockets.TcpClient]::new()
    try{
        $attempt=$client.ConnectAsync($address,$Port)
        if($attempt.Wait(750) -and $client.Connected){throw 'Backend accepts a non-loopback connection.'}
    }catch [AggregateException]{
        # Refused connections are expected on non-loopback interfaces.
    }finally{$client.Dispose()}
}
Write-Output "PASS: port $Port is loopback-only; $($addresses.Count) local non-loopback addresses rejected connections."
Write-Output 'This does not audit router forwarding, external tunnels, or separately hosted API domains.'
