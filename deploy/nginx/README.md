# Nginx 배포

이 설정은 Windows 서버의 현재 저장소 경로를 기준으로 한다.

## 1. 사전 준비

- `client.zikmarket.com`, `admin.zikmarket.com` DNS를 서버 공인 IP로 연결한다.
- 공유기에서 TCP 443을 서버의 TCP 443으로 포트포워딩한다.
- HTTP를 HTTPS로 전환하려면 TCP 80도 같은 방식으로 연결한다.
- Cloudflare Origin 인증서 또는 공인 인증서를 아래 위치에 둔다.
  - `C:\nginx\ssl\zikmarket.com.pem`
  - `C:\nginx\ssl\zikmarket.com.key`

인증서는 `client.zikmarket.com`과 `admin.zikmarket.com`을 모두 포함해야 한다.
Cloudflare Origin 인증서를 사용하면 두 DNS 레코드는 프록시(주황색 구름) 상태여야 하며,
Cloudflare SSL/TLS 암호화 모드는 `전체(엄격)`으로 설정한다.

## 2. 프론트엔드 빌드

```powershell
Set-Location C:\Users\ydy48\OneDrive\Desktop\zik00\client-frontend
npm run build

Set-Location C:\Users\ydy48\OneDrive\Desktop\zik00\admin-frontend
npm run build
```

## 3. Nginx 설정 적용

`deploy\nginx\nginx.conf`를 `C:\nginx\conf\nginx.conf`로 복사하고,
`deploy\nginx\proxy_params.conf`를 `C:\nginx\conf\proxy_params.conf`로 복사한다.

```powershell
Set-Location C:\nginx
.\nginx.exe -t
.\nginx.exe -s reload
```

Nginx가 실행 중이 아니라면 마지막 명령 대신 `.\nginx.exe`를 실행한다.

## 4. Spring Boot 운영값

프로젝트 루트 `.env`에 다음 값을 적용한 뒤 Spring Boot를 다시 시작한다.

```properties
SESSION_COOKIE_SECURE=true
JWT_COOKIE_SECURE=true
SHOP_FRONTEND_BASE_URL=https://client.zikmarket.com
SHOP_ADMIN_BASE_URL=https://admin.zikmarket.com
SHOP_ALLOWED_ORIGIN_PATTERNS=
GOOGLE_REDIRECT_URI=https://client.zikmarket.com/login/oauth2/code/google
KAKAO_REDIRECT_URI=https://client.zikmarket.com/login/oauth2/code/kakao
LINE_REDIRECT_URI=https://client.zikmarket.com/login/oauth2/code/line
EXIMBAY_CALLBACK_BASE_URL=https://client.zikmarket.com
EXIMBAY_CLIENT_BASE_URL=https://client.zikmarket.com
```

Google과 Kakao 개발자 콘솔에도 동일한 HTTPS 콜백 주소가 등록되어 있어야 한다.

## 5. 확인

```powershell
curl.exe -I https://client.zikmarket.com
curl.exe -I https://admin.zikmarket.com
curl.exe https://client.zikmarket.com/api/client-context
```

Spring Boot의 8080 포트와 Vite의 5173, 5174 포트는 공유기에서 외부로 열지 않는다.
