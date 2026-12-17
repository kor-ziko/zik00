export function loginFailureMessage(reason: string | null): string {
  switch (reason) {
    case 'oauth-session': return '로그인 세션이 만료되었거나 브라우저 쿠키가 전달되지 않았습니다. 같은 브라우저에서 로그인을 다시 시작해주세요.';
    case 'oauth-denied': return '소셜 계정의 로그인 동의가 취소되었습니다. 필요한 권한에 동의하고 다시 시도해주세요.';
    case 'oauth-configuration': return '소셜 로그인 연결 설정을 확인해야 합니다. 관리자에게 로그인 업체의 Callback 주소와 앱 권한 확인을 요청해주세요.';
    case 'oauth-provider': return '소셜 인증 서버와 통신하지 못했습니다. 잠시 후 다시 시도하고 문제가 계속되면 관리자에게 문의해주세요.';
    case 'oauth-token': return '소셜 인증 정보를 검증하지 못했습니다. 로그인을 다시 시작하고 문제가 계속되면 관리자에게 문의해주세요.';
    default: return '소셜 로그인에 실패했습니다. 다시 시도하고 문제가 계속되면 관리자에게 문의해주세요.';
  }
}
