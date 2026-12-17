import {useCallback,useEffect,useRef,useState} from 'react';
import {Link,useSearchParams} from 'react-router-dom';
import {AgencyPageHeader} from '../AgencyManagementNav';
import {operationsApi,logisticsNames,type Page,type ProgressRow} from '../../../api/logisticsOperations';
import {copyOrderNumbers,nextWork,parseWorkFilter,readSavedWorkFilters,workStages,type SavedWorkFilter} from '../../../utils/workQueue';
import {useAdminPageRefresh} from '../../../hooks/useAdminPageRefresh';
import './WorkQueuePage.css';

const storageKey='zik00.admin.work-filters.v1';
export function WorkQueuePage(){
 const [params,setParams]=useSearchParams();
 const {q,state,delayed}=parseWorkFilter(params);
 const page=Math.max(0,Math.min(100000,Number(params.get('page'))||0))|0;
 const [draft,setDraft]=useState(q),[data,setData]=useState<Page<ProgressRow>|null>(null),[busy,setBusy]=useState(false),[error,setError]=useState(''),[notice,setNotice]=useState('');
 const [selected,setSelected]=useState<number[]>([]),[saved,setSaved]=useState<SavedWorkFilter[]>(()=>{try{return readSavedWorkFilters(localStorage.getItem(storageKey));}catch{return [];}}),[name,setName]=useState('');
 const generation=useRef(0);
 const load=useCallback(async()=>{const current=++generation.current;setBusy(true);setError('');setData(null);setSelected([]);try{const result=await operationsApi.board(q,state,delayed,page);if(current===generation.current)setData(result);}catch(e){if(current===generation.current)setError(e instanceof Error?e.message:'목록을 불러오지 못했습니다.');}finally{if(current===generation.current)setBusy(false);}},[q,state,delayed,page]);
 useEffect(()=>{setDraft(q);void load();return()=>{generation.current++;};},[load,q]);
 useAdminPageRefresh(load);
 function filter(next:{q?:string;state?:string;delayed?:boolean;page?:number}){setParams({q:next.q??q,state:next.state??state,delayed:String(next.delayed??delayed),page:String(next.page??0)});setNotice('');}
 function saveFilters(values:SavedWorkFilter[]){try{localStorage.setItem(storageKey,JSON.stringify(values));setSaved(values);setNotice('이 브라우저에 검색 조건을 저장했습니다.');}catch{setError('브라우저 저장 공간을 사용할 수 없습니다.');}}
 const rows=data?.items??[];
 const picked=rows.filter(row=>selected.includes(row.id));
 return <section className="admin-page work-queue">
  <AgencyPageHeader title="통합 작업함" description="주문서가 등록된 건의 입고 수량·검수·포장·출고·사고 진행을 한곳에서 확인합니다. 아직 주문서가 없는 결제 상품은 ‘주문·결제 확인’에서 확인하세요."/>
  <div className="work-no-print work-actions"><Link to="/admin/agency/order-products">주문·결제 확인</Link><Link to="/admin/agency/warehouse/no-data">주문서 미매칭 입고품</Link><Link to="/admin/agency/settlements">추가 결제·환불</Link></div>
  {error&&<p className="member-message error" role="alert">{error}</p>}{notice&&<p className="member-message" role="status">{notice}</p>}
  <form className="work-tools work-no-print" onSubmit={e=>{e.preventDefault();filter({q:draft});}}>
   <label>상품·주문·오더·트래킹 번호<input maxLength={100} value={draft} onChange={e=>setDraft(e.target.value)}/></label>
   <label>작업 단계<select value={state} onChange={e=>filter({state:e.target.value})}>{workStages.map(([key,label])=><option key={key} value={key}>{label}</option>)}</select></label>
   <label className="work-check"><input type="checkbox" checked={delayed} onChange={e=>filter({delayed:e.target.checked})}/>지연 건만 보기</label>
   <button disabled={busy}>검색</button><button type="button" disabled={busy} onClick={()=>void load()}>새로고침</button><button type="button" onClick={()=>filter({q:'',state:'ALL',delayed:false})}>조건 초기화</button>
  </form>
  <details className="work-presets work-no-print"><summary>자주 쓰는 검색 조건 ({saved.length}/10)</summary><p>검색 조건만 이 브라우저에 저장합니다. 주문·회원 정보는 저장하지 않습니다. 공용 컴퓨터에서는 개인정보가 포함된 검색어를 저장하지 마세요.</p><form onSubmit={e=>{e.preventDefault();const label=name.trim();if(!label)return;if(saved.length>=10&&!saved.some(v=>v.name===label)){setError('검색 조건은 최대 10개입니다. 기존 조건을 삭제하세요.');return;}saveFilters([...saved.filter(v=>v.name!==label),{name:label,q,state,delayed}]);setName('');}}><input aria-label="검색 조건 이름" required maxLength={30} value={name} onChange={e=>setName(e.target.value)} placeholder="예: 지연된 검수 대기"/><button>현재 적용 조건 저장</button></form>{saved.map(v=><div key={v.name}><button type="button" onClick={()=>filter(v)}>{v.name}</button><button type="button" aria-label={v.name+' 검색 조건 삭제'} onClick={()=>saveFilters(saved.filter(item=>item.name!==v.name))}>삭제</button></div>)}</details>
  <div className="work-actions work-no-print"><strong>전체 {data?.total??'—'}건 · 현재 {rows.length}건 · 선택 {picked.length}건</strong><button disabled={!picked.length} onClick={async()=>{try{await navigator.clipboard.writeText(copyOrderNumbers(picked));setNotice('선택한 주문번호를 복사했습니다.');}catch{setError('클립보드 접근을 허용한 뒤 다시 시도하세요.');}}}>선택 주문번호 복사</button><button disabled={!rows.length} onClick={()=>window.print()}>현재 페이지 인쇄</button></div>
  <p>아래의 ‘다음 작업’은 담당 화면을 엽니다. 해당 화면에서 주문서를 선택하고 확인한 뒤 처리하세요. 목록 조회·번호 복사·인쇄는 주문 상태를 변경하지 않습니다.</p>
  <div className="work-table"><table><thead><tr><th className="work-no-print"><input aria-label="현재 페이지 전체 선택" type="checkbox" checked={rows.length>0&&picked.length===rows.length} onChange={e=>setSelected(e.target.checked?rows.map(r=>r.id):[])}/></th><th>주문서·결제 주문번호</th><th>상품·회원</th><th>수량 (예정/입고/검수)</th><th>현재 단계</th><th>경과일</th><th>다음 작업</th></tr></thead><tbody>{rows.map(row=>{const next=nextWork(row);return <tr key={row.id}><td className="work-no-print"><input type="checkbox" aria-label={'주문서 '+row.id+' 선택'} checked={selected.includes(row.id)} onChange={e=>setSelected(current=>e.target.checked?[...current,row.id]:current.filter(id=>id!==row.id))}/></td><td><strong>#{row.id}</strong><small>{row.orderNumber||'별도 신청 주문서'}</small></td><td>{row.productName}<small>회원 #{row.memberId}</small></td><td>{row.expected??'미등록'} / {row.received} / {row.checked}<small>{logisticsNames[row.receiptState]}{row.outstanding>0?` · 미입고 ${row.outstanding}`:''}{row.excess>0?` · 초과 ${row.excess}`:''}</small></td><td>{logisticsNames[row.stage]||row.stage}</td><td>{row.days}일{row.delayed&&<strong className="work-late">지연</strong>}</td><td><Link to={'/admin/agency/'+next.path}>{next.label}</Link><small>{next.guide}</small></td></tr>;})}{!busy&&!rows.length&&<tr><td colSpan={7}>조건에 맞는 주문서가 없습니다.</td></tr>}{busy&&<tr><td colSpan={7}>최신 작업 목록을 불러오는 중입니다.</td></tr>}</tbody></table></div>
  <div className="work-actions work-no-print"><button disabled={busy||page===0} onClick={()=>filter({page:page-1})}>이전</button><span>{page+1} / {Math.max(1,Math.ceil((data?.total??0)/50))} 페이지 (페이지당 50건)</span><button disabled={busy||!data||(page+1)*50>=data.total} onClick={()=>filter({page:page+1})}>다음</button></div>
 </section>;
}
