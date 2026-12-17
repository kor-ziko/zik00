# 연결 준비·실행·백업·모바일 점검 안내

## 1. 관리자 연결 준비 안내

환경설정 → **서비스 연결 설정**에서 왼쪽 서비스를 선택하면 오른쪽의 **연결 준비·확인 방법**을 볼 수 있습니다.

- 키 발급·개발자 콘솔·공식 문서 링크
- 서비스별 준비할 값과 확인 순서
- Google·카카오·네이버·LINE Callback 주소와 복사 버튼. 저장된 Callback이 있으면 그 주소를 사용합니다.
- 실제 메일 발송·유료 API·결제/환불 등 확인 방법과 적용 범위

대상은 로그인 4종, Eximbay, 메일, 카카오/LINE 상담, 환율/세관, OpenAI, 한국 쇼핑몰 검색·제휴 검색, Brave, Browserless, Delivery Tracker, 사용량 설정입니다. 일본 쇼핑몰 검색 API는 제거했습니다. ‘설정 있음’은 값 등록 상태이며 업체 승인·실제 호출 성공을 뜻하지 않습니다. 공식 콘솔에서 인증키를 발급하는 작업이나 업체 계약을 이 프로그램이 대신하지는 않습니다.

## 2. 실행·종료 도구

zik00 루트의 PowerShell에서 실행합니다.

```powershell
# 세 서비스 상태
.\scripts\services.ps1 -Action Status

# 한 번에 시작. 이미 실행 중인 zik00 서비스는 중복 실행하지 않음
.\scripts\services.ps1 -Action Start

# 중지 / 재시작
.\scripts\services.ps1 -Action Stop
.\scripts\services.ps1 -Action Restart

# 하나만 관리
.\scripts\services.ps1 -Action Restart -Service Backend
.\scripts\services.ps1 -Action Stop -Service Client
.\scripts\services.ps1 -Action Start -Service Admin

# 실제 실행 없이 계획 확인
.\scripts\services.ps1 -Action Restart -Plan

# 백엔드를 명시적으로 다시 빌드하고 시작
.\scripts\services.ps1 -Action Restart -Service Backend -BuildBackend
```

`-Service`는 All/Backend/Client/Admin입니다. 포트는 8080/5174/5173이며, 도구는 이 폴더의 Java/Vite 명령인지 확인한 프로세스만 종료합니다. 다른 프로그램이 포트를 사용하면 그 프로그램을 종료하지 않고 알립니다. 실행 창은 숨김이며 로그와 PID 기록은 `.codex_tmp/services/`에 있습니다. 관리 중인 프로세스는 있으나 포트를 열지 못한 상태도 표시합니다.

백엔드는 실행 JAR가 없거나 `src/main`이 더 새로우면 bootJar를 만들고 실행합니다. Gradle 설정만 바꾼 경우에는 `-BuildBackend`를 사용하세요. JDK 26과 Node.js, 각 프런트의 설치된 의존성이 필요합니다. 의존성이 없다면 해당 프런트 폴더에서 `npm ci`를 직접 실행합니다. 최초 빌드의 의존성 다운로드에는 인터넷이 필요할 수 있습니다.

이 도구는 MySQL·Redis·Cloudflare 터널을 설치하거나 대신 실행하지 않습니다. DB·Redis가 실행되어 있어야 하며 도메인 접속에는 기존 터널이 필요합니다. `.env` 수정 후에는 백엔드를 재시작합니다. Vite 개발 서버와 프로덕션 배포는 별개이며 배포에는 각 프런트 `npm run build` 결과를 사용합니다.

브라우저 주소는 사용자 `http://127.0.0.1:5174`, 관리자 `http://127.0.0.1:5173`입니다. 도메인은 `https://client.zikmarket.com`과 `https://admin.zikmarket.com`입니다.

## 3. 암호화 백업과 격리 복구

Node.js와 MySQL 8의 `mysql.exe`·`mysqldump.exe`가 필요합니다. 기본 설치 폴더를 자동 사용하며 다른 설치 위치는 다음과 같이 지정합니다.

```powershell
$env:MYSQL_BIN_DIR='C:\Program Files\MySQL\MySQL Server 8.0\bin'
node scripts/backup.mjs backup
```

DB 연결은 기존 `.env`와 프로세스 환경의 `SPRING_DATASOURCE_*` 값을 사용합니다. 비밀번호를 실행 인자·로그·보고서에 넣지 않습니다. 백업은 DB 기본 테이블과 `SHOP_INQUIRY_IMAGE_DIR`/`SHOP_HOMEPAGE_IMAGE_DIR`의 파일을 포함합니다. 이미지가 DB에 저장된 경우 SQL 백업에 포함됩니다. 원격 이미지 URL의 파일 자체는 다운로드하지 않습니다.

백업 결과에는 다음 상대 경로가 출력됩니다.

- `.codex_tmp/backups/<고유이름>.zkb`: 압축 후 AES-256-GCM으로 암호화한 백업
- `.codex_tmp/backup-keys/<고유이름>.key`: 해당 백업만 여는 별도 32바이트 키

폴더·파일은 현재 Windows 사용자와 SYSTEM만 접근하도록 만들며 Git에서 제외됩니다. 백업과 키를 잃으면 복구할 수 없습니다. 같은 PC에만 두면 PC 장애에 대비할 수 없으므로 운영자는 백업·키·원래 환경 설정을 별도의 안전한 저장소/매체에 보관해야 합니다. 키는 백업과 분리해 보관합니다. 이 작업에서 외부 저장소로 비밀 자료를 전송하지 않았습니다.

`.env`·JWT/PII 키와 Redis 세션은 백업에 복사하지 않습니다. DB 속 개인정보·연결 설정을 복호화하려면 원래 PII 키가 필요하며, 현재 PII 키 지문이 백업과 다르면 복구를 중단합니다. 재해 복구 후의 기존 인증 세션 정리는 별도 운영 절차입니다. 다른 앱의 Redis 데이터를 지우는 FLUSHALL은 사용하지 마세요.

### 무결성 검사

출력된 archive/key 경로를 그대로 사용합니다.

```powershell
node scripts/backup.mjs verify '.codex_tmp/backups/<이름>.zkb' '.codex_tmp/backup-keys/<이름>.key'
```

잘못된 키·변조 파일은 인증 단계에서 거부하며 DB를 변경하지 않습니다. 경로 탈출·중복 파일도 검사하며 최대 100,000개 파일·20GB 범위를 지원합니다. 검사에 사용한 평문 임시 파일은 정리합니다. 비정상 종료로 .codex_tmp/backup.lock이 남으면 기록된 PID의 실행 여부를 확인한 뒤 잠금을 정리합니다.

### 검증 DB로 복원

```powershell
node scripts/backup.mjs restore '.codex_tmp/backups/<이름>.zkb' '.codex_tmp/backup-keys/<이름>.key'
```

항상 새로운 `zik00_restore_<고유값>` DB를 만듭니다. **기존 운영 DB 이름을 입력하거나 덮어쓰는 옵션은 없습니다.** 새 DB 생성 권한이 필요합니다. 복구 후 전체 테이블 이름·행 수·체크섬과 파일 SHA-256을 비교합니다. 복구 업로드는 `.codex_tmp/restores/<고유값>/uploads/` 아래의 inquiries/homepage로 분리합니다. 운영 업로드 폴더에 덮어쓰지 않습니다. 검증 실패 시 만들어진 검증 DB/자료는 조사할 수 있도록 남습니다.

현재 도구는 이 앱에서 사용하는 InnoDB 기본 테이블을 지원합니다. 뷰·트리거·루틴·이벤트 또는 다른 엔진이 발견되면 누락된 백업을 만들지 않고 중단합니다. 일반 파일이 아닌 업로드와 zik00 외부 업로드 경로도 자동으로 복사하지 않습니다. 백업 전후 DB·파일 변경이 감지되면 실패 처리하므로, 안정적인 백업에는 쓰기 작업을 잠시 멈추는 것이 좋습니다. DB와 파일 시스템을 아우르는 원자적 스냅샷은 아닙니다.

### 실제 장애에서의 전환 순서

1. 쓰기 작업을 멈추고 서비스 상태·로그를 기록합니다. 기존 DB·업로드·환경 설정을 보존합니다.
2. 검증된 백업과 별도 키, 원래 PII 키·필요한 환경 설정을 확보합니다.
3. 위 restore 명령으로 새 DB와 별도 업로드에 복구하고 `verified:true`를 확인합니다.
4. 담당자가 새 검증 DB의 회원·주문·결제 내역과 파일을 확인합니다. PG 업체의 실제 승인/환불 내역은 DB를 과거로 복원해도 되돌아가지 않으므로 대사해야 합니다.
5. 운영 전환을 결정한 경우에만 `.env`의 DB URL을 검증된 새 DB로, 두 업로드 경로를 복구된 각 폴더로 지정합니다. 원래 암호화 키를 유지합니다. 해당 앱 인증 세션의 만료/폐기와 재로그인도 준비합니다.
6. 백엔드를 재시작하고 사용자·관리자·소유권·이미지·검색·주문 상태를 점검한 뒤 쓰기를 재개합니다. 실패하면 보존한 기존 DB/업로드 설정으로 되돌립니다.

테스트 명령은 `node scripts/test-backup.mjs`입니다. 임시 데이터로 암호화 바이너리/한글 파일 왕복, 키 오류, 변조, 경로 탈출, 환경 설정 파싱을 확인합니다.

## 4. 모바일 변경과 검증

- 긴 상품명·URL·송장·오류·배송 이력의 줄바꿈과 카드/입력의 가로 넘침 수정
- 320px에서 전역 최소 너비 때문에 생기던 가로 스크롤 수정
- 모바일 입력 글자 16px·입력/주요 조작 44px 이상, 하단 메뉴의 안전 영역과 콘텐츠 여백 확보
- 긴 옵션·금액·비교 창·배너 조작 버튼 대응
- 배송 상태를 읽을 수 있는 한국어/일본어로 표시하고 잘못된 시간은 미확인으로 표시
- 관리자 서비스 목록의 그리드 최소 너비 문제 수정 및 작은 화면의 메뉴 고정 해제

긴 테스트 데이터 화면은 `node scripts/mobile-fixture.mjs`로 띄운 `http://127.0.0.1:5299/`입니다. DB/API를 호출하지 않고 실제 CSS로 상품명·옵션·오류·배송 이력을 검증합니다. 검증 후 종료합니다. 이 페이지는 고객 사이트나 프로덕션 빌드에 추가되지 않습니다.

## 2026-12-16 검증 기록

- 관리자 실제 로그인 후 Google/OpenAI 서비스별 발급 링크·준비 항목·콜백/순서 안내 표시 확인
- 백엔드·사용자·관리자 실제 Stop→Start, 이미 실행된 서비스 재시작 방지, 상태 조회 확인
- 현재 DB 44개 테이블 암호화 백업→인증 검사→새 검증 DB 복원, 전체 행 수·체크섬 일치. 당시 로컬 업로드 파일은 없었으며 파일 복구는 한글 이름/바이너리 테스트로 별도 검증
- 검증 DB: `zik00_restore_1797347656031_c0a6cd67` (운영 전환하지 않고 검증용으로 유지)
- 긴 데이터 화면 320/360/390/412px에서 document scrollWidth=clientWidth, 입력 16px/높이 44px 이상 확인. 하단 버튼이 고정 메뉴보다 위에 표시되는 것 확인
- 사용자·관리자 빌드, 사용자 검색/배너/이미지/배송 표기 테스트 통과
- 서비스 재시작 후 실제 도메인 66개 조건 점검 통과

실제 모바일 기기의 카메라·키보드·Safari 동작이나 외부 업체 결제/환불/메일까지 실행한 검증은 아닙니다. 최신 변경 사항과 외부 인증 정보·계약이 필요한 항목은 [업데이트 내역](update.md)에 정리했습니다.
