import { SettingsEntryPage } from '../SettingsEntryPage';

export function ReferralRewardPage() {
  return <SettingsEntryPage config={{
    endpoint: 'referral-reward', title: '추천인 수익 설정',
    description: '신규 회원이 추천인 아이디를 입력했을 때 추천인에게 지급할 포인트를 설정합니다.',
    itemName: '추천 보상', codeLabel: '설정 코드', nameLabel: '설정명', singleton: true,
    fields: [{ key: 'rewardPoint', label: '추천 보상 포인트', type: 'number', required: true, min: 0, max: 1000000, placeholder: '0' }],
  }} />;
}
