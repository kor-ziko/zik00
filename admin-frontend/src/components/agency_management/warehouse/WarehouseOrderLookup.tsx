import { useCallback, useEffect, useMemo, useRef, useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { warehouseApi, type WarehouseOrder } from '../../../api/agencyManagement';
import { loadOrderManagementList, resolveManagedOrder, type ManagedOrder, type OrderServiceType } from '../../../utils/orderManagementList';
import { OrderNumbersCells } from './OrderNumbersCells';
import './WarehousePage.css';

export function WarehouseOrderLookup({ memberId, purchaseId, editable = true, onPick, initialQuery = '', serviceType,
  title = '주문상품관리 목록에서 주문서 선택' }: {
  memberId?: number; purchaseId?: number; editable?: boolean; initialQuery?: string;
  serviceType?: OrderServiceType; onPick?: (order: WarehouseOrder) => Promise<void>; title?: string;
}) {
  const navigate = useNavigate();
  const [query, setQuery] = useState(initialQuery);
  const [type, setType] = useState<OrderServiceType>(purchaseId ? 'PURCHASE' : serviceType ?? 'PURCHASE');
  const [entries, setEntries] = useState<ManagedOrder[]>([]);
  const [carriers, setCarriers] = useState<Record<string, string>>({});
  const [date, setDate] = useState('');
  const [status, setStatus] = useState('ALL');
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState('');
  const sequence = useRef(0);
  const mounted = useRef(true);

  const load = useCallback(async () => {
    const request = ++sequence.current;
    setBusy(true); setMessage('');
    try {
      const result = await loadOrderManagementList(query, type, { memberId, purchaseId });
      if (request === sequence.current && mounted.current) setEntries(result.entries);
    } catch (error) {
      if (request === sequence.current && mounted.current) { setEntries([]); setMessage(errorText(error)); }
    } finally { if (request === sequence.current && mounted.current) setBusy(false); }
  }, [query, type, memberId, purchaseId]);

  useEffect(() => {
    mounted.current = true;
    void warehouseApi.carriers().then(result => {
      if (mounted.current) setCarriers(Object.fromEntries(result.map(carrier => [carrier.code, carrier.name])));
    }).catch(() => {});
    return () => { mounted.current = false; sequence.current++; };
  }, []);
  useEffect(() => {
    const timer = window.setTimeout(() => void load(), 300);
    return () => { window.clearTimeout(timer); sequence.current++; };
  }, [load]);

  const filtered = useMemo(() => entries.filter(entry => (!date || entry.orderedDate === date)
    && (status === 'ALL' || entry.orderStatus === status)), [entries, date, status]);
  const statuses = useMemo(() => [...new Set(entries.map(entry => entry.orderStatus))], [entries]);

  async function pick(entry: ManagedOrder) {
    if (busy) return;
    setBusy(true); setMessage('');
    try {
      const order = await resolveManagedOrder(entry);
      if (!mounted.current) return;
      if (onPick) await onPick(order);
      else navigate(`/admin/agency/warehouse?orderId=${order.id}`);
    } catch (error) { if (mounted.current) setMessage(errorText(error)); }
    finally { if (mounted.current) setBusy(false); }
  }
  function search(event: FormEvent) { event.preventDefault(); void load(); }

  return <section className="warehouse-panel warehouse-order-lookup">
    <h2>{title}</h2>
    <p>주문상품관리와 같은 상품 목록입니다. 오더넘버·트래킹넘버·내부 주문번호·상품·회원으로 검색할 수 있습니다.</p>
    {memberId !== undefined && <p>회원 #{memberId}의 주문 상품만 표시합니다.{purchaseId !== undefined && ` 상품 #${purchaseId}의 주문서입니다.`}</p>}
    <form className="warehouse-tools" onSubmit={search}>
      <select aria-label="주문서 대행 유형" disabled={purchaseId !== undefined || serviceType !== undefined || busy}
        value={type} onChange={event => { setType(event.target.value as OrderServiceType); setStatus('ALL'); }}>
        <option value="PURCHASE">구매대행 주문관리</option><option value="DELIVERY">배송대행 주문관리</option><option value="ALL">전체</option>
      </select>
      <input aria-label="주문 상품 검색" maxLength={100} value={query} onChange={event => setQuery(event.target.value)}
        placeholder="오더넘버 / 트래킹넘버 / 내부 주문번호 / 상품·회원" />
      <input type="date" aria-label="주문일 선택" value={date} onChange={event => setDate(event.target.value)} />
      <select aria-label="주문 상태 선택" value={status} onChange={event => setStatus(event.target.value)}>
        <option value="ALL">전체 상태</option>{statuses.map(value => <option key={value}>{value}</option>)}
      </select><button disabled={busy}>검색</button>
    </form>
    {message && <p role="alert">{message}</p>}{busy && <p role="status">주문 상품을 확인하고 있습니다.</p>}
    <small>검색 결과 {filtered.length.toLocaleString()}건 · 결제 상품과 별도 신청 주문서를 함께 표시합니다. 별도 신청 주문서는 주문상품관리와 동일하게 최신 검색 결과 최대 100건입니다.</small>
    <div className="warehouse-table"><table className="member-data-table"><thead><tr>
      <th>주문일</th><th>내부 주문번호</th><th>판매처 오더넘버</th><th>트래킹넘버 (현지)</th><th>택배사</th>
      <th>회원</th><th>상품</th><th>수량</th><th>결제 상품금액</th><th>진행 상태</th><th>선택</th>
    </tr></thead><tbody>
      {filtered.map(entry => <tr key={`${entry.key}:${entry.order?.version ?? 'new'}`}>
        <td>{entry.orderedDate}</td>
        {editable ? <OrderNumbersCells order={entry.order} purchaseId={entry.purchaseId ?? undefined}
          internalNumber={entry.internalNumber} refresh={load} /> : <>
          <td><strong>{entry.internalNumber}</strong></td><td>{entry.order?.externalOrderNumber || '—'}</td>
          <td>{entry.order?.localTrackingNumber || '—'}</td><td>{carriers[entry.order?.carrier ?? ''] || entry.order?.carrier || '—'}</td>
        </>}
        <td>{entry.memberName}<small>회원 #{entry.memberId}</small></td><td>{entry.productName}</td>
        <td>{entry.quantity === null ? '—' : `${entry.quantity.toLocaleString()}개`}</td>
        <td>{entry.paymentAmount === null ? '별도 신청 주문서' : new Intl.NumberFormat('ko-KR', {
          style: 'currency', currency: entry.paymentCurrency, maximumFractionDigits: 0,
        }).format(entry.paymentAmount)}</td>
        <td>{entry.orderStatus}</td><td><button type="button" disabled={busy || entry.orderStatus === '취소'} onClick={() => void pick(entry)}>
          {onPick ? '이 상품 선택' : '입고 등록'}
        </button></td>
      </tr>)}
      {!busy && !filtered.length && <tr><td colSpan={11}>검색 조건에 맞는 주문 상품이 없습니다.</td></tr>}
    </tbody></table></div>
  </section>;
}

function errorText(error: unknown) { return error instanceof Error ? error.message : '주문 상품을 처리하지 못했습니다.'; }
