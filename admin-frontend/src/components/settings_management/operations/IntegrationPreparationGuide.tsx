import {useState} from 'react';
import {ExternalLink,Copy} from 'lucide-react';
import {integrationGuides} from './integrationGuides';
export function IntegrationPreparationGuide({service,callback}:{service:string;callback?:string}){
 const guide=integrationGuides[service];const callbackUrl=callback||guide?.callback;const [message,setMessage]=useState('');if(!guide)return null;
 return <details className="integration-preparation" key={service}><summary>연결 준비·확인 방법</summary><div className="integration-guide-links">{guide.links.map(link=><a key={link.url} href={link.url} target="_blank" rel="noreferrer">{link.label}<ExternalLink size={13}/></a>)}</div><strong>준비할 항목</strong><ul>{guide.required.map(item=><li key={item}>{item}</li>)}</ul>{callbackUrl&&<div className="integration-callback"><span>등록할 콜백 주소 (콘솔에도 동일하게 등록)</span><code>{callbackUrl}</code><button type="button" onClick={()=>void navigator.clipboard.writeText(callbackUrl!).then(()=>setMessage('콜백 주소를 복사했습니다.')).catch(()=>setMessage('복사하지 못했습니다. 주소를 직접 선택해 복사해주세요.'))}><Copy size={14}/>주소 복사</button>{message&&<small role="status">{message}</small>}</div>}<strong>확인 순서</strong><ol>{guide.steps.map(step=><li key={step}>{step}</li>)}</ol>{guide.note&&<p>{guide.note}</p>}<small>‘설정 있음’은 값 등록 여부입니다. 업체 승인·잔액·실제 요청 성공까지 확인한 상태는 아닙니다. 공식 콘솔의 메뉴 위치는 변경될 수 있습니다.</small></details>;
}
