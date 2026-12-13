import { ClipboardList, CreditCard, LayoutDashboard } from 'lucide-react';
import { NavLink } from 'react-router-dom';

const pages = [
  ['/admin/agency/dashboard', '대행종합관리', LayoutDashboard],
  ['/admin/agency/warehouse', '입고 등록', ClipboardList],
  ['/admin/agency/warehouse/no-data', '노데이터 관리', ClipboardList],
  ['/admin/agency/order-products', '주문상품관리', ClipboardList],
  ['/admin/agency/payment-history', '결제내역', CreditCard],
] as const;

export function AgencyManagementNav() {
  return <nav className="agency-management-tabs" aria-label="대행 관리 메뉴">{pages.map(([to, label, Icon]) =>
    <NavLink key={to} to={to} end className={({ isActive }) => `agency-management-tab${isActive ? ' active' : ''}`}>
      <Icon size={16}/><span>{label}</span>
    </NavLink>)}</nav>;
}

export function AgencyPageHeader({ title }: { title: string; description?: string }) {
  return <><div className="admin-page-header"><div><p className="admin-eyebrow">대행 관리</p><h1>{title}</h1></div></div><AgencyManagementNav /></>;
}
