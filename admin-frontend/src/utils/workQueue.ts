import type {ProgressRow} from '../api/logisticsOperations';

export const workStages = [
  ['ALL','전체 작업'], ['AWAITING_ARRIVAL','입고 대기'], ['PARTIAL','부분 입고'],
  ['UNKNOWN','예정 수량 미등록'], ['EXCESS','초과 입고'], ['AWAITING_INSPECTION','검수 대기'],
  ['AWAITING_PACKING','포장 대기'], ['AWAITING_DISPATCH','출고 대기'], ['CASE_WAIT','반송·교환·사고'], ['DONE','종료'],
] as const;
export type WorkFilter = {q:string;state:string;delayed:boolean};
export type SavedWorkFilter = WorkFilter & {name:string};
export function parseWorkFilter(params:URLSearchParams):WorkFilter {
  const state=params.get('state')??'ALL';
  return {q:(params.get('q')??'').slice(0,100),state:workStages.some(([key])=>key===state)?state:'ALL',delayed:params.get('delayed')==='true'};
}
export function readSavedWorkFilters(raw:string|null):SavedWorkFilter[] {
  try {
    const values:unknown=JSON.parse(raw??'[]');
    if(!Array.isArray(values))return [];
    return values.filter((v):v is SavedWorkFilter=>!!v&&typeof v==='object'&&typeof v.name==='string'&&v.name.trim().length>0&&v.name.length<=30&&typeof v.q==='string'&&v.q.length<=100&&typeof v.delayed==='boolean'&&workStages.some(([key])=>key===v.state)).slice(0,10);
  }catch{return [];}
}
export function nextWork(row:Pick<ProgressRow,'stage'|'receiptState'>){
  if(row.stage==='CASE_WAIT')return {path:'cases',label:'반송·교환·사고 처리',guide:'접수 사유와 비용·환불 연결을 확인하세요.'};
  if(row.stage==='DONE')return {path:'shipping',label:'배송·수령 내역',guide:'종료된 주문입니다. 실제 배송·정산 내역을 확인하세요.'};
  if(row.stage==='AWAITING_ARRIVAL'&&row.receiptState==='WAITING')return {path:'warehouse',label:'창고 입고 등록',guide:'실제 도착한 물품과 오더·트래킹 번호를 확인하세요.'};
  if(row.receiptState!=='COMPLETE')return {path:'inbound-progress',label:'입고 수량 확인',guide:'예정 수량·실제 입고 수량을 먼저 맞추세요.'};
  if(row.stage==='AWAITING_INSPECTION')return {path:'inspection',label:'상품 검수',guide:'수량·상태·옵션과 검수 사진을 확인하세요.'};
  if(row.stage==='AWAITING_PACKING')return {path:'packing',label:'단독·합배송 포장',guide:'같은 회원의 주문과 수령지를 확인하고 포장하세요.'};
  return {path:'dispatch-scan',label:'송장 등록·출고 확인',guide:'배송비·추가 결제 완료와 실제 송장을 확인하세요.'};
}
export function copyOrderNumbers(rows:Pick<ProgressRow,'id'|'orderNumber'>[]){
  return [...new Set(rows.map(row=>row.orderNumber||`주문서 #${row.id}`))].join('\n');
}
