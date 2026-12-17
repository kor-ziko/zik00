import { Coins, LogOut, Users } from 'lucide-react';
import { NavLink } from 'react-router-dom';

const pages = [
  ['/admin/members/list', '회원리스트', Users],
  ['/admin/members/withdrawn', '탈퇴회원', LogOut],
  ['/admin/members/reward-points', '적립포인트', Coins],
] as const;

export function MemberManagementNav() {
  return <ul className="admin-agency-submenu" aria-label="회원 관리 하위 메뉴">
    {pages.map(([to, label, Icon]) => (
      <li key={to}>
        <NavLink to={to} end><Icon size={15} aria-hidden="true" /><span>{label}</span></NavLink>
      </li>
    ))}
  </ul>;
}

export function MemberPageHeader({ title }: { title: string; description?: string }) {
  return <><div className="admin-page-header"><div><p className="admin-eyebrow">회원 관리</p><h1>{title}</h1></div></div></>;
}
