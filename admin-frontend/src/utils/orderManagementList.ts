import { agencyManagementApi, warehouseApi, type OrderProduct, type WarehouseOrder } from '../api/agencyManagement';

export type OrderServiceType = 'ALL' | 'PURCHASE' | 'DELIVERY';
export type OrderScope = { memberId?: number; purchaseId?: number };
type NumberRow = Awaited<ReturnType<typeof warehouseApi.numbers>>[number];

export type ManagedOrder = {
  key: string;
  purchaseId: number | null;
  order: WarehouseOrder | null;
  internalNumber: string;
  memberId: number;
  memberName: string;
  productName: string;
  serviceType: 'PURCHASE' | 'DELIVERY';
  orderedDate: string;
  quantity: number | null;
  paymentAmount: number | null;
  paymentCurrency: string;
  orderStatus: string;
};

/** One source for the management table and every admin order selector. Reading never creates warehouse records. */
export async function loadOrderManagementList(query = '', type: OrderServiceType = 'PURCHASE', scope: OrderScope = {}) {
  const [allProducts, allOrders] = await Promise.all([
    agencyManagementApi.orderProducts(query.trim(), type),
    warehouseApi.orders(query.trim(), type, scope),
  ]);
  const inScope = (value: { memberId: number; purchaseId: number | null }) =>
    (scope.memberId === undefined || value.memberId === scope.memberId)
    && (scope.purchaseId === undefined || value.purchaseId === scope.purchaseId);
  const products: OrderProduct[] = type === 'DELIVERY' ? [] : allProducts.filter(inScope);
  const orders = allOrders.filter(order => inScope(order) && (type === 'ALL' || order.serviceType === type));
  const numberRows: NumberRow[] = [];
  for (let offset = 0; offset < products.length; offset += 500) {
    numberRows.push(...await warehouseApi.numbers(products.slice(offset, offset + 500).map(item => item.purchaseId)));
  }
  const numbers: Record<number, NumberRow> = Object.fromEntries(numberRows.map(row => [row.purchaseId, row]));
  const productIds = new Set(products.map(product => product.purchaseId));
  const standaloneOrders = orders.filter(order => order.purchaseId === null || !productIds.has(order.purchaseId));
  const entries: ManagedOrder[] = products.map(product => {
    const order = numbers[product.purchaseId]?.order ?? null;
    return {
      key: `purchase-${product.purchaseId}`, purchaseId: product.purchaseId, order,
      internalNumber: product.orderNumber, memberId: product.memberId, memberName: product.memberName,
      productName: product.productName, serviceType: order?.serviceType ?? 'PURCHASE',
      orderedDate: product.orderedDate, quantity: product.quantity, paymentAmount: product.paymentAmount,
      paymentCurrency: product.paymentCurrency ?? 'JPY', orderStatus: product.orderStatus,
    };
  });
  entries.push(...standaloneOrders.map(order => ({
    key: `warehouse-${order.id}`, purchaseId: order.purchaseId, order,
    internalNumber: order.orderNumber || `WH-${order.id}`, memberId: order.memberId,
    memberName: order.memberName || '회원', productName: order.productName, serviceType: order.serviceType,
    orderedDate: order.requestedAt.slice(0, 10), quantity: null, paymentAmount: null,
    paymentCurrency: 'JPY', orderStatus: '별도 신청 주문서',
  })));
  return { products, orders, numbers, standaloneOrders, entries };
}

/** Existing warehouse IDs remain stable; paid products are registered only when actually selected. */
export async function resolveManagedOrder(entry: ManagedOrder): Promise<WarehouseOrder> {
  if (entry.order) return { ...entry.order, orderNumber: entry.internalNumber, memberName: entry.memberName };
  if (entry.purchaseId === null) throw new Error('연결할 주문 상품이 없습니다. 목록을 새로고침해 주세요.');
  const order = await warehouseApi.registerPurchase(entry.purchaseId);
  return { ...order, orderNumber: entry.internalNumber, memberName: entry.memberName };
}
