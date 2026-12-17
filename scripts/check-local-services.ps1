param(
    [string]$AdminOrigin = 'https://admin.zikmarket.com',
    [string]$ClientOrigin = 'https://client.zikmarket.com'
)
$ErrorActionPreference = 'Stop'
$checks = @(
    @{ Name = '관리자 화면'; Url = 'http://127.0.0.1:5173/admin/login' },
    @{ Name = '백엔드 로그인 API'; Url = 'http://127.0.0.1:8080/api/admin/auth/csrf' },
    @{ Name = '도메인 로그인 API'; Url = "$AdminOrigin/api/admin/auth/csrf" },
    @{ Name = '사용자 로컬 검색 API'; Url = 'http://127.0.0.1:8080/api/discovery/capabilities'; Origin = $ClientOrigin },
    @{ Name = '사용자 도메인 검색 API'; Url = "$ClientOrigin/api/discovery/capabilities"; Origin = $ClientOrigin }
)
$statusCodes = @{}
foreach ($check in $checks) {
    try {
        $origin = if ($check.Origin) { $check.Origin } else { $AdminOrigin }
        $result = Invoke-WebRequest -Uri $check.Url -Headers @{ Origin=$origin; Referer="$origin/" } -TimeoutSec 10 -UseBasicParsing
        $statusCodes[$check.Name] = [int]$result.StatusCode
        Write-Output "$($check.Name): HTTP $([int]$result.StatusCode)"
        if ($check.Name -eq '사용자 도메인 검색 API') {
            $capabilities = $result.Content | ConvertFrom-Json
            Write-Output "검색 설정: AI=$($capabilities.ai), 외부 검색=$($capabilities.liveSearch), 페이지 렌더링=$($capabilities.rendering) (설정 여부이며 실제 호출 성공 여부는 별도 확인)"
        }
    } catch {
        $response = $_.Exception.Response
        if ($response) { Write-Output "$($check.Name): HTTP $([int]$response.StatusCode)" }
        else { Write-Output "$($check.Name): 연결 실패" }
    }
}
if ($statusCodes['백엔드 로그인 API'] -ne 200) {
    Write-Output '8080 연결 실패: 백엔드 터미널의 시작 오류를 확인하고 .\gradlew.bat bootRun을 직접 실행하세요.'
} elseif ($statusCodes['도메인 로그인 API'] -ne 200) {
    Write-Output '로컬 API는 정상입니다. 도메인 오류라면 터널의 API 대상 http://127.0.0.1:8080 연결을 확인하세요.'
} else {
    Write-Output '로컬·도메인 로그인 준비 API 연결이 정상입니다.'
}
if ($statusCodes['사용자 로컬 검색 API'] -ne 200) {
    Write-Output '사용자 출처 차단 또는 백엔드 연결 실패: SHOP_FRONTEND_BASE_URL을 확인하고 설정 변경 후 백엔드를 직접 재시작하세요.'
} elseif ($statusCodes['사용자 도메인 검색 API'] -ne 200) {
    Write-Output '사용자 로컬 API는 정상입니다. 사용자 도메인의 터널·프록시 API 경로를 확인하세요.'
}
Write-Output '이 점검은 서버·터널을 시작하거나 중지하지 않으며 인증 토큰을 출력하지 않습니다.'
