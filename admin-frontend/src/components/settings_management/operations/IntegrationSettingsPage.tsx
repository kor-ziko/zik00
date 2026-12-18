import {useEffect,useMemo,useState} from 'react';
import {ChevronRight,KeyRound,Mail,Search,Settings2,ShieldCheck} from 'lucide-react';
import {request} from '../../../api/agencyManagement';
import {mailAddressApi} from '../../../api/settingsManagement';
import {MailAddressManagementPage} from '../mail_address_management/MailAddressManagementPage';
import {SettingsPageHeader} from '../SettingsManagementNav';
import './IntegrationSettingsPage.css';
import {IntegrationPreparationGuide} from './IntegrationPreparationGuide';
import {CountryServicesPanel} from './CountryServicesPanel';
type Field={key:string;label:string;group:string;secret:boolean;kind:string;value:string;configured:boolean;overridden:boolean;version:number};
const base='/api/admin/settings-management/integrations';
const categories=[
 {name:'회원 로그인',services:['Google 로그인','카카오 로그인','네이버 로그인','LINE 로그인']},
 {name:'상품 검색 API',services:['쇼핑몰 · 11번가 상품검색','쇼핑몰 · 네이버 쇼핑검색','Brave']},
 {name:'AI 분석·상품 페이지 읽기',services:['OpenAI','Browserless']},
 {name:'결제·메일',services:['Eximbay 결제','메일 발송']},
 {name:'고객 상담',services:['카카오 상담','LINE']},
 {name:'배송·환율·세관',services:['국가별 배송·세관','Delivery Tracker','AfterShip 배송 조회','Easyship 세금·관세','환율·세관 자료']},
 {name:'요청 사용량',services:['사용량']},
 {name:'기타 서비스',services:[]},
];
const order=categories.flatMap(category=>category.services);
function categoryOf(group:string){if(group.includes('로그인'))return '회원 로그인';if(group.startsWith('쇼핑몰 · ')||group==='Brave')return '상품 검색 API';return categories.find(category=>category.services.includes(group))?.name??'기타 서비스';}
const titles:Record<string,string>={LINE:'LINE 상담',Browserless:'URL 수집·렌더링 (Browserless)'};
const descriptions:Record<string,string>={
 'LINE 로그인':'LINE Login 채널 ID·Secret·Callback을 등록합니다. LINE 상담 계정 링크와 다른 설정이며 이메일 제공 권한도 필요합니다.',
 '쇼핑몰 · 11번가 상품검색':'11번가 ProductSearch 공개 상품검색 API를 호출합니다. 상품·주문 등록이나 자동구매는 하지 않습니다. 검색 API 사용 승인을 받은 키가 필요합니다.',
 '쇼핑몰 · 네이버 쇼핑검색':'네이버 비로그인 쇼핑검색 API입니다. 로그인용 앱과 별도로 검색 API 권한이 필요하며, 검색 결과는 실제 상품 페이지에서 다시 확인합니다.',
 'Google 로그인':'현재 Google 로그인에 사용하는 Client ID·Secret과 Callback 주소입니다. Google 개발자 콘솔에도 같은 Callback 주소를 등록하세요.',
 '카카오 로그인':'카카오 앱의 REST API 키·Client Secret과 Callback 주소입니다. 카카오 개발자 콘솔의 Redirect URI와 일치해야 합니다.',
 '네이버 로그인':'네이버 로그인 앱의 Client ID·Secret과 Callback 주소입니다. 네이버 개발자센터에 같은 Callback을 등록하고 이메일 제공과 검수 상태를 확인하세요.',
 'Eximbay 결제':'결제·추가 결제·환불 설정입니다. 모드·MID·API 키를 같은 계약의 값으로 맞추세요. 진행 중인 결제와 기존 거래 환불에 필요한 상점 정보도 확인하세요.',
 '메일 발송':'가입 안내·운영 알림에 사용하는 기존 SMTP 발신 계정입니다. 기존 메일 설정 화면과 같은 데이터를 사용합니다.',
 '카카오 상담':'고객센터에 표시할 공식 카카오 채널 주소입니다. 구매대행 설정의 기존 주소를 기본값으로 사용합니다.',
 LINE:'LINE 공식 계정의 고객 상담 주소입니다.',
 '환율·세관 자료':'ECB 환율과 일본 세관 원본 자료 주소입니다. 다음 자료 조회·갱신부터 적용하며, 실패하면 마지막 정상 자료를 유지합니다.',
 OpenAI:'사진의 브랜드·모델·문자 분석과 일본어 검색 문장 분석에 사용하는 키·모델·Responses API 주소입니다.',
 Brave:'한국 쇼핑몰에서 한국 상품 후보를 찾는 검색 서비스입니다.',
 Browserless:'URL 검색은 일반 HTML·내장 JSON을 수집하는 크롤러로 동작합니다. Browserless는 JavaScript 페이지 렌더링을 보조하며, 키가 없어도 일반 HTML 수집을 시도합니다. 수집 실패 시 고객 직접 입력으로 이어집니다.','Delivery Tracker':'국제·국내 송장의 배송 상태와 이동 이력을 조회하는 서비스입니다.',
 '사용량':'서버 프로세스별 하루 외부 AI·검색·렌더링·배송 API 요청 상한입니다. 0은 해당 요청을 중지합니다.',
};
const urlKinds=new Set(['ENDPOINT','CALLBACK','ORIGIN','CLIENT_ORIGIN','PG_ORIGIN','READ_URL']);
export function IntegrationSettingsPage(){
 const [country,setCountry]=useState('*'),[countries,setCountries]=useState<Array<{code:string;name:string}>>([]);
 useEffect(()=>{void request<Array<{code:string;name:string}>>('/api/admin/settings-management/country-services/countries').then(setCountries).catch(()=>{});},[]);
 const [fields,setFields]=useState<Field[]>([]),[selected,setSelected]=useState('Google 로그인'),[query,setQuery]=useState('');
 const [error,setError]=useState(''),[message,setMessage]=useState(''),[busy,setBusy]=useState(false),[loading,setLoading]=useState(true),[mailConfigured,setMailConfigured]=useState(false);
 async function load(){setFields(await request<Field[]>(base,{cache:'no-store'}));void mailAddressApi.find().then(mail=>setMailConfigured(!!mail?.passwordConfigured&&!!mail.active)).catch(()=>{});}
 useEffect(()=>{void load().catch(e=>setError(e.message)).finally(()=>setLoading(false));},[]);
 const groups=useMemo(()=>Array.from(new Set([...order,...fields.map(field=>field.group)])).filter(group=>(group==='메일 발송'||group==='국가별 배송·세관'&&country!=='*'||fields.some(f=>f.group===group))&&(country==='*'||!group.includes('로그인')||fields.some(f=>f.group===group&&f.kind==='COUNTRIES'&&f.value.split(',').map(v=>v.trim().toUpperCase()).some(v=>v==='*'||v===country)))&&((titles[group]||group).toLowerCase().includes(query.toLowerCase())||categoryOf(group).toLowerCase().includes(query.toLowerCase()))),[fields,query,country]);
 useEffect(()=>{if(groups.length&&!groups.includes(selected))setSelected(groups[0]);},[groups,selected]);
 const activeFields=fields.filter(field=>field.group===selected);
 async function save(field:Field,action:'SET'|'DISABLE'|'RESET',value:string,confirmed:boolean){if(busy)return;setBusy(true);setError('');setMessage('');try{setFields(await request<Field[]>(base+'/'+field.key,{method:'PUT',headers:{'Content-Type':'application/json'},body:JSON.stringify({action,value,version:field.version,confirmed})}));setMessage((titles[field.group]||field.group)+' · '+field.label+' 설정을 저장했습니다. 다음 요청·자료 갱신부터 적용됩니다.');}catch(e){setError(e instanceof Error?e.message:'설정을 저장하지 못했습니다.');await load().catch(()=>{});}finally{setBusy(false);}}
 return <section className="admin-page integration-page"><SettingsPageHeader title="서비스 연결 설정"/>
 <label className="integration-country-filter">국가별 연결 설정<select aria-label="연결 설정 국가" value={country} disabled={busy} onChange={e=>{setCountry(e.target.value);setQuery('');}}><option value="*">전체 국가 · 공통 키 설정</option>{countries.map(option=><option key={option.code} value={option.code}>{option.name} ({option.code})</option>)}</select><small>로그인 추천 목록과 국가별 배송·세관 설정을 바꿉니다. 같은 서비스의 키는 공통으로 관리합니다.</small></label>
 <div className="integration-page-intro"><div><span className="integration-eyebrow">CONNECTIONS</span><h2>연결된 서비스와 새 연동을 한곳에서</h2><p>왼쪽에서 서비스를 선택하고 필요한 키와 주소를 입력하세요. 기존 서버 설정은 기본값으로 자동 반영됩니다.</p></div><button type="button" className="integration-reload" disabled={busy||loading} onClick={()=>void load().catch(e=>setError(e.message))}>설정 새로고침</button></div>
 {error&&<p className="member-message" role="alert">{error}</p>}{message&&<p className="member-message" role="status">{message}</p>}
 <div className="integration-shortcuts"><button type="button" onClick={()=>{setSelected('LINE 로그인');setQuery('');}}>LINE 로그인 설정</button><button type="button" onClick={()=>setQuery('상품 검색 API')}>전체 쇼핑몰 검색 설정</button><button type="button" onClick={()=>setQuery('')}>전체 서비스</button></div><div className="integration-layout"><aside className="integration-service-list"><label className="integration-service-search"><Search size={17}/><input aria-label="서비스 검색" value={query} onChange={e=>setQuery(e.target.value)} placeholder="서비스 검색"/></label><nav aria-label="연결 서비스 목록">{categories.map(category=>{const visible=groups.filter(group=>categoryOf(group)===category.name).sort((a,b)=>Number(a==='Brave')-Number(b==='Brave'));return visible.length?<details className="integration-category" key={category.name} open={query.length>0||category.name==='회원 로그인'||category.name==='상품 검색 API'||categoryOf(selected)===category.name}><summary>{category.name}<small>{visible.length}</small></summary><div>{visible.map(group=>{const rows=fields.filter(f=>f.group===group),registered=group==='메일 발송'?Number(mailConfigured):rows.filter(f=>f.configured).length,disabled=rows.some(f=>f.kind==='BOOLEAN'&&f.value!=='true');const partner=rows.some(f=>f.kind==='SEARCH_MAPPING'),verified=rows.find(f=>f.key.endsWith('_verified'))?.value==='true';const Icon=group==='메일 발송'?Mail:group.includes('로그인')?ShieldCheck:Settings2;return <button key={group} type="button" className={selected===group?'active':''} aria-current={selected===group?'page':undefined} aria-controls="integration-detail" disabled={busy} onClick={()=>{setSelected(group);setError('');setMessage('');}}><span className="integration-service-icon"><Icon size={19}/></span><span><strong>{titles[group]||group}</strong><small>{partner&&!verified?'제휴 명세·검색 권한 확인 필요':disabled?'사용 중지':registered?'설정 '+registered+'/'+(group==='메일 발송'?1:rows.length):'설정 필요'}</small></span><ChevronRight size={16}/></button>;})}</div></details>:null;})}{!loading&&!groups.length&&<p>일치하는 서비스가 없습니다.</p>}</nav></aside>
 <section id="integration-detail" className="integration-detail" aria-label={(titles[selected]||selected)+' 연결 설정'}><header><span className="integration-detail-icon"><KeyRound size={25}/></span><div><span className="integration-eyebrow">SERVICE SETTINGS</span><h2>{titles[selected]||selected}</h2><p>{descriptions[selected]||(selected.startsWith('쇼핑몰 · ')?'제휴 검색용 GET/JSON 커넥터입니다. 승인받은 검색 API 주소·인증키·응답 규격을 등록하면 키워드와 AI 사진 분석 검색어를 전달합니다. 업체 전용 서명·SDK 방식은 명세 확인 후 별도 어댑터가 필요합니다.':'')}</p></div></header><IntegrationPreparationGuide key={selected} service={selected} callback={activeFields.find(field=>field.kind==='CALLBACK')?.value}/>{loading?<p role="status">설정을 확인하고 있습니다.</p>:selected==='국가별 배송·세관'?<CountryServicesPanel key={country} country={country}/>:selected==='메일 발송'?<MailAddressManagementPage embedded onSaved={setMailConfigured}/>:<><div className="integration-privacy-note"><ShieldCheck size={18}/><span>키·토큰은 암호화해 저장하며 기존 값은 다시 표시하지 않습니다. 변경할 때만 새 값을 입력하세요.</span></div>{activeFields.map(field=><SettingField key={field.key+':'+field.version} field={field} busy={busy} save={save}/>)}<footer className="integration-detail-footer">관리자 저장값이 서버 기본값보다 우선합니다. ‘사용 중지’는 해당 값을 비우며 ‘기본값 복원’은 기존 서버 설정을 다시 사용합니다. API 주소가 바뀌어도 요청·응답 규격은 호환되어야 합니다.</footer></>}</section></div>
 <p className="integration-bootstrap-note">DB·Redis·JWT·개인정보 암호화 키와 서버 포트는 서버 환경에서 관리합니다. 이 화면의 변경이 로그인 출처 허용 목록이나 업체 개발자 콘솔 설정까지 자동 변경하지는 않습니다.</p></section>;
}
function SettingField({field,busy,save}:{field:Field;busy:boolean;save:(field:Field,action:'SET'|'DISABLE'|'RESET',value:string,confirmed:boolean)=>Promise<void>}){
 const [value,setValue]=useState(field.secret?'':field.value),[confirmed,setConfirmed]=useState(false);const needsConfirmation=urlKinds.has(field.kind);
 return <form className="integration-setting-field" onSubmit={e=>{e.preventDefault();void save(field,'SET',value,confirmed)}}><label><span className="integration-field-heading"><strong>{field.label}</strong><small>{field.configured?'설정 있음':'미설정·중지'} · {field.overridden?'관리자 저장값':'서버 기본값'}</small></span>{field.kind==='BOOLEAN'?<select value={value} disabled={busy} onChange={e=>setValue(e.target.value)}><option value="">사용 중지</option><option value="true">사용</option><option value="false">사용 안 함</option></select>:field.kind==='SEARCH_MAPPING'?<textarea rows={12} maxLength={4000} value={value} onChange={e=>setValue(e.target.value)} disabled={busy} spellCheck={false} placeholder={'{"queryParameter":"q","itemsPath":"/items","namePath":"/name","urlPath":"/url","pricePath":"/price","apiKeyHeader":"X-API-Key"}'}/>:field.kind==='PAYMENT_MODE'?<select value={value} disabled={busy} onChange={e=>setValue(e.target.value)}><option value="">모드 선택</option><option value="test">테스트</option><option value="live">운영</option></select>:<input type={field.secret?'password':field.kind==='LIMIT'?'number':'text'} autoComplete={field.secret?'new-password':'off'} min={field.kind==='LIMIT'?0:undefined} max={field.kind==='LIMIT'?100000:undefined} maxLength={4000} value={value} onChange={e=>setValue(e.target.value)} disabled={busy} spellCheck={false} placeholder={field.secret?'새 키를 입력하세요 · 기존 값은 표시하지 않습니다':needsConfirmation?'https://...':''}/>}</label>{field.kind==='SEARCH_MAPPING'&&<p className="integration-mapping-help">업체 명세의 검색어 파라미터·인증 헤더·상품 목록 경로를 입력하세요. 예: queryParameter=q, apiKeyHeader=X-API-Key, itemsPath=/items, namePath=/name, urlPath=/url, pricePath=/price. 요청은 GET, 응답은 JSON이며 경로는 JSON Pointer 형식입니다. 독자 서명·전용 SDK가 필요하면 해당 명세에 맞는 어댑터를 추가해야 합니다.</p>}{needsConfirmation&&<label className="integration-url-confirm"><input type="checkbox" checked={confirmed} onChange={e=>setConfirmed(e.target.checked)} disabled={busy}/><span>{field.kind==='CALLBACK'?'업체 개발자 콘솔의 등록 주소와 일치하는지 확인했습니다.':field.kind==='PG_ORIGIN'?'공식 Eximbay API 주소와 계약 환경을 확인했습니다.':'연결할 서비스 주소와 전송 대상을 확인했습니다.'}</span></label>}<div className="integration-field-actions"><button className="integration-save" disabled={busy||!value.trim()||needsConfirmation&&!confirmed}>저장·적용</button><button type="button" disabled={busy} onClick={()=>void save(field,'DISABLE','',false)}>사용 중지</button><button type="button" disabled={busy||!field.overridden} onClick={()=>void save(field,'RESET','',false)}>기본값 복원</button></div></form>;
}
