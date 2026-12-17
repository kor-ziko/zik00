import {ClipboardList,CreditCard,LayoutDashboard,ShoppingBag,PackageCheck,Boxes,Truck,Receipt} from 'lucide-react';
import {NavLink} from 'react-router-dom';
const pages=[
 ['/admin/agency/dashboard','운영 현황',LayoutDashboard],
 ['/admin/agency/work-queue','통합 작업함',ClipboardList],
 ['/admin/agency/order-products','주문·결제 확인',ClipboardList],
 ['/admin/agency/purchase','한국 상품 구매 처리',ShoppingBag],
 ['/admin/agency/warehouse','창고 입고 등록',ClipboardList],
 ['/admin/agency/inspection','입고 상품 검수',PackageCheck],
 ['/admin/agency/packing','단독·합배송 포장',Boxes],
 ['/admin/agency/shipping','국제배송·수령',Truck],
 ['/admin/agency/settlements','추가 결제·환불',Receipt],
 ['/admin/agency/payment-history','최초 주문 결제 내역',CreditCard],
 ['/admin/agency/warehouse/no-data','주문서 미매칭 입고품',ClipboardList],
 ['/admin/agency/inbound-progress','입고 수량·누락 확인',ClipboardList],
 ['/admin/agency/evidence','입고·검수 사진',PackageCheck],
 ['/admin/agency/dispatch-scan','송장 등록·출고 스캔',Truck],
 ['/admin/agency/cases','반송·교환·사고',Receipt],
 ['/admin/agency/bulk','엑셀 일괄 작업',ClipboardList],
 ['/admin/agency/delays','지연 주문·알림 설정',LayoutDashboard],
] as const;
export function AgencyManagementNav() {
  return <ul className="admin-agency-submenu" aria-label="대행관리 하위 메뉴">
    {pages.map(([to, label, Icon]) => (
      <li key={to}>
        <NavLink to={to} end><Icon size={15} aria-hidden="true" /><span>{label}</span></NavLink>
      </li>
    ))}
  </ul>;
}
export function AgencyPageHeader({title,description}:{title:string;description?:string}){return <><div className="admin-page-header"><div><p className="admin-eyebrow">KOREA FIND. 구매·물류 운영</p><h1>{title}</h1>{description&&<p className="flow-description">{description}</p>}</div></div></>;}
