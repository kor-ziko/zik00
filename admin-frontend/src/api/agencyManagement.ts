const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? '';
export type ShippingInvoice={id:number;warehouseOrderId:number;memberId:number;weightGrams:number;lengthCm:number;widthCm:number;heightCm:number;carrier:string;internationalFeeJpy:number;koreaFeeKrw:number;prepaidInternationalJpy:number;prepaidKoreaKrw:number;amountKrw:number;refundCreditJpy:number;refundCreditKrw:number;state:string};
export const shippingInvoiceApi={all:()=>request<ShippingInvoice[]>('/api/admin/agency-management/shipping-invoices'),publish:(body:{warehouseOrderId:number;weightGrams:number;lengthCm:number;widthCm:number;heightCm:number;carrier:string;internationalFeeJpy:number;koreaFeeKrw:number;prepaidKoreaKrw:number;confirmed:boolean})=>request<ShippingInvoice>('/api/admin/agency-management/shipping-invoices',json('POST',body))};
const AUTH_EXPIRED_EVENT = 'admin-auth-expired';

export type OrderProduct = {
  purchaseId: number;
  orderNumber: string;
  memberId: number;
  memberName: string;
  productName: string;
  quantity: number;
  paymentAmount: number;
  paymentCurrency?: string;
  sourceUnitPrice?: number | null;
  sourceCurrency?: string | null;
  orderStatus: string;
  orderedDate: string;
  imageUrl: string | null;
  sourceUrl: string | null;
  trackingNumber: string | null;
  estimatedPackedWeightGrams: number | null;
  actualPackedWeightGrams: number | null;
  extraShippingFeeJpy: number;
  extraPaymentStatus: 'NOT_REQUIRED' | 'PENDING' | 'PAID';
};

export type PaymentHistory = {
  orderNumber: string;
  memberId: number;
  memberName: string;
  productCount: number;
  paymentAmount: number;
  currency?: string;
  paymentStatus: string;
  paidDate: string;
};

export type AgencyDashboard = {
  totalOrders: number;
  todayOrders: number;
  inProgressOrders: number;
  completedOrders: number;
  totalPaymentAmounts: Record<string, number>;
  recentOrderProducts: OrderProduct[];
  recentPayments: PaymentHistory[];
};

const base = '/api/admin/agency-management';
export const agencyManagementApi = {
  dashboard: () => request<AgencyDashboard>(`${base}/dashboard`),
  orderProducts: (q = '', type = 'ALL') => request<OrderProduct[]>(`${base}/order-products?${new URLSearchParams({q,type})}`),
  updateOrderStatus: (purchaseId: number, orderStatus: string) =>
    request<OrderProduct>(`${base}/order-products/${purchaseId}/status`, json('PATCH', { orderStatus })),
  updateTrackingNumber: (purchaseId: number, trackingNumber: string) =>
    request<OrderProduct>(`${base}/order-products/${purchaseId}/tracking-number`, json('PATCH', { trackingNumber })),
  updateActualWeight: (purchaseId: number, actualPackedWeightGrams: number) =>
    request<OrderProduct>(`${base}/order-products/${purchaseId}/actual-weight`, json('PATCH', { actualPackedWeightGrams })),
  markExtraPaymentPaid: (purchaseId: number) =>
    request<OrderProduct>(`${base}/order-products/${purchaseId}/extra-payment-paid`, json('PATCH', {})),
  paymentHistory: () => request<PaymentHistory[]>(`${base}/payment-history`),
};

function json(method: string, body: unknown): RequestInit {
  return { method, headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) };
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  if (init.method && !['GET', 'HEAD'].includes(init.method.toUpperCase())) {
    const csrf = await fetch(`${API_BASE_URL}/api/admin/auth/csrf`, { credentials: 'include' });
    if (!csrf.ok) throw new Error('보안 토큰을 발급받지 못했습니다.');
    const token = await csrf.json() as { headerName: string; token: string };
    headers.set(token.headerName, token.token);
  }
  const response = await fetch(`${API_BASE_URL}${path}`, { ...init, headers, credentials: 'include' });
  if (response.status === 401) window.dispatchEvent(new Event(AUTH_EXPIRED_EVENT));
  if (!response.ok) {
    const payload = await response.json().catch(() => null) as { message?: string; detail?: string } | null;
    throw new Error(payload?.message || payload?.detail || '요청을 처리하지 못했습니다.');
  }
  if (response.status === 204) return undefined as T;
  return response.json() as Promise<T>;
}

export type WarehouseOrder={orderNumber?:string|null;memberName?:string|null;id:number;version:number;purchaseId:number|null;memberId:number;serviceType:'DELIVERY'|'PURCHASE';productName:string;localTrackingNumber:string;externalOrderNumber:string;carrier?:string|null;requestedAt:string};
export type WarehouseReceipt={id:number;version:number;warehouseOrderId:number|null;productName:string;trackingNumber:string;externalOrderNumber:string;memo:string;quantity:number;receivedAt:string;dispatchedAt:string|null};
export type WarehouseReceiptView={receipt:WarehouseReceipt;order:WarehouseOrder|null;storageDays:number;state:'NO_DATA'|'MATCHED'|'DISPATCHED'};
export const warehouseApi={
 carriers:()=>request<Array<{code:string;name:string}>>(base+'/warehouse/carriers'),
 numbers:(purchaseIds:number[])=>request<{purchaseId:number;order:WarehouseOrder|null;trackingEditable:boolean}[]>(base+'/warehouse/order-numbers?'+new URLSearchParams({purchaseIds:purchaseIds.join(',')})),
 trackingEditable:(id:number)=>request<boolean>(base+'/warehouse/orders/'+id+'/tracking-editable'),
 orders:async(q='',type='ALL',scope:{memberId?:number;purchaseId?:number}={})=>(await request<{order:WarehouseOrder;orderNumber:string|null;memberName:string|null}[]>(base+'/warehouse/orders?'+new URLSearchParams({q,type,...(scope.memberId?{memberId:String(scope.memberId)}:{}),...(scope.purchaseId?{purchaseId:String(scope.purchaseId)}:{})}))).map(v=>({...v.order,orderNumber:v.orderNumber,memberName:v.memberName})),
 order:(id:number)=>request<WarehouseOrder>(base+'/warehouse/orders/'+id),
 registerPurchase:(id:number)=>request<WarehouseOrder>(base+'/warehouse/orders/purchases/'+id,json('POST',{})),
 updateReceipt:(r:WarehouseReceipt,body:Pick<WarehouseReceipt,'productName'|'trackingNumber'|'externalOrderNumber'|'memo'|'quantity'>)=>request<WarehouseReceiptView>(base+'/warehouse/receipts/'+r.id,json('PATCH',{...body,version:r.version})),
 receipts:(q='',state='ALL')=>request<WarehouseReceiptView[]>(base+'/warehouse/receipts?'+new URLSearchParams({q,state})),
 importOrders:()=>request<{added:number}>(base+'/warehouse/orders/import',json('POST',{})),
 references:(o:WarehouseOrder,localTrackingNumber:string,externalOrderNumber:string,carrier?:string)=>request<WarehouseOrder>(base+'/warehouse/orders/'+o.id+'/references',json('PATCH',{localTrackingNumber,externalOrderNumber,carrier,version:o.version})),
 receive:(body:Omit<WarehouseReceipt,'id'|'version'|'dispatchedAt'>)=>request<WarehouseReceiptView>(base+'/warehouse/receipts',json('POST',body)),
 action:(r:WarehouseReceipt,action:'match'|'unmatch'|'dispatch',warehouseOrderId?:number)=>request<WarehouseReceiptView>(base+'/warehouse/receipts/'+r.id+'/'+action,json('PATCH',{version:r.version,warehouseOrderId})),
};
