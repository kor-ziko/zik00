import { ArrowRight, CheckCircle2, CircleDollarSign, Clock3, PackageCheck } from 'lucide-react';
import { useCallback, useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { NavLink } from 'react-router-dom';
import { agencyManagementApi, type AgencyDashboard } from '../../../api/agencyManagement';
import { useAdminPageRefresh } from '../../../hooks/useAdminPageRefresh';
import { AgencyPageHeader } from '../AgencyManagementNav';

export function AgencyDashboardPage() {
  const [data, setData] = useState<AgencyDashboard | null>(null);
  const [message, setMessage] = useState('');
  const load = useCallback(async () => {
    setMessage('');
    try { setData(await agencyManagementApi.dashboard()); }
    catch (error) { setMessage(errorOf(error)); }
  }, []);
  useEffect(() => { void load(); }, [load]);
  useAdminPageRefresh(load);

  return <section className="admin-page">
    <AgencyPageHeader title="대행종합관리" description="주문, 진행 상태와 결제 현황을 한 화면에서 확인합니다." />
    {message && <p className="member-message error">{message}</p>}
    <div className="agency-summary-grid">
      <Summary icon={<PackageCheck size={20}/>} label="전체 주문" value={`${data?.totalOrders ?? 0}건`} />
      <Summary icon={<Clock3 size={20}/>} label="오늘 주문" value={`${data?.todayOrders ?? 0}건`} />
      <Summary icon={<Clock3 size={20}/>} label="진행 중" value={`${data?.inProgressOrders ?? 0}건`} />
      <Summary icon={<CheckCircle2 size={20}/>} label="배송 완료" value={`${data?.completedOrders ?? 0}건`} />
      <Summary icon={<CircleDollarSign size={20}/>} label="총 결제금액" value={moneyTotals(data?.totalPaymentAmounts)} />
    </div>
    <div className="agency-dashboard-grid">
      <section className="agency-dashboard-panel"><header><div><h2>최근 주문 상품</h2><p>처리가 필요한 주문 상품을 확인합니다.</p></div><NavLink to="/admin/agency/order-products">전체 보기 <ArrowRight size={15}/></NavLink></header>
        <div className="member-table-panel"><table className="member-data-table"><thead><tr><th>주문일</th><th>상품</th><th>회원</th><th>상태</th></tr></thead><tbody>
          {data?.recentOrderProducts.map((item) => <tr key={item.purchaseId}><td>{date(item.orderedDate)}</td><td><strong>{item.productName}</strong><small>{item.orderNumber}</small></td><td>{item.memberName}</td><td><span className="member-status pending">{item.orderStatus}</span></td></tr>)}
          {data && data.recentOrderProducts.length === 0 && <tr><td colSpan={4} className="member-empty">주문 상품이 없습니다.</td></tr>}
        </tbody></table></div>
      </section>
      <section className="agency-dashboard-panel"><header><div><h2>최근 결제</h2><p>주문별 최종 결제금액입니다.</p></div><NavLink to="/admin/agency/payment-history">전체 보기 <ArrowRight size={15}/></NavLink></header>
        <div className="member-table-panel"><table className="member-data-table"><thead><tr><th>결제일</th><th>주문번호</th><th>회원</th><th>결제금액</th></tr></thead><tbody>
          {data?.recentPayments.map((item) => <tr key={item.orderNumber}><td>{date(item.paidDate)}</td><td>{item.orderNumber}</td><td>{item.memberName}</td><td><strong>{money(item.paymentAmount, item.currency)}</strong></td></tr>)}
          {data && data.recentPayments.length === 0 && <tr><td colSpan={4} className="member-empty">결제 내역이 없습니다.</td></tr>}
        </tbody></table></div>
      </section>
    </div>
  </section>;
}

function Summary({ icon, label, value }: { icon: ReactNode; label: string; value: string }) {
  return <article className="agency-summary-card"><span>{icon}</span><div><small>{label}</small><strong>{value}</strong></div></article>;
}
function date(value: string) { return value ? new Date(`${value}T00:00:00`).toLocaleDateString('ko-KR') : '-'; }
function money(value: number, currency = 'JPY') { return new Intl.NumberFormat(currency === 'KRW' ? 'ko-KR' : currency === 'JPY' ? 'ja-JP' : 'en-US', { style: 'currency', currency, maximumFractionDigits: 0 }).format(value); }
function moneyTotals(values?: Record<string, number>) { return values && Object.keys(values).length ? Object.entries(values).map(([currency, value]) => money(value, currency)).join(' · ') : '-'; }
function errorOf(error: unknown) { return error instanceof Error ? error.message : '대행 현황을 불러오지 못했습니다.'; }
