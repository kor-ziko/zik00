const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? '';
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
  orderProducts: () => request<OrderProduct[]>(`${base}/order-products`),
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
