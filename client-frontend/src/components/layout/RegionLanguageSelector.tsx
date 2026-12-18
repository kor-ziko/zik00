import {uiText} from "../../i18n/text";
import { countries, type CountryCode, type Locale, useLocale } from '../../locale';

export function RegionLanguageSelector() {
  const {country,locale,setCountry,setLocale}=useLocale();
  const text=locale==='ko'?{region:'이용 국가',language:'언어',notice:'현재 배송은 일본만 지원합니다. 결제는 기존 일본 기준(JPY, 일부 추가 청구 KRW)을 유지합니다.'}:locale==='ja'?{region:'利用国・地域',language:'言語',notice:'配送先は現在日本のみです。決済は従来の日本向け条件（JPY、一部追加請求はKRW）です。'}:{region:'Country / region',language:'Language',notice:'Delivery is currently available only to Japan. Checkout remains Japan-based (JPY; some additional charges in KRW).'};
  const names=new Intl.DisplayNames([locale],{type:'region'});
  return <div className="region-language-selector"><div className="region-language-controls"><label>{uiText(text.region)}<select aria-label={text.region} value={country} onChange={e=>setCountry(e.target.value as CountryCode)}>{countries.map(code=><option value={code} key={code}>{names.of(code)??code} ({uiText(code)})</option>)}</select></label><label>{uiText(text.language)}<select aria-label={text.language} value={locale} onChange={e=>setLocale(e.target.value as Locale)}><option value="ja">日本語</option><option value="ko">한국어</option><option value="en">English</option></select></label></div><small>{uiText(text.notice)}</small></div>;
}
