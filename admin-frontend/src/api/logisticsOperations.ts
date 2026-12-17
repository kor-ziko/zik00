import {request} from './agencyManagement';
export const operationsBase='/api/admin/agency-management/operations';
export type ProgressRow={id:number;version:number;memberId:number;purchaseId:number|null;orderNumber:string|null;productName:string;purchaseState:string;expected:number|null;expectedVersion:number;received:number;checked:number;receiptState:string;outstanding:number;excess:number;parcelId:number|null;parcelState:string;stage:string;days:number;delayed:boolean};
export type Page<T>={items:T[];total:number;page:number;size:number};
export type Policy={version:number;arrivalDays:number;inspectionDays:number;dispatchDays:number;caseDays:number};
export type Case={id:number;orderId:number;memberId:number;kind:string;state:string;version:number;request:string;note:string;feeAdjustmentId:number|null;refundAdjustmentId:number|null;refundRequired:boolean;replacementOrderId:number|null;createdAt:string;updatedAt:string};
export type CaseEvent={id:number;state:string;detail:string;actor:string;createdAt:string};
export type Photo={id:number;receiptId:number;receiptVersion:number;caption:string;actor:string;createdAt:string};
export type Label={parcelId:number;parcelVersion:number;version:number;carrier:string;trackingNumber:string;state:string;updatedAt:string};
export type ScanPreview={label:Label;memberId:number;orderIds:number[];destination:string;ready:boolean;blockingReason:string};
export type ImportPreview={kind:string;rows:number;items:{row:number;values:string[];error:string}[];valid:boolean;applied:boolean};
const json=(method:string,body:unknown):RequestInit=>({method,headers:{'Content-Type':'application/json'},body:JSON.stringify(body)});
export const operationsApi={
 board:(q='',state='ALL',delayed=false,page=0)=>request<Page<ProgressRow>>(operationsBase+'/orders?'+new URLSearchParams({q,state,delayed:String(delayed),page:String(page),size:'50'})),
 policy:()=>request<Policy>(operationsBase+'/policy'),
 savePolicy:(policy:Policy)=>request<Policy>(operationsBase+'/policy',json('PUT',policy)),
 expected:(row:ProgressRow,quantity:number)=>request<void>(operationsBase+'/orders/'+row.id+'/expected',json('PUT',{quantity,version:row.expectedVersion})),
 cases:()=>request<Case[]>(operationsBase+'/cases'),
 open:(orderId:number,kind:string,message:string)=>request<Case>(operationsBase+'/cases',json('POST',{orderId,kind,message})),
 transition:(c:Case,action:string,body:unknown)=>request<Case>(operationsBase+'/cases/'+c.id+'/'+action,json('POST',body)),
 events:(id:number)=>request<CaseEvent[]>(operationsBase+'/cases/'+id+'/events'),
 photos:(receipt:number)=>request<Photo[]>(operationsBase+'/receipts/'+receipt+'/photos'),
 upload:(receipt:number,version:number,caption:string,file:File)=>{const body=new FormData();body.set('version',String(version));body.set('caption',caption);body.set('file',file);return request<Photo>(operationsBase+'/receipts/'+receipt+'/photos',{method:'POST',body});},
 labels:()=>request<Label[]>(operationsBase+'/labels'),
 label:(body:unknown)=>request<Label>(operationsBase+'/labels',json('PUT',body)),
 scanPreview:(tracking:string)=>request<ScanPreview>(operationsBase+'/scan?'+new URLSearchParams({tracking})),
 scan:(preview:ScanPreview)=>request<Label>(operationsBase+'/scan',json('POST',{trackingNumber:preview.label.trackingNumber,version:preview.label.version,confirmed:true})),
 scanHistory:()=>request<{id:number;parcel_id:number;tracking_number:string;actor:string;created_at:string}[]>(operationsBase+'/scan/history'),
 import:(kind:string,file:File,apply=false)=>{const body=new FormData();body.set('kind',kind);body.set('apply',String(apply));body.set('file',file);return request<ImportPreview>(operationsBase+'/xlsx/import',{method:'POST',body});},
};
export async function downloadOperations(path:string,name:string){
 const response=await fetch((import.meta.env.VITE_API_BASE_URL??'')+operationsBase+path,{credentials:'include'});
 if(!response.ok){const error=await response.json().catch(()=>({}));throw new Error(error.message||error.detail||'내려받지 못했습니다. 로그인과 조회 조건을 확인하세요.');}
 const url=URL.createObjectURL(await response.blob());const link=document.createElement('a');link.href=url;link.download=name;document.body.appendChild(link);link.click();link.remove();window.setTimeout(()=>URL.revokeObjectURL(url),1000);
}
export const logisticsNames:Record<string,string>={UNKNOWN:'예정 수량 미확인',WAITING:'미입고',PARTIAL:'부분 입고',COMPLETE:'전체 입고',EXCESS:'초과 입고',AWAITING_ARRIVAL:'입고 대기',PARTIAL_INBOUND:'수량 확인 대기',AWAITING_INSPECTION:'검수 대기',AWAITING_PACKING:'포장 대기',AWAITING_DISPATCH:'출고 대기',CASE_WAIT:'반송·교환·사고 처리',DONE:'종료',RETURN:'반송',EXCHANGE:'교환',INCIDENT:'사고',REQUESTED:'승인 대기',APPROVED:'승인',RETURNING:'반송 중',RETURNED:'반송 도착 확인',WAITING_REPLACEMENT:'교환품 입고 대기',COMPLETED:'처리 완료',REJECTED:'반려',CANCELED:'취소',PACKING:'출고 전',SHIPPED:'출고 완료',DELIVERED:'수령 완료'};
