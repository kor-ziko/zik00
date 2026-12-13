import {OrderNumbersCells} from '../warehouse/OrderNumbersCells';
import { CalendarDays, Search } from 'lucide-react';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { agencyManagementApi, warehouseApi, type OrderProduct, type WarehouseOrder } from '../../../api/agencyManagement';
import { useAdminPageRefresh } from '../../../hooks/useAdminPageRefresh';
import { AgencyPageHeader } from '../AgencyManagementNav';
import { loadOrderManagementList, type OrderServiceType } from '../../../utils/orderManagementList';

const statuses = ['결제완료', '테스트 결제완료', '상품 주문중', '낙찰완료', '국내 배송중', '국내 입고완료', '추가결제대기', '국제 배송중', '배송완료', '취소'];

export function OrderProductsPage() {
  const navigate=useNavigate();
  async function openArrival(item:OrderProduct){try{const order=await warehouseApi.registerPurchase(item.purchaseId);navigate('/admin/agency/warehouse?orderId='+order.id)}catch(e){setMessage(errorOf(e))}}
  const [serviceType,setServiceType]=useState<OrderServiceType>('PURCHASE');
  const [orders,setOrders]=useState<WarehouseOrder[]>([]);
  const [numbers,setNumbers]=useState<Record<number,{order:WarehouseOrder|null;trackingEditable:boolean}>>({});
  const [loading,setLoading]=useState(false);
  const generation=useRef(0);
  const [items, setItems] = useState<OrderProduct[]>([]);
  const [query, setQuery] = useState('');
  const [orderDate, setOrderDate] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [message, setMessage] = useState('');
  const [savingId, setSavingId] = useState<number | null>(null);
  const [trackingNumbers, setTrackingNumbers] = useState<Record<number, string>>({});
  const load = useCallback(async () => {
    const request=++generation.current;
    setLoading(true);
    setMessage('');
    try {
      const result = await loadOrderManagementList(query, serviceType);
      if(request!==generation.current)return;
      setNumbers(result.numbers);
      setItems(result.products);
      setOrders(result.orders);
      setTrackingNumbers(Object.fromEntries(result.products.map((item) => [item.purchaseId, item.trackingNumber ?? ''])));
    }
    catch (error) { if(request===generation.current){setItems([]);setOrders([]);setMessage(errorOf(error));} }
    finally {if(request===generation.current)setLoading(false);}
  }, [query,serviceType]);
  useEffect(() => {setLoading(true);const timer=window.setTimeout(()=>void load(),300);return()=>{window.clearTimeout(timer);generation.current++;};}, [load]);
  useAdminPageRefresh(load);
  const filtered = useMemo(() => items.filter((item) => {
    return (statusFilter === 'ALL' || item.orderStatus === statusFilter)
      && (!orderDate || item.orderedDate === orderDate);
  }), [items, orderDate, statusFilter]);
  const standalone=useMemo(()=>orders.filter(order=>
    (order.purchaseId==null||!items.some(item=>item.purchaseId===order.purchaseId))
    &&statusFilter==='ALL'&&(!orderDate||order.requestedAt.slice(0,10)===orderDate)),[orders,items,statusFilter,orderDate]);
  const updateStatus = async (item: OrderProduct, orderStatus: string) => {
    setSavingId(item.purchaseId); setMessage('');
    try {
      const updated = await agencyManagementApi.updateOrderStatus(item.purchaseId, orderStatus);
      setItems((current) => current.map((value) => value.purchaseId === updated.purchaseId ? updated : value));
      const refs=await warehouseApi.numbers([item.purchaseId]);setNumbers(current=>({...current,...Object.fromEntries(refs.map(row=>[row.purchaseId,row]))}));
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

  return <section className="admin-page">
    <AgencyPageHeader title={serviceType==='DELIVERY'?'배송대행 주문관리':'구매대행 주문관리'} description="대행 유형에 맞는 외부 번호로 주문서를 검색하고 입고·배송 상태를 관리합니다." />
    <nav className="member-toolbar order-service-tabs" aria-label="주문 대행 유형"><button type="button" aria-pressed={serviceType==='PURCHASE'} onClick={()=>{setServiceType('PURCHASE');setStatusFilter('ALL');setQuery('')}}>구매대행 주문관리</button><button type="button" aria-pressed={serviceType==='DELIVERY'} onClick={()=>{setServiceType('DELIVERY');setStatusFilter('ALL');setQuery('')}}>배송대행 주문관리</button></nav>
    <div className="member-toolbar">
      <label className="admin-search-box"><Search size={17}/><input aria-label="주문서 및 외부 번호 검색" maxLength={100} value={query} onChange={(event) => setQuery(event.target.value)} placeholder="오더넘버 / 트래킹넘버 / 내부 주문번호 / 상품·회원 검색"/></label>

      <label className="member-date-filter"><CalendarDays size={17}/><input type="date" aria-label="주문일 선택" value={orderDate} onChange={(event) => setOrderDate(event.target.value)}/></label>
      {serviceType==='PURCHASE'&&<select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}><option value="ALL">전체 상태</option>{statuses.map((status) => <option key={status} value={status}>{status}</option>)}</select>}
    </div>
    <p>상품별로 판매처 오더넘버와 트래킹넘버를 모두 입력하고 택배사를 선택할 수 있습니다. 두 번호로 검색할 수 있으며 내부 주문번호는 별도로 유지합니다. 배송·별도 신청 주문서는 검색 결과 최신 100건까지 표시하며, 결제 상태 필터는 결제 상품에 적용됩니다.</p>
    {loading&&<p role="status">주문서를 검색하고 있습니다.</p>}
    {message && <p className="member-message error">{message}</p>}
    {serviceType==='DELIVERY'?<DeliveryOrdersTable orders={standalone} loading={loading} refresh={load}/>:<div className="member-table-panel"><table className="member-data-table agency-order-table"><thead><tr><th>주문일</th><th>내부 주문번호</th><th>판매처 오더넘버</th><th>트래킹넘버 (현지)</th><th>택배사</th><th>대행 유형</th><th>입고 등록</th><th>회원</th><th>상품</th><th>수량</th><th>원본 판매가</th><th>실제 결제 상품금액</th><th>상품 URL</th><th>실측 포장 무게</th><th>배송비 정산</th><th>국제배송 운송장 번호</th><th>진행 상태</th></tr></thead><tbody>
      {filtered.map((item) => <tr key={item.purchaseId}><td>{date(item.orderedDate)}</td><OrderNumbersCells primaryOnly key={'numbers-'+item.purchaseId+'-'+(numbers[item.purchaseId]?.order?.version??'new')+'-'+numbers[item.purchaseId]?.trackingEditable} order={numbers[item.purchaseId]?.order||null} purchaseId={item.purchaseId} trackingEditable={numbers[item.purchaseId]?.trackingEditable??false} internalNumber={item.orderNumber} refresh={load}/><td>{numbers[item.purchaseId]?.order?.serviceType==='DELIVERY'?'배송대행':'구매대행'}</td><td>{numbers[item.purchaseId]?.order?<Link to={'/admin/agency/warehouse?orderId='+numbers[item.purchaseId].order!.id}>입고 등록</Link>:<button onClick={()=>void openArrival(item)}>입고 등록</button>}</td><td><strong>{item.memberName}</strong><small>회원 #{item.memberId}</small></td><td>{item.productName}</td><td>{item.quantity.toLocaleString()}개</td><td>{item.sourceUnitPrice != null && item.sourceCurrency ? <strong>{money(item.sourceUnitPrice * item.quantity, item.sourceCurrency)}</strong> : '-'}</td><td><strong>{money(item.paymentAmount, item.paymentCurrency)}</strong></td><td>{item.sourceUrl ? <a className="source-product-link" href={item.sourceUrl} target="_blank" rel="noreferrer" title={item.sourceUrl}>{item.sourceUrl}</a> : '-'}</td><td>{item.actualPackedWeightGrams?item.actualPackedWeightGrams.toLocaleString()+'g':'포장 실측 대기'}<small>입고 등록에서 무게·치수·배송비 확정</small></td><td>{item.extraShippingFeeJpy > 0 ? <div><strong>{money(item.extraShippingFeeJpy, 'JPY')}</strong><small>{item.extraPaymentStatus === 'PENDING' ? '결제 대기' : '결제 완료'}</small><small>실측 배송비 청구서에서 PG 결제 확인</small></div> : '-'}</td><td><div className="tracking-number-editor"><input aria-label={`${item.productName} 운송장 번호`} maxLength={100} value={trackingNumbers[item.purchaseId] ?? ''} onChange={(event) => setTrackingNumbers((current) => ({ ...current, [item.purchaseId]: event.target.value }))} placeholder="최종 국제배송 운송장"/><button type="button" disabled={savingId === item.purchaseId} onClick={() => void updateTrackingNumber(item)}>저장</button></div></td><td><select aria-label={`${item.productName} 주문 상태`} value={item.orderStatus} disabled={savingId === item.purchaseId} onChange={(event) => void updateStatus(item, event.target.value)}>{!statuses.includes(item.orderStatus) && <option value={item.orderStatus}>{item.orderStatus}</option>}{statuses.map((status) => <option key={status} value={status}>{status}</option>)}</select></td></tr>)}
      {standalone.map(order=><tr key={'warehouse-'+order.id}><td>{date(order.requestedAt.slice(0,10))}</td><OrderNumbersCells primaryOnly key={'numbers-'+order.id+'-'+order.version} order={order} internalNumber={order.orderNumber||'WH-'+order.id} refresh={load}/><td>{order.serviceType==='DELIVERY'?'배송대행':'구매대행'}</td><td><Link to={'/admin/agency/warehouse?orderId='+order.id}>입고 등록</Link></td><td>{order.memberName||'회원'}<small>회원 #{order.memberId}</small></td><td>{order.productName}</td><td colSpan={8}>별도 신청 주문서 · 결제 상품 정보 없음</td></tr>)}
      {!loading&&filtered.length === 0&&standalone.length===0 && <tr><td colSpan={17} className="member-empty">검색 조건에 맞는 주문서가 없습니다.</td></tr>}
    </tbody></table></div>}
  </section>;
}

function date(value: string) { return value ? new Date(`${value}T00:00:00`).toLocaleDateString('ko-KR') : '-'; }
function money(value: number, currency = 'JPY') { return new Intl.NumberFormat(currency === 'KRW' ? 'ko-KR' : currency === 'JPY' ? 'ja-JP' : 'en-US', { style: 'currency', currency, maximumFractionDigits: 0 }).format(value); }
function errorOf(error: unknown) { return error instanceof Error ? error.message : '주문 상품을 불러오지 못했습니다.'; }

function DeliveryOrdersTable({orders,loading,refresh}:{orders:WarehouseOrder[];loading:boolean;refresh:()=>Promise<void>}){return <div className="member-table-panel"><table className="member-data-table"><thead><tr><th>신청일</th><th>내부 주문번호</th><th>판매처 오더넘버</th><th>트래킹넘버 (현지)</th><th>택배사</th><th>회원</th><th>상품</th><th>입고 등록</th></tr></thead><tbody>{orders.map(order=><tr key={order.id}><td>{date(order.requestedAt.slice(0,10))}</td><OrderNumbersCells primaryOnly key={order.id+':'+order.version} order={order} internalNumber={order.orderNumber||'WH-'+order.id} refresh={refresh}/><td>{order.memberName||'회원'}<small>회원 #{order.memberId}</small></td><td>{order.productName}</td><td><Link to={'/admin/agency/warehouse?orderId='+order.id}>입고 등록</Link></td></tr>)}{!loading&&!orders.length&&<tr><td colSpan={8}>검색 조건에 맞는 배송대행 주문서가 없습니다.</td></tr>}</tbody></table></div>;}
