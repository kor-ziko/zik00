import { SettingsEntryPage } from '../SettingsEntryPage';

export function MarketplaceSettingsPage() {
  return <SettingsEntryPage config={{
    endpoint: 'marketplace', title: '구매대행 설정', itemName: '구매대행 설정',
    description: '한국 상품 구매대행의 검수·대행 수수료와 한국 창고 입고 비용·고객센터를 설정합니다. 일본 배송비는 주문별 실측 정산에서 확정합니다.',
    codeLabel: '설정 코드', nameLabel: '관리용 이름', fixedCode: 'marketplace', singleton: true,
    fields: [
      { key: 'standardInspectionFee', label: '일반 검수 (엔)', type: 'number', min: 0, max: 99999999, placeholder: '비우면 서버 기본값' },
      { key: 'photoInspectionFee', label: '사진 검수 (엔)', type: 'number', min: 0, max: 99999999, placeholder: '비우면 서버 기본값' },
      { key: 'agencyFeePercent', label: '구매대행 요율 (%) · 견적 및 신규 결제', type: 'number', min: 0, max: 100, step: '0.0001', placeholder: '비우면 서버 기본값' },
      { key: 'koreaShippingKrw', label: '한국 국내 배송비 (원)', type: 'number', min: 0, max: 99999999, placeholder: '비우면 서버 기본값' },
      { key: 'kakaoChannelUrl', label: '카카오톡 채널 주소', placeholder: 'https://pf.kakao.com/_채널ID' },
    ],
  }}/>;
}
