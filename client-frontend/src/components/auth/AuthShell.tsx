import {uiText} from "../../i18n/text";
import type { ReactNode } from 'react';
import ArrowLeft from 'lucide-react/dist/esm/icons/arrow-left.js';
import LockKeyhole from 'lucide-react/dist/esm/icons/lock-keyhole.js';
import { useLocale } from '../../locale';
import { RegionLanguageSelector } from '../layout/RegionLanguageSelector';

type AuthShellProps = {
  children: ReactNode;
  step?: string;
};

function AuthShell({ children, step }: AuthShellProps) {
  const { locale } = useLocale();
  return (
    <div className="auth-page">
      <header className="auth-topbar">
        <div className="auth-container auth-topbar-inner">
          <a className="auth-brand" href="/" aria-label={locale==='ko'?'KOREA FIND. 홈':locale==='ja'?'KOREA FIND. ホーム':'KOREA FIND. Home'}>
            <span>KOREA FIND.</span>
          </a>
          <div className="auth-topbar-meta">
            {step && <span className="auth-step">{uiText(step)}</span>}
            <span><LockKeyhole size={15} aria-hidden="true" /> {locale==='ko'?'안전한 회원 인증':locale==='ja'?'安全なアカウント認証':'Secure account sign-in'}</span>
          </div>
        </div>
      </header>
      <div className="auth-container"><RegionLanguageSelector/></div>
      {uiText(children)}
      <footer className="auth-footer auth-container">
        <a href="/"><ArrowLeft size={15} aria-hidden="true" /> {locale==='ko'?'쇼핑 계속하기':locale==='ja'?'お買い物を続ける':'Continue shopping'}</a>
        <span>© KOREA FIND. {locale==='ko'?'한국의 좋은 상품을 일본까지.':locale==='ja'?'韓国の良い商品を日本へ。':'Korean products delivered to Japan.'}</span>
      </footer>
    </div>
  );
}

export default AuthShell;
