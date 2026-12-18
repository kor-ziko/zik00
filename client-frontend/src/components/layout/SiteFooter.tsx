import {uiText} from "../../i18n/text";
import HelpCircle from 'lucide-react/dist/esm/icons/circle-help.js';
import { House, Heart, ShoppingBag, UserRound } from 'lucide-react';
import { useAuthMemory } from '../../auth/AuthMemory';
import { loginHref } from '../../auth/authNavigation';
import { useLocale } from '../../locale';
import { Brand } from './SiteHeader';
import { useHomepageContent } from '../../homepage/HomepageContentContext';

function SiteFooter() {
  const { copy, locale } = useLocale();
  const { accessSessionActive } = useAuthMemory();
  const supportHref = accessSessionActive ? '/mypage/inquiries' : loginHref('/mypage/inquiries');
  const managed = useHomepageContent('FOOTER_COPYRIGHT')[0];

  return (
    <footer className="site-footer">
      <nav className="kf-legacy-bottom" aria-label={locale==='ko'?uiText("주요 메뉴"):uiText("メインメニュー")}>
        <a href="/"><House/><span>{locale==='ko'?uiText("홈"):uiText("ホーム")}</span></a>
        <a href="/wishlist"><Heart/><span>{locale==='ko'?uiText("찜"):uiText("お気に入り")}</span></a>
        <a href="/orders"><ShoppingBag/><span>{locale==='ko'?uiText("주문"):uiText("注文")}</span></a>
        <a href="/mypage"><UserRound/><span>{locale==='ko'?uiText("마이페이지"):uiText("マイページ")}</span></a>
      </nav>
      <div className="header-inner footer-links">
        <a href="/service-intro">{uiText(copy.footer.about)}</a>
        <a href="#terms">{uiText(copy.footer.terms)}</a>
        <a href="#privacy"><strong>{uiText(copy.footer.privacy)}</strong></a>
      </div>
      <div className="header-inner footer-main">
        <div className="footer-brand"><Brand /></div>
        <div>
          <p>{uiText(managed?.title || copy.footer.intro)}</p>
          <p className="company-info">{uiText(managed?.subtitle || copy.footer.company)}</p>
          <p className="copyright">{uiText(managed?.content || copy.footer.copyright)}</p>
        </div>
        <a className="support-call" href={supportHref}>
          <HelpCircle size={16} aria-hidden="true" />
          {uiText(copy.header.support)}
        </a>
      </div>
    </footer>
  );
}

export default SiteFooter;
