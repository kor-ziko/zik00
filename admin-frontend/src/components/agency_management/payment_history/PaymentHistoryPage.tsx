import { Search } from 'lucide-react';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { agencyManagementApi, type PaymentHistory } from '../../../api/agencyManagement';
import { useAdminPageRefresh } from '../../../hooks/useAdminPageRefresh';
import { AgencyPageHeader } from '../AgencyManagementNav';

export function PaymentHistoryPage() {
  const [items, setItems] = useState<PaymentHistory[]>([]);
  const [query, setQuery] = useState('');
  const [message, setMessage] = useState('');
  const load = useCallback(async () => {
    setMessage('');
    try { setItems(await agencyManagementApi.paymentHistory()); }
    catch (error) { setMessage(errorOf(error)); }
  }, []);
  useEffect(() => { void load(); }, [load]);
  useAdminPageRefresh(load);
  const filtered = useMemo(() => items.filter((item) => `${item.orderNumber} ${item.memberName} ${item.memberId}`.toLowerCase().includes(query.trim().toLowerCase())), [items, query]);
  return <section className="admin-page">
    <AgencyPageHeader title="최초 주문 결제 내역" description="주문번호별 최종 결제금액을 확인합니다." />
    <div className="member-toolbar"><label className="admin-search-box"><Search size={17}/><input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="주문번호 또는 회원 검색"/></label><span>{filtered.length.toLocaleString()}건</span></div>
    {message && <p className="member-message error">{message}</p>}
    <div className="member-table-panel"><table className="member-data-table"><thead><tr><th>결제일</th><th>주문번호</th><th>회원</th><th>상품 수</th><th>결제 상태</th><th>결제금액</th></tr></thead><tbody>
      {filtered.map((item) => <tr key={item.orderNumber}><td>{date(item.paidDate)}</td><td>{item.orderNumber}</td><td><strong>{item.memberName}</strong><small>회원 #{item.memberId}</small></td><td>{item.productCount.toLocaleString()}개</td><td><span className={`member-status ${item.paymentStatus.includes('취소') ? 'rejected' : 'approved'}`}>{item.paymentStatus}</span></td><td><strong>{money(item.paymentAmount, item.currency)}</strong></td></tr>)}
      {filtered.length === 0 && <tr><td colSpan={6} className="member-empty">결제 내역이 없습니다.</td></tr>}
    </tbody></table></div>
  </section>;
}

function date(value: string) { return value ? new Date(`${value}T00:00:00`).toLocaleDateString('ko-KR') : '-'; }
function money(value: number, currency = 'JPY') { return new Intl.NumberFormat(currency === 'KRW' ? 'ko-KR' : 'ja-JP', { style: 'currency', currency, maximumFractionDigits: 0 }).format(value); }
function errorOf(error: unknown) { return error instanceof Error ? error.message : '결제 내역을 불러오지 못했습니다.'; }
