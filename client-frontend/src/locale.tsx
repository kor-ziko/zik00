import { createContext, type ReactNode, useContext, useEffect, useMemo, useState } from 'react';
import { getAuthSession } from './api/auth';

export type Locale = 'ko' | 'ja' | 'en';
export type CountryCode = string;
export type DisplayCurrency = 'JPY' | 'KRW' | 'USD' | 'GBP' | 'CAD' | 'AUD' | 'NZD' | 'SGD' | 'EUR' | 'CNY' | 'HKD' | 'THB' | 'PHP' | 'MYR' | 'CHF';

export const countries: CountryCode[] = (
  'AD AE AF AG AI AL AM AO AQ AR AS AT AU AW AX AZ BA BB BD BE BF BG BH BI BJ BL BM BN BO BQ BR BS BT BV BW BY BZ ' +
  'CA CC CD CF CG CH CI CK CL CM CN CO CR CU CV CW CX CY CZ DE DJ DK DM DO DZ EC EE EG EH ER ES ET FI FJ FK FM FO FR ' +
  'GA GB GD GE GF GG GH GI GL GM GN GP GQ GR GS GT GU GW GY HK HM HN HR HT HU ID IE IL IM IN IO IQ IR IS IT JE JM JO JP ' +
  'KE KG KH KI KM KN KP KR KW KY KZ LA LB LC LI LK LR LS LT LU LV LY MA MC MD ME MF MG MH MK ML MM MN MO MP MQ MR MS MT ' +
  'MU MV MW MX MY MZ NA NC NE NF NG NI NL NO NP NR NU NZ OM PA PE PF PG PH PK PL PM PN PR PS PT PW PY QA RE RO RS RU RW ' +
  'SA SB SC SD SE SG SH SI SJ SK SL SM SN SO SR SS ST SV SX SY SZ TC TD TF TG TH TJ TK TL TM TN TO TR TT TV TW TZ UA UG ' +
  'UM US UY UZ VA VC VE VG VI VN VU WF WS YE YT ZA ZM ZW'
).split(' ');

const currencies: Partial<Record<CountryCode, DisplayCurrency>> = {
  JP: 'JPY', KR: 'KRW', US: 'USD', GB: 'GBP', CA: 'CAD', AU: 'AUD', NZ: 'NZD', SG: 'SGD',
  AD: 'EUR', AT: 'EUR', AX: 'EUR', BE: 'EUR', BL: 'EUR', CY: 'EUR', DE: 'EUR', EE: 'EUR', ES: 'EUR', FI: 'EUR',
  FR: 'EUR', GF: 'EUR', GP: 'EUR', GR: 'EUR', HR: 'EUR', IE: 'EUR', IT: 'EUR', LT: 'EUR', LU: 'EUR', LV: 'EUR',
  MC: 'EUR', ME: 'EUR', MF: 'EUR', MQ: 'EUR', MT: 'EUR', NL: 'EUR', PM: 'EUR', PT: 'EUR', RE: 'EUR', SI: 'EUR',
  SK: 'EUR', SM: 'EUR', VA: 'EUR', YT: 'EUR', CN: 'CNY', HK: 'HKD', TH: 'THB', PH: 'PHP', MY: 'MYR', CH: 'CHF',
};

const localeForCountry = (country: CountryCode): Locale => country === 'KR' ? 'ko' : country === 'JP' ? 'ja' : 'en';

type LocaleCopy = {
  header: {
    tagline: string;
    login: string;
    logout: string;
    loggingOut: string;
    greeting: string;
    support: string;
    category: string;
    mypage: string;
    cart: string;
    agencyEyebrow: string;
    agency: string;
    navigation: [string, string, string, string, string];
  };
  search: {
    label: string;
    placeholder: string;
    submit: string;
    clear: string;
    invalidUrl: string;
    failed: string;
  };
  hero: {
    ariaLabel: string;
    cta: string;
    previous: string;
    next: string;
    select: string;
    slides: Array<{ eyebrow: string; title: string; description: string }>;
  };
  service: Array<{ title: string; body: string }>;
  products: {
    eyebrow: string;
    title: string;
    shipping: string;
  };
  quick: [string, string, string, string];
  footer: {
    about: string;
    terms: string;
    privacy: string;
    intro: string;
    company: string;
    copyright: string;
  };
};

const copies: Record<Locale, LocaleCopy> = {
  ko: {
    header: {
      tagline: '한국 상품을 일본까지, 쉽고 빠르게',
      login: '로그인',
      logout: '로그아웃',
      loggingOut: '로그아웃 중',
      greeting: '님, 안녕하세요.',
      support: '고객센터',
      category: '카테고리',
      mypage: '마이페이지',
      cart: '장바구니',
      agencyEyebrow: '찾는 상품이 없다면',
      agency: '배송대행 신청',
      navigation: ['홈', '서비스 소개', '리뷰', '고객센터', '공지사항'],
    },
    search: {
      label: '상품 URL 입력',
      placeholder: '구매할 상품의 URL을 입력해 주세요',
      submit: '상품 확인',
      clear: 'URL 지우기',
      invalidUrl: 'http 또는 https 상품 URL을 입력해 주세요.',
      failed: '상품 정보를 가져오지 못했습니다.',
    },
    hero: {
      ariaLabel: '주요 기획전',
      cta: '기획전 보기',
      previous: '이전 배너',
      next: '다음 배너',
      select: '배너 선택',
      slides: [
        { eyebrow: 'SEOUL SUMMER 2026', title: '한국의 여름을\n가볍게 즐기는 방법', description: '서울에서 지금 뜨는 여름 아이템을 일본까지 만나보세요.' },
        { eyebrow: 'SEOUL STREET', title: '오늘의 스타일을\n가볍게 업데이트', description: '스니커즈부터 데일리 아이템까지 빠르게 둘러보세요.' },
        { eyebrow: 'K-LIFESTYLE', title: '취향을 채우는\n작고 좋은 물건들', description: '문구, 리빙, 굿즈를 현지 배송부터 통관까지 편리하게.' },
      ],
    },
    service: [
      { title: '검수부터 포장까지', body: '안전한 배송 대행' },
      { title: '비용을 한눈에', body: '예상 금액 미리 확인' },
      { title: '진행 상황 확인', body: '주문부터 배송까지' },
    ],
    products: { eyebrow: 'SEOUL SUMMER PICKS', title: '이번 여름 한국에서 뜨는 상품', shipping: '예상 국제배송비 결제 시 반영' },
    quick: ['현지 배송조회', '출고 일정', '예상비용 계산', '1:1 문의'],
    footer: {
      about: '회사소개',
      terms: '이용약관',
      privacy: '개인정보처리방침',
      intro: '한국의 좋은 상품을 일본까지 편리하게 연결합니다.',
      company: '상호명: ZIK:00 · 운영시간: 평일 10:00–17:00',
      copyright: '© 2026 ZIK:00. All rights reserved.',
    },
  },
  ja: {
    header: {
      tagline: '韓国の商品を日本まで、かんたん・スピーディーに',
      login: 'ログイン',
      logout: 'ログアウト',
      loggingOut: 'ログアウト中',
      greeting: 'さん、こんにちは。',
      support: 'カスタマーサポート',
      category: 'カテゴリー',
      mypage: 'マイページ',
      cart: 'カート',
      agencyEyebrow: '商品が見つからない場合',
      agency: '配送代行を申請',
      navigation: ['ホーム', 'サービス紹介', 'レビュー', 'カスタマーサポート', 'お知らせ'],
    },
    search: {
      label: '商品URL入力',
      placeholder: '購入する商品のURLを入力してください',
      submit: '商品を確認',
      clear: 'URLを削除',
      invalidUrl: 'httpまたはhttpsの商品URLを入力してください。',
      failed: '商品情報を取得できませんでした。',
    },
    hero: {
      ariaLabel: 'メインキャンペーン',
      cta: '特集を見る',
      previous: '前のバナー',
      next: '次のバナー',
      select: 'バナー選択',
      slides: [
        { eyebrow: 'SEOUL SUMMER 2026', title: '韓国の夏を\n軽やかに楽しむ方法', description: 'ソウルで今注目のサマーアイテムを日本までお届けします。' },
        { eyebrow: 'SEOUL STREET', title: '今日のスタイルを\n軽やかにアップデート', description: 'スニーカーからデイリーアイテムまで、すぐにチェック。' },
        { eyebrow: 'K-LIFESTYLE', title: '好きを満たす\n小さくて素敵なもの', description: '文具、リビング、グッズを現地配送から通関まで便利に。' },
      ],
    },
    service: [
      { title: '検品から梱包まで', body: '安心の配送代行' },
      { title: '費用をひと目で', body: '予想金額を事前確認' },
      { title: '進行状況を確認', body: '注文から配送まで' },
    ],
    products: { eyebrow: 'SEOUL SUMMER PICKS', title: 'この夏、韓国で話題の商品', shipping: '国際配送料は別途' },
    quick: ['韓国内配送照会', '出庫スケジュール', '予想費用を計算', '1:1 お問い合わせ'],
    footer: {
      about: '会社紹介',
      terms: '利用規約',
      privacy: 'プライバシーポリシー',
      intro: '韓国の良い商品を日本まで便利につなぎます。',
      company: '会社名: ZIK:00 · 営業時間: 平日 10:00–17:00',
      copyright: '© 2026 ZIK:00. All rights reserved.',
    },
  },
  en: {
    header: {
      tagline: 'Korean products delivered to Japan, simply and quickly',
      login: 'Log in',
      logout: 'Log out',
      loggingOut: 'Logging out',
      greeting: ', welcome back.',
      support: 'Support',
      category: 'Categories',
      mypage: 'My page',
      cart: 'Cart',
      agencyEyebrow: 'Cannot find an item?',
      agency: 'Request delivery',
      navigation: ['Home', 'Our service', 'Reviews', 'Support', 'Notices'],
    },
    search: {
      label: 'Product URL',
      placeholder: 'Enter the URL of the product you want to buy',
      submit: 'Check product',
      clear: 'Clear URL',
      invalidUrl: 'Enter an http or https product URL.',
      failed: 'Could not retrieve product information.',
    },
    hero: {
      ariaLabel: 'Featured collections',
      cta: 'View collection',
      previous: 'Previous banner',
      next: 'Next banner',
      select: 'Select banner',
      slides: [
        { eyebrow: 'SEOUL SUMMER 2026', title: 'A lighter way to\nenjoy summer in Korea', description: 'Discover the summer items trending in Seoul, delivered to Japan.' },
        { eyebrow: 'SEOUL STREET', title: 'Give today’s style\na light update', description: 'Browse sneakers and everyday pieces in one place.' },
        { eyebrow: 'K-LIFESTYLE', title: 'Small, lovely things\nthat fit your taste', description: 'Stationery, living goods and collectibles, from local delivery through customs.' },
      ],
    },
    service: [
      { title: 'Inspection to packing', body: 'Reliable delivery service' },
      { title: 'Costs at a glance', body: 'Check estimates in advance' },
      { title: 'Track every step', body: 'From order to delivery' },
    ],
    products: { eyebrow: 'SEOUL SUMMER PICKS', title: 'Trending in Korea this summer', shipping: 'International shipping calculated separately' },
    quick: ['Local delivery tracking', 'Dispatch schedule', 'Estimate costs', '1:1 support'],
    footer: {
      about: 'About us',
      terms: 'Terms of use',
      privacy: 'Privacy policy',
      intro: 'Connecting great Korean products to Japan with ease.',
      company: 'Company: ZIK:00 · Hours: Weekdays 10:00–17:00',
      copyright: '© 2026 ZIK:00. All rights reserved.',
    },
  },
};

const LOCALE_STORAGE_KEY = 'zik.locale';
const COUNTRY_STORAGE_KEY = 'zik.country';

type LocaleContextValue = {
  locale: Locale;
  country: CountryCode;
  currency: DisplayCurrency;
  copy: LocaleCopy;
  setCountry: (country: CountryCode) => void;
};

const LocaleContext = createContext<LocaleContextValue | null>(null);

function initialLocale(): Locale {
  try {
    const stored = window.localStorage.getItem(LOCALE_STORAGE_KEY);
    if (stored === 'ko' || stored === 'ja' || stored === 'en') return stored;
  } catch {
    // Korean remains the default when browser storage is unavailable.
  }
  const language = navigator.language.toLowerCase();
  return language.startsWith('ko') ? 'ko' : language.startsWith('ja') ? 'ja' : 'en';
}

function initialCountry(): CountryCode {
  try {
    const stored = window.localStorage.getItem(COUNTRY_STORAGE_KEY) as CountryCode | null;
    if (stored && countries.includes(stored)) return stored;
  } catch {
    // Browser detection remains available when storage is unavailable.
  }
  const [, region] = navigator.language.toUpperCase().split('-');
  if (countries.includes(region as CountryCode)) return region as CountryCode;
  return navigator.language.toLowerCase().startsWith('ko') ? 'KR'
    : navigator.language.toLowerCase().startsWith('ja') ? 'JP' : 'US';
}

export function LocaleProvider({ children }: { children: ReactNode }) {
  const [locale, setLocaleState] = useState<Locale>(initialLocale);
  const [country, setCountryState] = useState<CountryCode>(initialCountry);

  useEffect(() => {
    let active = true;
    let hasSavedCountry = false;
    let hasSavedLocale = false;
    try {
      hasSavedCountry = Boolean(window.localStorage.getItem(COUNTRY_STORAGE_KEY));
      hasSavedLocale = Boolean(window.localStorage.getItem(LOCALE_STORAGE_KEY));
    } catch { /* Use browser and server defaults. */ }
    if (hasSavedCountry) return undefined;
    const applyCountry = (countryCode: CountryCode, suggestedLocale?: Locale) => {
      if (!active || !countries.includes(countryCode)) return false;
      setCountryState(countryCode);
      if (!hasSavedLocale) setLocaleState(suggestedLocale ?? localeForCountry(countryCode));
      return true;
    };
    getAuthSession()
      .then((session) => (
        session.countryCode ? applyCountry(session.countryCode) : false
      ))
      .catch(() => false)
      .then((accountCountryApplied) => {
        if (accountCountryApplied || !active) return;
        return fetch('/api/client-context', { headers: { Accept: 'application/json' } })
          .then((response) => response.ok ? response.json() : Promise.reject())
          .then((context: { countryCode: CountryCode; suggestedLocale: Locale }) => {
            applyCountry(context.countryCode, context.suggestedLocale);
          })
          .catch(() => undefined);
      });
    return () => { active = false; };
  }, []);

  useEffect(() => {
    document.documentElement.lang = locale;
    try {
      window.localStorage.setItem(LOCALE_STORAGE_KEY, locale);
    } catch {
      // The selected locale still remains active for the current page.
    }
  }, [locale]);

  useEffect(() => {
    try { window.localStorage.setItem(COUNTRY_STORAGE_KEY, country); }
    catch { /* The selected country still remains active for the current page. */ }
  }, [country]);

  const setCountry = (nextCountry: CountryCode) => {
    setCountryState(nextCountry);
    setLocaleState(localeForCountry(nextCountry));
  };

  const value = useMemo(() => ({
    locale,
    country,
    currency: currencies[country] ?? 'USD',
    copy: copies[locale],
    setCountry,
  }), [country, locale]);

  return <LocaleContext.Provider value={value}>{children}</LocaleContext.Provider>;
}

export function useLocale() {
  const context = useContext(LocaleContext);
  if (context === null) throw new Error('useLocale must be used inside LocaleProvider.');
  return context;
}
