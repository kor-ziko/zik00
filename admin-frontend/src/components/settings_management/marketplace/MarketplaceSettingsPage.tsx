import { SettingsEntryPage } from '../SettingsEntryPage';

export function MarketplaceSettingsPage() {
  return <SettingsEntryPage config={{
    endpoint: 'marketplace', title: '구매대행 설정', itemName: '구매대행 설정',
    description: '메루카리와 야후옥션의 안내 수수료와 고객센터 채널을 설정합니다.',
    codeLabel: '설정 코드', nameLabel: '관리용 이름', fixedCode: 'marketplace', singleton: true,
    fields: [
      { key: 'standardInspectionFee', label: '일반 검수 (엔)', type: 'number', min: 0, max: 99999999, placeholder: '비우면 서버 기본값' },
      { key: 'photoInspectionFee', label: '사진 검수 (엔)', type: 'number', min: 0, max: 99999999, placeholder: '비우면 서버 기본값' },
      { key: 'remittanceFee', label: '송금 수수료 (엔)', type: 'number', min: 0, max: 99999999, placeholder: '비우면 서버 기본값' },
      { key: 'manualPurchaseFee', label: '메모 확인 구매 수수료 (엔)', type: 'number', min: 0, max: 99999999, placeholder: '비우면 서버 기본값' },
      { key: 'agencyFeePercent', label: '구매대행 요율 (%) · 견적 및 신규 결제', type: 'number', min: 0, max: 100, step: '0.0001', placeholder: '비우면 서버 기본값' },
      { key: 'estimatedJapanShippingJpy', label: '일본 현지 배송비 기본 예상액 (엔)', type: 'number', min: 0, max: 99999999, placeholder: '비우면 서버 기본값' },
      { key: 'koreaShippingKrw', label: '한국 국내 배송비 (원)', type: 'number', min: 0, max: 99999999, placeholder: '비우면 서버 기본값' },
      { key: 'kakaoChannelUrl', label: '카카오톡 채널 주소', placeholder: 'https://pf.kakao.com/_채널ID' },
    ],
  }}/>;
}
