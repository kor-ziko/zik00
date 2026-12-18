import {uiText} from "../../i18n/text";
import { useEffect, useRef, useState } from 'react';
import LoaderCircle from 'lucide-react/dist/esm/icons/loader-circle.js';
import { completeOAuthLogin } from '../../api/auth';
import { consumeLoginDestination } from '../../auth/authNavigation';
import AuthShell from './AuthShell';

function OAuthCallbackPage() {
  const [error, setError] = useState('');
  const started = useRef(false);

  useEffect(() => {
    if (started.current) return;
    started.current = true;
    const code = new URLSearchParams(window.location.hash.slice(1)).get('code');
    window.history.replaceState({}, '', window.location.pathname);
    if (!code) {
      setError(uiText("소셜 로그인 완료 코드가 없습니다. 로그인을 다시 시작해주세요."));
      return;
    }
    completeOAuthLogin(code)
      .then((result) => {
        const destination = result.destination === '/'
          ? consumeLoginDestination() ?? result.destination
          : result.destination;
        window.history.replaceState({}, '', destination);
        window.dispatchEvent(new PopStateEvent('popstate'));
      })
      .catch(() => setError(uiText("소셜 로그인을 완료하지 못했습니다. 완료 코드 만료 또는 쿠키 차단 여부를 확인하고 로그인을 다시 시작해주세요.")));
  }, []);

  return <AuthShell><main className="auth-container oauth-callback-page">
    {error ? <><h1>{uiText("로그인 실패")}</h1><p className="form-alert" role="alert">{uiText(error)}</p><a href="/login">{uiText("로그인으로 돌아가기")}</a></> : <><LoaderCircle className="spin" /><h1>{uiText("소셜 로그인 처리 중")}</h1><p>{uiText("안전한 로그인 정보를 확인하고 있습니다.")}</p></>}
  </main></AuthShell>;
}

export default OAuthCallbackPage;
