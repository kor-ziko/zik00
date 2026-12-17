import { ArrowRight, CheckCircle2, CircleDollarSign, Clock3, PackageCheck } from 'lucide-react';
import { useCallback, useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { NavLink } from 'react-router-dom';
import { agencyManagementApi, type AgencyDashboard } from '../../../api/agencyManagement';
import { useAdminPageRefresh } from '../../../hooks/useAdminPageRefresh';
import {LogisticsDelaySummary} from '../operations/LogisticsDelaySummary';
import { AgencyPageHeader } from '../AgencyManagementNav';
import {fulfillmentApi,type Parcel,type Adjustment,type InspectionView} from '../../../api/fulfillment';

export function AgencyDashboardPage() {
  const [data, setData] = useState<AgencyDashboard | null>(null);
  const [message, setMessage] = useState('');
  const [flow,setFlow]=useState<{parcels:Parcel[];adjustments:Adjustment[];inspections:InspectionView[]}|null>(null);
  const load = useCallback(async () => {
    setMessage('');
    try { const [data,parcels,adjustments,inspections]=await Promise.all([agencyManagementApi.dashboard(),fulfillmentApi.parcels(),fulfillmentApi.adjustments(),fulfillmentApi.inspections()]);setData(data);setFlow({parcels,adjustments,inspections}); }
    catch (error) { setMessage(errorOf(error)); }
  }, []);
  useEffect(() => { void load(); }, [load]);
  useAdminPageRefresh(load);

  return <section className="admin-page">
    <AgencyPageHeader title="구매·물류 운영 현황" description="결제 후 한국 현지 구매 → 입고·검수 → 선택 합배송·포장 → 국제배송 → 수령·차액 정산 순서로 처리합니다." />
    <LogisticsDelaySummary/><p><NavLink className="warehouse-action-button" to="/admin/agency/work-queue">통합 작업함 열기 — 입고·검수·출고 대기 모아보기</NavLink></p>
    {message && <p className="member-message error">{message}</p>}
    <div className="flow-dashboard-links">
      <NavLink to="/admin/agency/inspection">검수 대기·보류 <strong>{flow?flow.inspections.filter(v=>!v.receipt.dispatchedAt&&(!v.current||v.inspection?.result!=='PASS')).length:'—'}</strong></NavLink>
      <NavLink to="/admin/agency/packing">포장·정산 중 <strong>{flow?flow.parcels.filter(p=>p.state==='PACKING').length:'—'}</strong></NavLink>
      <NavLink to="/admin/agency/shipping">국제배송 중 <strong>{flow?flow.parcels.filter(p=>p.state==='SHIPPED').length:'—'}</strong></NavLink>
      <NavLink to="/admin/agency/settlements">추가 결제 대기 <strong>{flow?flow.adjustments.filter(a=>a.kind==='CHARGE'&&['PENDING','PAYMENT_PENDING'].includes(a.state)).length:'—'}</strong></NavLink>
      <NavLink to="/admin/agency/settlements">환불 대기 <strong>{flow?flow.adjustments.filter(a=>a.kind==='REFUND'&&a.state==='PENDING').length:'—'}</strong></NavLink>
    </div><p className="flow-description">검수는 최신 입고 500건, 포장·배송·차액 정산은 각 최신 200건 기준입니다. 전체 주문·원 결제 집계는 아래에서 확인하세요.</p>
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
