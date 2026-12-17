param(
    [string]$ClientOrigin='https://client.zikmarket.com',
    [string]$AdminOrigin='https://admin.zikmarket.com',
    [System.Management.Automation.PSCredential]$AdminCredential,
    [string]$ReportPath='.codex_tmp/service-smoke.json'
)
$ErrorActionPreference='Stop'
$results=[Collections.Generic.List[object]]::new()
function Check-Get([string]$base,[string]$path,[string]$origin,[int[]]$expected,[object]$session=$null){
    $argsForRequest=@{Uri=($base+$path);Headers=@{Origin=$origin;Referer=($origin+'/')};TimeoutSec=15;SkipHttpErrorCheck=$true}
    if($session){$argsForRequest.WebSession=$session}
    try{
        $response=Invoke-WebRequest @argsForRequest
        $passed=$expected -contains [int]$response.StatusCode
        $results.Add([pscustomobject]@{url=($base+$path);status=[int]$response.StatusCode;passed=$passed})
        Write-Output "$($response.StatusCode) $path"
    }catch{
        $results.Add([pscustomobject]@{url=($base+$path);status=0;passed=$false})
        Write-Output "CONNECTION_FAILED $path"
    }
}
$public=@('/api/client-context','/api/homepage-content','/api/notices','/api/reviews','/api/registration-terms','/api/products/marketplaces/support','/api/products/marketplaces/purchase-options','/api/discovery/capabilities','/api/discovery/featured','/api/discovery/search?q=bag','/api/auth/csrf','/api/auth/providers')
foreach($path in $public){Check-Get $ClientOrigin $path $ClientOrigin @(200)}
try {
    $loginProviders=Invoke-RestMethod "$ClientOrigin/api/auth/providers" -Headers @{Origin=$ClientOrigin} -TimeoutSec 15
    foreach($provider in $loginProviders){
        if($provider.id -notin @('google','kakao','naver','line') -or -not $provider.available){continue}
        $response=Invoke-WebRequest "$ClientOrigin/oauth2/authorization/$($provider.id)" -Headers @{Origin=$ClientOrigin;Referer="$ClientOrigin/login"} -MaximumRedirection 0 -SkipHttpErrorCheck -ErrorAction SilentlyContinue -TimeoutSec 15
        $location=[uri]($response.Headers.Location|Select-Object -First 1)
        $parameters=[System.Web.HttpUtility]::ParseQueryString($location.Query)
        $expectedHost=@{google='accounts.google.com';kakao='kauth.kakao.com';naver='nid.naver.com';line='access.line.me'}[$provider.id]
        $passed=($response.StatusCode -eq 302 -and $location.Scheme -eq 'https' -and $location.Host -eq $expectedHost -and $parameters['redirect_uri'] -eq "$ClientOrigin/login/oauth2/code/$($provider.id)" -and $parameters['state'] -and ($provider.id -eq 'naver' -or $parameters['code_challenge']))
        $results.Add([pscustomobject]@{url="check:oauth-start-$($provider.id)";status=[int]$response.StatusCode;passed=[bool]$passed})
        Write-Output "OAUTH $($provider.id) passed=$([bool]$passed)"
    }
}catch{
    $results.Add([pscustomobject]@{url='check:oauth-start';status=0;passed=$false})
    Write-Output 'OAUTH_CHECK_FAILED'
}
foreach($path in @('/api/admin/agency-management/order-products','/api/discovery/history','/api/mypage/orders','/api/cart')){Check-Get $ClientOrigin $path $ClientOrigin @(401,403)}
foreach($path in @('/.env','/.env.local','/.git/config','/.aws/credentials')){Check-Get $ClientOrigin $path $ClientOrigin @(401,403,404);Check-Get $AdminOrigin $path $AdminOrigin @(401,403,404)}
Check-Get $ClientOrigin '/api/discovery/capabilities' 'https://client.zikmarket.com.evil.test' @(403)
if($AdminCredential){
    $csrf=Invoke-RestMethod "$AdminOrigin/api/admin/auth/csrf" -Headers @{Origin=$AdminOrigin} -SessionVariable auditSession -TimeoutSec 15
    $headers=@{Origin=$AdminOrigin;Referer=($AdminOrigin+'/')};$headers[$csrf.headerName]=$csrf.token
    $login=Invoke-WebRequest "$AdminOrigin/api/admin/auth/login" -Method Post -WebSession $auditSession -Headers $headers -ContentType 'application/json' -Body (@{loginId=$AdminCredential.UserName;password=$AdminCredential.GetNetworkCredential().Password}|ConvertTo-Json) -SkipHttpErrorCheck -TimeoutSec 15
    $results.Add([pscustomobject]@{url="$AdminOrigin/api/admin/auth/login";status=[int]$login.StatusCode;passed=($login.StatusCode -eq 200)})
    if($login.StatusCode -eq 200){try{
        $adminPaths=@('/api/admin/auth/me','/api/admin/agency-management/dashboard','/api/admin/agency-management/order-products','/api/admin/agency-management/warehouse/orders','/api/admin/agency-management/warehouse/receipts','/api/admin/agency-management/warehouse/carriers','/api/admin/agency-management/shipping-invoices','/api/admin/agency-management/fulfillment/inspections','/api/admin/agency-management/fulfillment/parcels','/api/admin/agency-management/fulfillment/adjustments','/api/admin/member-management/members','/api/admin/member-management/withdrawn-members','/api/admin/member-management/reward-points/members','/api/admin/member-management/reward-points/histories','/api/admin/board-management/notices','/api/admin/board-management/notice-categories','/api/admin/inquiries','/api/admin/coupons/templates','/api/admin/coupons/issued','/api/admin/web-management/main-banners','/api/admin/web-management/popups','/api/admin/web-management/other-banners','/api/admin/web-management/recommended-products','/api/admin/web-management/precautions','/api/admin/web-management/footer-copyrights','/api/admin/web-management/site-pages','/api/admin/settings-management/integrations','/api/admin/settings-management/operations','/api/admin/settings-management/admins','/api/admin/settings-management/member-grades','/api/admin/settings-management/referral-reward','/api/admin/settings-management/country-payment-methods','/api/admin/settings-management/marketplace','/api/admin/settings-management/shipping-addresses','/api/admin/settings-management/deposit-accounts','/api/admin/settings-management/registration-terms','/api/admin/settings-management/mail-address','/api/admin/settings-management/mail-templates','/api/admin/settings-management/company-info')
        $adminPaths+=@('/api/admin/agency-management/operations/orders','/api/admin/agency-management/operations/policy','/api/admin/agency-management/operations/cases','/api/admin/agency-management/operations/labels','/api/admin/agency-management/operations/scan/history','/api/admin/agency-management/operations/xlsx/template?kind=labels','/api/admin/agency-management/operations/xlsx/template?kind=references','/api/admin/agency-management/operations/xlsx/export?kind=orders')
        foreach($path in $adminPaths){Check-Get $AdminOrigin $path $AdminOrigin @(200,204) $auditSession}
        $fields=Invoke-RestMethod "$AdminOrigin/api/admin/settings-management/integrations" -WebSession $auditSession -Headers $headers -TimeoutSec 15
        $results.Add([pscustomobject]@{url='check:integration-fields';status=$fields.Count;passed=($fields.Count -eq 111)})
        $mallGroups=@($fields|Where-Object {$_.group -like '쇼핑몰 · *'}|Select-Object -ExpandProperty group -Unique).Count
        $results.Add([pscustomobject]@{url='check:shopping-search-provider-groups';status=$mallGroups;passed=($mallGroups -eq 11)})
        $lineFields=@($fields|Where-Object {$_.group -eq 'LINE 로그인'}).Count
        $results.Add([pscustomobject]@{url='check:line-login-settings';status=$lineFields;passed=($lineFields -eq 4)})
        $paymentCatalog=Invoke-RestMethod "$AdminOrigin/api/admin/settings-management/country-payment-methods/catalog" -WebSession $auditSession -Headers $headers -TimeoutSec 15
        $paymentCount=@($paymentCatalog.paymentMethods).Count
        $results.Add([pscustomobject]@{url='check:payment-method-public-catalogue';status=$paymentCount;passed=($paymentCount -eq 70)})
        $paypay=$paymentCatalog.paymentMethods|Where-Object {$_.code -eq 'P354'}
        $kakao=$paymentCatalog.paymentMethods|Where-Object {$_.code -eq 'P302'}
        $results.Add([pscustomobject]@{url='check:payment-method-country-associations';status=200;passed=(@($paypay.countries).Count -eq 1 -and $paypay.countries[0] -eq 'JP' -and @($kakao.countries).Count -eq 1 -and $kakao.countries[0] -eq 'KR')})
        $japaneseSearchFields=@($fields|Where-Object {$_.key -match 'rakuten|qoo10|amazon' -or $_.group -eq 'Rakuten'}).Count
        $results.Add([pscustomobject]@{url='check:no-japanese-shopping-api-settings';status=$japaneseSearchFields;passed=($japaneseSearchFields -eq 0)})
        $exposed=@($fields|Where-Object {$_.secret -and $_.value}).Count
        $results.Add([pscustomobject]@{url='check:secret-values-exposed';status=$exposed;passed=($exposed -eq 0)})
    }finally{
        $csrf=Invoke-RestMethod "$AdminOrigin/api/admin/auth/csrf" -WebSession $auditSession -Headers @{Origin=$AdminOrigin} -TimeoutSec 15
        $headers[$csrf.headerName]=$csrf.token
        $null=Invoke-WebRequest "$AdminOrigin/api/admin/auth/logout" -Method Post -WebSession $auditSession -Headers $headers -TimeoutSec 15
    }}
}
$workspace=(Resolve-Path $PSScriptRoot).Path|Split-Path -Parent
$resolved=[IO.Path]::GetFullPath((Join-Path $workspace $ReportPath))
if(-not $resolved.StartsWith($workspace+[IO.Path]::DirectorySeparatorChar,[StringComparison]::OrdinalIgnoreCase)){throw '보고서는 zik00 내부에만 저장할 수 있습니다.'}
[void][IO.Directory]::CreateDirectory((Split-Path $resolved -Parent))
$report=[pscustomobject]@{checkedAt=[DateTimeOffset]::Now.ToString('o');total=$results.Count;failed=@($results|Where-Object {-not $_.passed}).Count;results=@($results.ToArray())}
[IO.File]::WriteAllText($resolved,($report|ConvertTo-Json -Depth 5))
Write-Output "SMOKE total=$($report.total) failed=$($report.failed)"
if($report.failed -gt 0){exit 1}
