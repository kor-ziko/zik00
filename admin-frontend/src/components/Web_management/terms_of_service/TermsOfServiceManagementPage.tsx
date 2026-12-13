import { SettingsEntryPage } from '../../settings_management/SettingsEntryPage';

export function TermsOfServiceManagementPage() {
  return <SettingsEntryPage config={{
    endpoint: 'registration-terms', title: '이용약관 관리',
    description: '사용자 홈페이지에 공개되는 서비스 이용약관을 관리합니다.',
    itemName: '이용약관', codeLabel: '문서 코드', nameLabel: '문서 제목',
    contentLabel: '이용약관 본문', contentRequired: true, singleton: true,
    fixedCode: 'termsOfService', managementArea: 'homepage',
    fields: [
      { key: 'shortTitle', label: '문서 구분명', required: true, placeholder: '이용약관' },
      { key: 'consentLabel', label: '회원가입 동의 문구', required: true, placeholder: '이용약관에 동의함' },
      { key: 'requirement', label: '필수 여부', type: 'select', required: true, placeholder: '필수 여부를 선택하세요', options: [['REQUIRED', '필수'], ['OPTIONAL', '선택']] },
    ],
  }}/>;
}
