import ArrowRight from 'lucide-react/dist/esm/icons/arrow-right.js';
import BadgeCheck from 'lucide-react/dist/esm/icons/badge-check.js';
import PackageCheck from 'lucide-react/dist/esm/icons/package-check.js';
import ShieldCheck from 'lucide-react/dist/esm/icons/shield-check.js';
import { rememberLoginDestination, safeReturnTo } from '../../auth/authNavigation';
import AuthShell from './AuthShell';
import { loginFailureMessage } from '../../auth/loginFailure';
import { useEffect, useState } from 'react';

const benefits = [
  { icon: PackageCheck, title: '주문부터 배송까지', body: '구매 내역과 일본 배송 현황을 한곳에서 확인해요.' },
  { icon: BadgeCheck, title: '회원 전용 혜택', body: '쿠폰과 적립금, 개인화된 상품 추천을 받아보세요.' },
  { icon: ShieldCheck, title: '안전한 소셜 인증', body: '별도 비밀번호 없이 소셜 계정으로 안전하게 시작해요.' },
];

function LoginPage() {
  const [providers, setProviders] = useState<Array<{id: string; available: boolean}> | null>(null);
  const [providerError, setProviderError] = useState(false);
  useEffect(() => {
    let active = true;
    fetch('/api/auth/providers', {credentials: 'include', cache: 'no-store', signal: AbortSignal.timeout(12000)})
      .then(async response => { if (!response.ok) throw new Error(); return response.json() as Promise<Array<{id: string; available: boolean}>>; })
      .then(value => {
        if (!Array.isArray(value) || value.length !== 4 || new Set(value.map(provider => provider?.id)).size !== 4 || value.some(provider => !['google','kakao','naver','line'].includes(provider?.id) || typeof provider.available !== 'boolean')) throw new Error();
        if (active) setProviders(value);
      }).catch(() => { if (active) setProviderError(true); });
    return () => { active = false; };
  }, []);
  const available = (id: string) => providers?.some(provider => provider.id === id && provider.available) ?? false;
  const params = new URLSearchParams(window.location.search);
  const hasError = params.has('error');
  const loggedOut = params.has('logout');
  const sessionExpired = params.has('expired');
  const registrationExpired = params.get('reason') === 'registration-expired';
  const oauthEmailMissing = params.get('reason') === 'oauth-email-missing';
  const returnTo = safeReturnTo(params.get('returnTo'));
  const rememberDestination = () => rememberLoginDestination(returnTo);

  return (
    <AuthShell>
      <main className="auth-container login-layout">
        <section className="login-story" aria-labelledby="login-story-title">
          <p className="auth-kicker">WELCOME TO ZIK:00</p>
          <h1 id="login-story-title">한국 쇼핑을<br /><em>더 가까운 일상</em>으로.</h1>
          <p className="login-story-copy">
            좋아하는 한국 상품을 찾고, 주문하고, 일본에서 받아보는 모든 과정을 한 계정으로 관리하세요.
          </p>
          <div className="login-benefits">
            {benefits.map(({ icon: Icon, title, body }) => (
              <article key={title}>
                <span><Icon size={22} strokeWidth={1.8} aria-hidden="true" /></span>
                <div><strong>{title}</strong><p>{body}</p></div>
              </article>
            ))}
          </div>
        </section>

        <section className="login-panel" aria-labelledby="login-title">
          <div className="login-panel-accent" aria-hidden="true"><span /><span /><span /></div>
          <p className="auth-kicker">MEMBER LOGIN</p>
          <h2 id="login-title">로그인</h2>
          <p className="login-panel-copy">소셜 계정으로 빠르고 간편하게 시작할 수 있습니다.</p>
          {!providers && !providerError && <p role="status">로그인 연결 상태를 확인하고 있습니다.</p>}
          {providerError && <p className="form-alert" role="alert">로그인 서버에 연결하지 못했습니다. <button type="button" onClick={() => window.location.reload()}>다시 확인</button></p>}
          {providers && !providers.some(provider => provider.available) && <p className="form-alert" role="alert">현재 사용 가능한 소셜 로그인이 없습니다. 관리자에게 문의해주세요.</p>}
          {hasError && !oauthEmailMissing && !registrationExpired && <p className="form-alert" role="alert">{loginFailureMessage(params.get('reason'))}</p>}
          {registrationExpired && (
            <p className="form-alert" role="alert">
              가입 가능 시간이 만료되었거나 이미 처리된 요청입니다. 소셜 로그인을 다시 진행해주세요.
            </p>
          )}
          {oauthEmailMissing && (
            <p className="form-alert" role="alert">
              소셜 계정에서 이메일을 제공받지 못했습니다. 계정에 이메일을 등록하고 이메일 제공에 동의해주세요.
            </p>
          )}
          {loggedOut && <p className="form-notice" role="status">로그아웃되었습니다.</p>}
          {sessionExpired && (
            <p className="form-notice" role="status">
              로그인 세션이 만료되었습니다. 다시 로그인해주세요.
            </p>
          )}
          <a className="google-login-button" href={available('google') ? '/oauth2/authorization/google' : undefined} aria-disabled={!available('google')} onClick={available('google') ? rememberDestination : event => event.preventDefault()}>
            <span className="google-mark" aria-hidden="true">G</span>
            <span>Google로 계속하기</span>
            <ArrowRight size={19} aria-hidden="true" />
          </a>
          <div className="social-login-buttons">
            <a className="social-login-button kakao" href={available('kakao') ? '/oauth2/authorization/kakao' : undefined} aria-disabled={!available('kakao')} onClick={available('kakao') ? rememberDestination : event => event.preventDefault()}>
              <span className="social-login-mark" aria-hidden="true">K</span>
              <span>Kakao로 계속하기</span>
              <ArrowRight size={19} aria-hidden="true" />
            </a>
            <a className="social-login-button line" href={available('line') ? '/oauth2/authorization/line' : undefined} aria-disabled={!available('line')} onClick={available('line') ? rememberDestination : event => event.preventDefault()}><span aria-hidden="true">LINE</span><strong>LINE으로 계속하기</strong><ArrowRight size={18}/></a>
            <a className="social-login-button naver" href={available('naver') ? '/oauth2/authorization/naver' : undefined} aria-disabled={!available('naver')} onClick={available('naver') ? rememberDestination : event => event.preventDefault()}>
              <span className="social-login-mark" aria-hidden="true">N</span>
              <span>네이버로 계속하기</span>
              <ArrowRight size={19} aria-hidden="true" />
            </a>
          </div>
          <div className="login-divider"><span>처음 방문하셨나요?</span></div>
          <p className="login-first-visit">
            소셜 로그인 후 이름과 배송 정보를 입력하면 회원가입이 바로 완료됩니다.
          </p>
        </section>
      </main>
    </AuthShell>
  );
}

export default LoginPage;
