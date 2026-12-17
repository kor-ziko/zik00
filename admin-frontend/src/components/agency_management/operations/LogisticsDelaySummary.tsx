import {useEffect,useState} from 'react';
import {Link} from 'react-router-dom';
import {operationsApi,type ProgressRow,logisticsNames} from '../../../api/logisticsOperations';
export function LogisticsDelaySummary(){
 const [rows,setRows]=useState<ProgressRow[]>([]),[total,setTotal]=useState<number|null>(null),[error,setError]=useState('');
 useEffect(()=>{let active=true;const load=()=>operationsApi.board('','ALL',true).then(page=>{if(active){setRows(page.items.slice(0,5));setTotal(page.total);setError('');}}).catch(()=>{if(active)setError('지연 주문을 불러오지 못했습니다.');});void load();const timer=window.setInterval(()=>void load(),60000);return()=>{active=false;window.clearInterval(timer);};},[]);
 return <section className="warehouse-panel"><h2>지연 주문 {total==null?'확인 중':total+'건'}</h2>{error&&<p role="alert">{error}</p>}{rows.map(row=><p key={row.id}>#{row.id} {row.productName} · {logisticsNames[row.stage]} {row.days}일</p>)}{total===0&&<p>설정한 기준을 넘긴 대기 주문이 없습니다.</p>}<Link to="/admin/agency/delays">지연 목록·기준 설정</Link></section>;
}
