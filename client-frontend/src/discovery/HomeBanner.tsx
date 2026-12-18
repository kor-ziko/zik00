import {uiText} from "../i18n/text";
import { useEffect, useState, type ReactNode } from 'react';
import { useHomepageContent } from '../homepage/HomepageContentContext';
import { managedHref } from '../homepage/managedLink';
import './HomeBanner.css';

export default function HomeBanner({korean, fallback}: {korean: boolean; fallback: ReactNode}) {
  const banners = useHomepageContent('MAIN_BANNER');
  const [index, setIndex] = useState(0);
  const [paused, setPaused] = useState(false);
  const count = banners.length;
  const active = count ? index % count : 0;
  const banner = banners[active];

  useEffect(() => {
    if (paused || count < 2) return;
    const motion = window.matchMedia('(prefers-reduced-motion: reduce)');
    const timer = window.setInterval(() => {
      if (!document.hidden && !motion.matches) setIndex(current => (current + 1) % count);
    }, 6000);
    return () => window.clearInterval(timer);
  }, [active, count, paused]);

  if (!banner) return fallback;
  const href = managedHref(banner.linkUrl, '');
  const safeLink = /^https?:\/\//i.test(href) || /^\/(?![\/\\])/.test(href) || href.startsWith('#');

  return <section className="kf-hero kf-managed-hero" aria-label={korean ? uiText("메인 배너") : uiText("メインバナー")}>
    {banner.imageUrl && <img src={banner.imageUrl} alt="" />}
    <div>
      {banner.subtitle && <span>{uiText(banner.subtitle)}</span>}
      <h1>{banner.title.replace(/\\n/g, '\n')}</h1>
      {banner.content && <p>{banner.content.replace(/\\n/g, '\n')}</p>}
      {safeLink && <a className="kf-banner-link" href={href}>{banner.linkLabel || (korean ? uiText("자세히 보기") : uiText("詳しく見る"))}</a>}
    </div>
    {count > 1 && <footer className="kf-banner-controls">
      <button type="button" onClick={() => setIndex((active + count - 1) % count)} aria-label={korean ? uiText("이전 배너") : uiText("前のバナー")}>‹</button>
      <span>{active + 1} / {uiText(count)}</span>
      <button type="button" onClick={() => setIndex((active + 1) % count)} aria-label={korean ? uiText("다음 배너") : uiText("次のバナー")}>›</button>
      <button type="button" onClick={() => setPaused(!paused)} aria-label={paused ? (korean ? uiText("자동 회전 재개") : uiText("自動再生")) : (korean ? uiText("자동 회전 정지") : uiText("自動再生を停止"))}>{paused ? '▶' : 'Ⅱ'}</button>
    </footer>}
  </section>;
}
