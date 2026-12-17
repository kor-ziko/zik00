import {request,type WarehouseOrder,type WarehouseReceipt} from './agencyManagement';
const base='/api/admin/agency-management/fulfillment';
export type Inspection={receiptId:number;version:number;receiptVersion:number;checkedQuantity:number;result:'PASS'|'HOLD'|'FAIL';memo:string;inspector:string;checkedAt:string};
export type InspectionView={receipt:WarehouseReceipt;order:WarehouseOrder|null;inspection:Inspection|null;current:boolean};
export type Parcel={id:number;version:number;memberId:number;orderIds:number[];orderSnapshot:string;destination:string;customerRequest:string;state:string;carrier:string|null;trackingNumber:string|null;createdAt:string;shippedAt:string|null;deliveredAt:string|null};
export type Adjustment={id:number;version:number;warehouseOrderId:number;memberId:number;kind:'CHARGE'|'REFUND';reason:string;currency:string;amount:number;state:string;memo:string;evidence:string|null;completedBy:string|null;createdAt:string;completedAt:string|null};
export type WorkflowEvent={id:number;warehouseOrderId:number;action:string;detail:string;actor:string;createdAt:string};
export type PurchaseDetail={productName:string;quantity:number;sourceUrl:string|null;imageUrl:string|null;selectedOptions:Record<string,string>;optionsRecorded:boolean;status:string};
export type WorkflowAction={version:number;carrier?:string;trackingNumber?:string;evidence?:string;confirmed:boolean};
const post=<T,>(path:string,body:unknown)=>request<T>(base+path,{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body)});
export const fulfillmentApi={
 inspections:()=>request<InspectionView[]>(base+'/inspections'),
 inspect:(view:InspectionView,result:string,checkedQuantity:number,memo:string)=>post<Inspection>('/inspections/'+view.receipt.id,{receiptVersion:view.receipt.version,version:view.inspection?.version??0,result,checkedQuantity,memo}),
 purchase:(order:WarehouseOrder,body:{stage:string;externalOrderNumber:string;trackingNumber:string;carrier:string;memo:string})=>post<WarehouseOrder>('/purchases/'+order.id,{...body,version:order.version}),
 parcels:()=>request<Parcel[]>(base+'/parcels'),
 pack:(body:{orderIds:number[];destination:string;customerRequest:string;confirmed:boolean})=>post<Parcel>('/parcels',body),
 parcelAction:(parcel:Parcel,action:string,body:Omit<WorkflowAction,'version'>)=>post<Parcel>('/parcels/'+parcel.id+'/'+action,{...body,version:parcel.version}),
 adjustments:()=>request<Adjustment[]>(base+'/adjustments'),
 adjustment:(body:{warehouseOrderId:number;kind:string;reason:string;currency:string;amount:number;memo:string;confirmed:boolean})=>post<Adjustment>('/adjustments',body),
 adjustmentAction:(row:Adjustment,action:string,evidence:string)=>post<Adjustment>('/adjustments/'+row.id+'/'+action,{version:row.version,evidence,confirmed:true}),
 refundable:(id:number,currency:string)=>request<{amount:number;currency:string}>(base+'/orders/'+id+'/refundable?'+new URLSearchParams({currency})),
 details:(id:number)=>request<PurchaseDetail>(base+'/orders/'+id+'/details'),
 events:(id:number)=>request<WorkflowEvent[]>(base+'/orders/'+id+'/events'),
};
