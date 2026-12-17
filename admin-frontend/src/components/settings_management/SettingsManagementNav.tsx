import { Building2, Coins, CreditCard, FileText, Mail, MailCheck, MapPin, ShieldCheck, University, UsersRound } from 'lucide-react';import { NavLink } from 'react-router-dom';
const pages=[['/admin/settings/integrations','서비스 연결 설정',ShieldCheck],['/admin/settings/operations','서비스 상태·연결 점검',ShieldCheck],['/admin/settings/admins','관리자 계정 관리',ShieldCheck],['/admin/settings/member-grades','회원 등급 관리',UsersRound],['/admin/settings/referral-reward','추천인 수익 설정',Coins],['/admin/settings/country-payment-methods','결제수단 관리',CreditCard],['/admin/settings/marketplace','구매대행 설정',Coins],['/admin/settings/shipping-addresses','국내 배송지 주소 관리',MapPin],['/admin/settings/deposit-accounts','입금 계좌 관리',University],['/admin/settings/registration-terms','회원가입 약관 관리',FileText],['/admin/settings/mail-address','발신 메일 계정 설정',MailCheck],['/admin/settings/mail','메일 양식 관리',Mail],['/admin/settings/company-info','회사·사업자 정보',Building2]] as const;
export function SettingsManagementNav() {
  return <ul className="admin-agency-submenu" aria-label="환경설정 하위 메뉴">
    {pages.map(([to, label, Icon]) => (
      <li key={to}>
        <NavLink to={to} end><Icon size={15} aria-hidden="true" /><span>{label}</span></NavLink>
      </li>
    ))}
  </ul>;
}

export function SettingsPageHeader({title,description}:{title:string;description?:string}){return <><div className="admin-page-header"><div><p className="admin-eyebrow">환경설정</p><h1>{title}</h1>{description&&<p className="flow-description">{description}</p>}</div></div></>}
