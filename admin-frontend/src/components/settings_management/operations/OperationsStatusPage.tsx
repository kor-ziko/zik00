import {ComparisonReviewPanel} from './ComparisonReviewPanel';
import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { getOperationsStatus, type OperationsStatus } from '../../../api/settingsManagement';
import { SettingsPageHeader } from '../SettingsManagementNav';

const providers: Record<string, string> = { google: 'Google', kakao: '카카오', naver: '네이버', line: 'LINE' };
const operations = [
  ['검수·구매대행 요율·예상 배송비·카카오톡', '엔화 수수료, 배송비 기준과 고객센터 주소', '/admin/settings/marketplace'],
  ['한국 상품 구매 요청 확인', '한국 상품·옵션·결제 내역 확인 및 고객 안내', '/admin/agency/order-products'],
  ['주문·배송·결제', '주문상품과 배송 진행, 결제 내역 관리', '/admin/agency/dashboard'],
  ['국가별 결제수단', 'PG에서 활성화된 수단 중 국가별 노출 관리', '/admin/settings/country-payment-methods'],
  ['회원·포인트', '회원 정보, 탈퇴 회원, 포인트 내역', '/admin/members/list'],
  ['회원등급·적립·할인 기준', '등급 기준과 비용 계산에 표시되는 할인율', '/admin/settings/member-grades'],
  ['쿠폰·추천인 보상', '쿠폰 발급과 추천인 보상 기준', '/admin/coupons'],
  ['공지·월간 출고 안내', '공지 등록 시 출고스케줄 분류 확인', '/admin/boards/notices'],
  ['이용 후기·1:1 문의', '후기 관리와 회원 문의 답변', '/admin/boards/inquiries'],
  ['홈 배너·팝업·추천', '한국 상품 배너 적용, 노출 순서·기간과 연결 URL', '/admin/homepage/main-banners'],
  ['서비스 소개', '대표 안내, 이용 절차, 운영 기준', '/admin/homepage/service-intro'],
  ['약관·개인정보처리방침·유의사항', '공개 문서와 가입 동의 문구, 대행 유형별 안내', '/admin/homepage/terms'],
  ['업체 정보·하단 문구', '공개 연락처와 푸터 문구 관리', '/admin/settings/company-info'],
  ['회원가입 메일·발송 계정', '메일 제목·본문·발신 설정과 발송 상태', '/admin/settings/mail'],
] as const;

export function OperationsStatusPage() {
  const [status, setStatus] = useState<OperationsStatus | null>(null);
  const [error, setError] = useState('');
  useEffect(() => {
    let active = true;
    getOperationsStatus().then(value => { if (active) setStatus(value); })
      .catch((reason: Error) => { if (active) setError(reason.message); });
    return () => { active = false; };
  }, []);

  return <section className="admin-page">
    <SettingsPageHeader title="서비스 상태·연결 점검" />
    <div className="settings-editor">
      <h2>서버 연동 설정 상태</h2>
      <p>서버의 설정 여부를 표시합니다. 실제 로그인·결제 승인 여부는 운영 환경에서 확인하세요.</p>
      {error && <p role="alert">{error}</p>}
      {status ? <ul>
        {status.loginProviders.map(provider => <li key={provider.id}>
          {providers[provider.id]} 로그인 · {provider.configured ? '설정 있음' : '설정 필요'}
          <div>업체 콘솔 등록 주소: <code>{provider.expectedCallbackUrl}</code></div>
          {provider.configured && !provider.callbackMatches && <p role="alert">현재 Callback이 고객 도메인과 다릅니다. 서비스 연결 설정의 Callback 주소를 확인하세요.</p>}
        </li>)}
        <li>Eximbay · {status.paymentConfigured ? (status.paymentTestMode ? '테스트 설정' : '운영 설정') : '설정 필요'}</li>
      </ul> : !error && <p role="status">설정을 확인하는 중입니다.</p>}
      <p>설정 있음은 인증 성공을 뜻하지 않습니다. Google은 OAuth 동의 화면·테스트 사용자, 카카오는 카카오 로그인 활성화·이메일 동의 항목, 네이버는 서비스 검수·이메일 제공 권한을 업체 콘솔에서 확인하세요. 로그인 실패 시 화면의 원인 안내와 서버의 Social login failed 분류를 확인하세요.</p>
      <h2>AI·상품·배송 연동</h2><Link to="/admin/settings/integrations">서비스 연결 설정</Link><ul>{Object.entries(status?.integrations||{}).map(([name,configured])=><li key={name}>{name} · {configured?'설정 있음 (실제 응답 확인 필요)':'설정 필요'}</li>)}</ul><p>서비스 연결 설정 메뉴에서 키와 URL을 저장하면 재시작 없이 적용됩니다. 기존 환경변수는 초기값으로 사용합니다. 비밀키는 응답에 반환하지 않습니다.</p><ComparisonReviewPanel/>
      <h2>관리 메뉴</h2>
      <ul>{operations.map(([title, description, path]) => <li key={title}>
        <Link to={path}>{title}</Link> · {description}
      </li>)}</ul>
      <h2>별도 연동이 필요한 기능</h2>
      <ul>
        <li>자동구매·자동 입찰은 구현하지 않습니다. 실제 판매처 구매는 관리자가 수동 처리합니다.</li>
        <li>한국 창고 입고에는 판매처 트래킹번호를 사용하고, 일본행 출고에는 실제 국제배송 운송장을 등록합니다. 한국 상품을 일본으로 발송하는 흐름만 제공합니다.</li>
        <li>조조타운·GU 등 공개 목록 조회는 원본 사이트의 접근 허용 상태에 따라 달라집니다.</li>
        <li>소셜 로그인과 결제 인증 정보는 서버 설정에서 관리합니다.</li>
      </ul>
    </div>
  </section>;
}
