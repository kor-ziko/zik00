import {uiText} from "../../i18n/text";
import ArrowRight from 'lucide-react/dist/esm/icons/arrow-right.js';
import { rememberLoginDestination, safeReturnTo } from '../../auth/authNavigation';
import AuthShell from './AuthShell';
import { useEffect, useState } from 'react';
import { useLocale } from '../../locale';
import { loginFailureMessage } from '../../auth/loginFailure';

type Provider={id:string;available:boolean};
const providerNames:Record<string,string>={google:'Google',kakao:'Kakao',naver:'NAVER',line:'LINE',microsoft:'Microsoft',amazon:'Amazon',discord:'Discord',github:'GitHub'};
function LoginPage(){
 const {country,locale}=useLocale();
 const t=(ko:string,ja:string,en:string)=>locale==='ko'?ko:locale==='ja'?ja:en;
 const [providers,setProviders]=useState<Provider[]|null>(null);
 const [providerError,setProviderError]=useState(false);
 const [all,setAll]=useState(false);
 const [reload,setReload]=useState(0);
 useEffect(()=>{setAll(false);},[country]);
 useEffect(()=>{
  const controller=new AbortController();let active=true;setProviders(null);setProviderError(false);
  fetch('/api/auth/providers'+(all?'':'?country='+encodeURIComponent(country)),{credentials:'include',cache:'no-store',signal:controller.signal})
   .then(async response=>{if(!response.ok)throw new Error();return response.json() as Promise<Provider[]>;})
   .then(value=>{if(!Array.isArray(value)||value.length>Object.keys(providerNames).length||new Set(value.map(p=>p?.id)).size!==value.length||value.some(p=>!Object.hasOwn(providerNames,p?.id)||typeof p.available!=='boolean'))throw new Error();if(active)setProviders(value);})
   .catch(()=>{if(active)setProviderError(true);}).finally(()=>window.clearTimeout(timeout));
  const timeout=window.setTimeout(()=>{if(active){controller.abort();setProviderError(true);}},12000);
  return()=>{active=false;controller.abort();window.clearTimeout(timeout);};
 },[country,all,reload]);
 const params=new URLSearchParams(window.location.search);
 const reason=params.get('reason');
 const errorText=reason==='oauth-email-missing'?t('소셜 계정의 이메일 제공에 동의해주세요.','ソーシャルアカウントのメール提供に同意してください。','Please allow your social account to share its email address.'):reason==='registration-expired'?t('가입 시간이 만료되었습니다. 다시 로그인해주세요.','登録期限が切れました。もう一度ログインしてください。','Registration has expired. Please sign in again.'):t('로그인하지 못했습니다. 다시 시도하고 계속되면 고객센터에 문의해주세요.','ログインできませんでした。再試行し、解決しない場合はお問い合わせください。','Sign-in failed. Please try again or contact support.');
 const remember=()=>rememberLoginDestination(safeReturnTo(params.get('returnTo')));
 return <AuthShell><main className="auth-container login-layout"><section className="login-story" aria-labelledby="login-story-title"><p className="auth-kicker">WELCOME TO KOREA FIND.</p><h1 id="login-story-title">{t('한국 쇼핑을 더 가까이.','韓国のお買い物を、もっと身近に。','Discover Korean shopping.')}</h1><p className="login-story-copy">{t('어느 나라에서 접속하든 원하는 언어로 시작하세요. 현재 상품 배송은 일본만 지원합니다.','どの国からでも、お好みの言語でご利用ください。現在の配送先は日本のみです。','Choose your country and preferred language wherever you are. Delivery is currently limited to Japan.')}</p></section><section className="login-panel" aria-labelledby="login-title"><div className="login-panel-accent" aria-hidden="true"><span/><span/><span/></div><p className="auth-kicker">MEMBER LOGIN</p><h2 id="login-title">{t('로그인','ログイン','Sign in')}</h2><p className="login-panel-copy">{t('선택한 국가의 추천 로그인 방법입니다. 언어는 별도로 선택할 수 있습니다.','選択した国でおすすめのログイン方法です。言語は個別に選べます。','Recommended sign-in options for your selected country. Language is selected separately.')}</p>
 {!providers&&!providerError&&<p role="status">{t('로그인 연결 상태를 확인하고 있습니다.','ログイン接続を確認しています。','Checking sign-in availability…')}</p>}
 {providerError&&<p className="form-alert" role="alert">{t('로그인 서버에 연결하지 못했습니다.','ログインサーバーに接続できませんでした。','Unable to reach the sign-in service.')} <button onClick={()=>setReload(n=>n+1)}>{t('다시 확인','再試行','Retry')}</button></p>}
 {providers&&!providers.some(p=>p.available)&&<p role="status">{t('현재 추천 수단 중 사용 가능한 로그인이 없습니다. 다른 로그인 방법을 확인해주세요.','現在利用可能なおすすめの方法はありません。他のログイン方法をご確認ください。','No recommended sign-in method is available. Check other sign-in options.')}</p>}
 {(params.has('error')||reason)&&<p className="form-alert" role="alert">{locale==='ko'&&reason!=='oauth-email-missing'&&reason!=='registration-expired'?loginFailureMessage(reason):errorText}</p>}
 {params.has('logout')&&<p role="status">{t('로그아웃되었습니다.','ログアウトしました。','You have signed out.')}</p>}
 {params.has('expired')&&<p role="status">{t('세션이 만료되었습니다. 다시 로그인해주세요.','セッションが切れました。再度ログインしてください。','Your session expired. Please sign in again.')}</p>}
 <div className="social-login-buttons">{providers?.map(provider=><a key={provider.id} className={provider.id==='google'?'google-login-button':'social-login-button '+provider.id} href={provider.available?'/oauth2/authorization/'+provider.id:undefined} aria-disabled={!provider.available} onClick={event=>{if(provider.available)remember();else event.preventDefault();}}><span className="social-login-mark" aria-hidden="true">{uiText(providerNames[provider.id][0])}</span><span>{t(providerNames[provider.id]+'로 계속하기',providerNames[provider.id]+'で続ける','Continue with '+providerNames[provider.id])}{!provider.available&&' · '+t('준비 중','準備中','Unavailable')}</span><ArrowRight size={19}/></a>)}</div>
 <button type="button" className="login-other-methods" onClick={()=>setAll(value=>!value)}>{all?t('국가별 추천으로 돌아가기','おすすめの方法に戻る','Show recommended options'):t('다른 로그인 방법','他のログイン方法','Other sign-in options')}</button>
 <div className="login-divider"><span>{t('처음 방문하셨나요?','初めてご利用ですか？','New here?')}</span></div><p className="login-first-visit">{t('소셜 로그인 후 필요한 회원정보를 입력하면 가입이 완료됩니다.','ソーシャルログイン後、必要な会員情報を入力して登録を完了します。','Sign in with a social account, then complete your profile to register.')}</p></section></main></AuthShell>;
}
export default LoginPage;
