import { CalendarDays, Search } from 'lucide-react';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { agencyManagementApi, type OrderProduct } from '../../../api/agencyManagement';
import { useAdminPageRefresh } from '../../../hooks/useAdminPageRefresh';
import { AgencyPageHeader } from '../AgencyManagementNav';

const statuses = ['결제완료', '테스트 결제완료', '상품 주문중', '국내 배송중', '국내 입고완료', '추가결제대기', '국제 배송중', '배송완료', '취소'];

export function OrderProductsPage() {
  const [items, setItems] = useState<OrderProduct[]>([]);
  const [query, setQuery] = useState('');
  const [orderDate, setOrderDate] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [message, setMessage] = useState('');
  const [savingId, setSavingId] = useState<number | null>(null);
  const [trackingNumbers, setTrackingNumbers] = useState<Record<number, string>>({});
  const [actualWeights, setActualWeights] = useState<Record<number, string>>({});
  const load = useCallback(async () => {
    setMessage('');
    try {
      const result = await agencyManagementApi.orderProducts();
      setItems(result);
      setTrackingNumbers(Object.fromEntries(result.map((item) => [item.purchaseId, item.trackingNumber ?? ''])));
      setActualWeights(Object.fromEntries(result.map((item) => [item.purchaseId, item.actualPackedWeightGrams ? String(item.actualPackedWeightGrams) : ''])));
    }
    catch (error) { setMessage(errorOf(error)); }
  }, []);
  useEffect(() => { void load(); }, [load]);
  useAdminPageRefresh(load);
  const filtered = useMemo(() => items.filter((item) => {
    const text = `${item.orderNumber} ${item.productName} ${item.memberName} ${item.memberId} ${item.trackingNumber ?? ''} ${item.sourceUrl ?? ''}`.toLowerCase();
    return (statusFilter === 'ALL' || item.orderStatus === statusFilter)
      && (!orderDate || item.orderedDate === orderDate)
      && text.includes(query.trim().toLowerCase());
  }), [items, orderDate, query, statusFilter]);
  const updateStatus = async (item: OrderProduct, orderStatus: string) => {
    setSavingId(item.purchaseId); setMessage('');
    try {
      const updated = await agencyManagementApi.updateOrderStatus(item.purchaseId, orderStatus);
      setItems((current) => current.map((value) => value.purchaseId === updated.purchaseId ? updated : value));
    } catch (error) { setMessage(errorOf(error)); }
    finally { setSavingId(null); }
  };
  const updateTrackingNumber = async (item: OrderProduct) => {
    setSavingId(item.purchaseId); setMessage('');
    try {
      const updated = await agencyManagementApi.updateTrackingNumber(item.purchaseId, trackingNumbers[item.purchaseId] ?? '');
      setItems((current) => current.map((value) => value.purchaseId === updated.purchaseId ? updated : value));
    } catch (error) { setMessage(errorOf(error)); }
    finally { setSavingId(null); }
  };
  const updateActualWeight = async (item: OrderProduct) => {
    const grams = Number(actualWeights[item.purchaseId]);
    if (!Number.isInteger(grams) || grams <= 0) { setMessage('실측 포장 무게를 g 단위로 입력해 주세요.'); return; }
    setSavingId(item.purchaseId); setMessage('');
    try {
      const updated = await agencyManagementApi.updateActualWeight(item.purchaseId, grams);
      setItems((current) => current.map((value) => value.purchaseId === updated.purchaseId ? updated : value));
    } catch (error) { setMessage(errorOf(error)); }
    finally { setSavingId(null); }
  };
  const markExtraPaymentPaid = async (item: OrderProduct) => {
    setSavingId(item.purchaseId); setMessage('');
    try {
      const updated = await agencyManagementApi.markExtraPaymentPaid(item.purchaseId);
      setItems((current) => current.map((value) => value.purchaseId === updated.purchaseId ? updated : value));
    } catch (error) { setMessage(errorOf(error)); }
    finally { setSavingId(null); }
  };

  return <section className="admin-page">
    <AgencyPageHeader title="주문상품관리" description="결제된 상품을 확인하고 구매부터 배송 완료까지 상태를 관리합니다." />
    <div className="member-toolbar">
      <label className="admin-search-box"><Search size={17}/><input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="주문번호, 상품명, 회원 검색"/></label>
      <label className="member-date-filter"><CalendarDays size={17}/><input type="date" aria-label="주문일 선택" value={orderDate} onChange={(event) => setOrderDate(event.target.value)}/></label>
      <select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}><option value="ALL">전체 상태</option>{statuses.map((status) => <option key={status} value={status}>{status}</option>)}</select>
    </div>
    {message && <p className="member-message error">{message}</p>}
    <div className="member-table-panel"><table className="member-data-table agency-order-table"><thead><tr><th>주문일</th><th>주문번호</th><th>회원</th><th>상품</th><th>수량</th><th>원본 판매가</th><th>실제 결제 상품금액</th><th>상품 URL</th><th>실측 포장 무게</th><th>추가 배송비</th><th>운송장 번호</th><th>진행 상태</th></tr></thead><tbody>
      {filtered.map((item) => <tr key={item.purchaseId}><td>{date(item.orderedDate)}</td><td>{item.orderNumber}</td><td><strong>{item.memberName}</strong><small>회원 #{item.memberId}</small></td><td>{item.productName}</td><td>{item.quantity.toLocaleString()}개</td><td>{item.sourceUnitPrice != null && item.sourceCurrency ? <strong>{money(item.sourceUnitPrice * item.quantity, item.sourceCurrency)}</strong> : '-'}</td><td><strong>{money(item.paymentAmount, item.paymentCurrency)}</strong></td><td>{item.sourceUrl ? <a className="source-product-link" href={item.sourceUrl} target="_blank" rel="noreferrer" title={item.sourceUrl}>{item.sourceUrl}</a> : '-'}</td><td><div className="tracking-number-editor"><input type="number" min="1" max="30000" aria-label={`${item.productName} 실측 포장 무게`} value={actualWeights[item.purchaseId] ?? ''} onChange={(event) => setActualWeights((current) => ({ ...current, [item.purchaseId]: event.target.value }))} placeholder={`예상 ${item.estimatedPackedWeightGrams ?? '-'}g`}/><button type="button" disabled={savingId === item.purchaseId} onClick={() => void updateActualWeight(item)}>반영</button></div></td><td>{item.extraShippingFeeJpy > 0 ? <div><strong>{money(item.extraShippingFeeJpy, 'JPY')}</strong><small>{item.extraPaymentStatus === 'PENDING' ? '결제 대기' : '결제 완료'}</small>{item.extraPaymentStatus === 'PENDING' && <button type="button" disabled={savingId === item.purchaseId} onClick={() => void markExtraPaymentPaid(item)}>입금 확인</button>}</div> : '-'}</td><td><div className="tracking-number-editor"><input aria-label={`${item.productName} 운송장 번호`} maxLength={100} value={trackingNumbers[item.purchaseId] ?? ''} onChange={(event) => setTrackingNumbers((current) => ({ ...current, [item.purchaseId]: event.target.value }))} placeholder="운송장 번호"/><button type="button" disabled={savingId === item.purchaseId} onClick={() => void updateTrackingNumber(item)}>저장</button></div></td><td><select aria-label={`${item.productName} 주문 상태`} value={item.orderStatus} disabled={savingId === item.purchaseId} onChange={(event) => void updateStatus(item, event.target.value)}>{!statuses.includes(item.orderStatus) && <option value={item.orderStatus}>{item.orderStatus}</option>}{statuses.map((status) => <option key={status} value={status}>{status}</option>)}</select></td></tr>)}
      {filtered.length === 0 && <tr><td colSpan={12} className="member-empty">주문 상품이 없습니다.</td></tr>}
    </tbody></table></div>
  </section>;
}

function date(value: string) { return value ? new Date(`${value}T00:00:00`).toLocaleDateString('ko-KR') : '-'; }
function money(value: number, currency = 'JPY') { return new Intl.NumberFormat(currency === 'KRW' ? 'ko-KR' : currency === 'JPY' ? 'ja-JP' : 'en-US', { style: 'currency', currency, maximumFractionDigits: 0 }).format(value); }
function errorOf(error: unknown) { return error instanceof Error ? error.message : '주문 상품을 불러오지 못했습니다.'; }
