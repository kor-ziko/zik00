import { Save } from 'lucide-react';
import { useCallback, useEffect, useState } from 'react';
import { getCountryPaymentCatalog, settingsEntryApi, type CountryPaymentCatalog, type SettingEntry } from '../../../api/settingsManagement';
import { useAdminPageRefresh } from '../../../hooks/useAdminPageRefresh';
import { SettingsPageHeader } from '../SettingsManagementNav';

const api = settingsEntryApi('country-payment-methods');

export function CountryPaymentMethodPage() {
  const [catalog, setCatalog] = useState<CountryPaymentCatalog>({ countries: [], paymentMethods: [] });
  const [items, setItems] = useState<SettingEntry[]>([]);
  const [countryCode, setCountryCode] = useState('JP');
  const [drafts, setDrafts] = useState<Record<string, string[]>>({});
  const [confirmed, setConfirmed] = useState<Record<string, boolean>>({});
  const [query, setQuery] = useState('');
  const [loaded, setLoaded] = useState(false);
  const [message, setMessage] = useState('');
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    try {
      const [nextCatalog, nextItems] = await Promise.all([getCountryPaymentCatalog(), api.findAll()]);
      setCatalog(nextCatalog);
      setItems(nextItems);
      setDrafts({});
      setConfirmed({});
      setLoaded(true);
      setMessage('');
    } catch (error) {
      setMessage(error instanceof Error ? error.message : '설정을 불러오지 못했습니다.');
    }
  }, []);

  useEffect(() => { void load(); }, [load]);
  useAdminPageRefresh(load);

  const existing = items.find(item => item.code.toUpperCase() === countryCode);
  const methods = drafts[countryCode] ?? (existing?.active ? (existing.fields.paymentMethods ?? '').split(',').filter(Boolean) : []);
  const countryMethods = catalog.paymentMethods.filter(method => countryCode === '*' || !method.countries.length || method.countries.includes(countryCode));
  const visibleMethods = countryMethods.filter(method => `${method.label} ${method.code} ${method.description}`.toLowerCase().includes(query.toLowerCase()));
  const hiddenSelected = methods.filter(code => !countryMethods.some(method => method.code === code));
  const toggle = (code: string) => {
    setDrafts(current => ({...current, [countryCode]: methods.includes(code) ? methods.filter(item => item !== code) : [...methods, code]}));
    setConfirmed(current => ({...current, [countryCode]: false}));
  };

  const save = async () => {
    if (countryCode === '*' || !loaded) return;
    if (hiddenSelected.length) return setMessage('선택 국가에 맞지 않는 기존 결제수단을 먼저 정리해주세요.');
    if (methods.length && !confirmed[countryCode]) return setMessage('선택한 수단의 계약·국가·통화 승인을 확인해주세요.');
    const country = catalog.countries.find((item) => item.code === countryCode);
    const payload = {
      code: countryCode,
      name: country?.name ?? countryCode,
      content: null,
      fields: { paymentMethods: methods.join(','), contractConfirmed: String(Boolean(confirmed[countryCode])) },
      displayOrder: catalog.countries.findIndex((item) => item.code === countryCode) + 1,
      active: true,
    };
    setSaving(true);
    setMessage('');
    try {
      const saved = existing ? await api.update(existing.id, payload) : await api.create(payload);
      setItems((current) => existing ? current.map((item) => item.id === saved.id ? saved : item) : [...current, saved]);
      setMessage(`${country?.name ?? countryCode} 결제수단 ${methods.length}개를 저장했습니다.${methods.length ? '' : ' 이 국가의 결제수단 노출을 중지했습니다.'}`);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : '저장하지 못했습니다.');
    } finally {
      setSaving(false);
    }
  };

  return <section className="admin-page">
    <SettingsPageHeader title="국가별 결제수단 관리" description="국가별 현지 결제수단과 공통 결제수단을 확인하고, 계약 승인된 수단만 사용자 화면에 노출합니다." />
    <div className="settings-content-layout singleton"><div className="settings-editor country-payment-editor">
      <div className="country-payment-toolbar">
        <label>고객 국가<select aria-label="고객 국가" value={countryCode} disabled={saving || !loaded} onChange={e => {setCountryCode(e.target.value);setMessage('');setQuery('');}}><option value="JP">일본 (JP)</option><option value="KR">대한민국 (KR)</option>{catalog.countries.filter(country => !['JP','KR'].includes(country.code)).map(country => <option key={country.code} value={country.code}>{country.name} ({country.code})</option>)}<option value="*">전체 결제수단 목록 · 조회용</option></select></label>
        <label>결제수단 검색<input aria-label="결제수단 검색" value={query} onChange={e => setQuery(e.target.value)} placeholder="이름 또는 코드" /></label>
      </div>
      <p className="settings-help">현재 국가 후보 {countryMethods.length}개 / 전체 {catalog.paymentMethods.length}개 · 선택 {countryCode === '*' ? '조회 전용' : `${methods.length}개`}. 국가 선택은 고객 결제수단 분류이며 배송 목적지를 바꾸지 않습니다.</p>
      {hiddenSelected.length > 0 && countryCode !== '*' && <div role="alert" className="country-payment-warning">이 국가에 맞지 않는 기존 코드: {hiddenSelected.join(', ')} <button type="button" disabled={saving} onClick={() => {setDrafts(current => ({...current,[countryCode]: methods.filter(code => !hiddenSelected.includes(code))}));setConfirmed(current => ({...current,[countryCode]:false}));}}>기존 선택 정리</button></div>}
      {['국가별 결제수단','공통 카드·해외 결제','국가·통화 추가 확인'].map(category => <div key={category} className="country-payment-methods"><strong>{category}</strong>
        {visibleMethods.filter(method => method.category === category).map(method => <label key={method.code} className={countryCode !== '*' && methods.includes(method.code) ? 'selected' : ''}>
          <input type="checkbox" checked={countryCode !== '*' && methods.includes(method.code)} disabled={saving || countryCode === '*'} onChange={() => toggle(method.code)} />
          <span><b>{method.label}</b><small>{method.description}</small>{countryCode === '*' && <small>{method.countries.map(code => catalog.countries.find(country => country.code === code)?.name ?? code).join(', ') || '공통 후보 · 국가·통화·계약 확인 필요'}</small>}</span><code>{method.code}</code>
        </label>)}
        {!visibleMethods.some(method => method.category === category) && <p>해당하는 항목이 없습니다.</p>}
      </div>)}
      <p className="settings-help">목록은 Eximbay 공개 결제수단 코드 기준입니다. 국가별 현지 수단과 공통 후보를 구분한 것이며, 실제 사용 가능 여부·통화·기기는 상점 계약에 따라 달라집니다. 새 항목은 자동 활성화하지 않습니다. 저장된 국가 설정이 없으면 국가에 맞는 기존 서버 기본값을 사용합니다.</p>
      <a href="https://developer.eximbay.com/eng/eximbay/api_sdk/code-organization.html" target="_blank" rel="noreferrer">Eximbay 공식 코드 목록 (2026-12-17 확인)</a>
      {countryCode !== '*' && <><label className="country-payment-confirm"><input type="checkbox" checked={Boolean(confirmed[countryCode])} disabled={saving} onChange={e => setConfirmed(current => ({...current,[countryCode]:e.target.checked}))} />선택한 수단이 이 상점의 MID·결제 통화·고객 국가에서 사용 승인되었음을 확인했습니다. (수동 확인)</label>
      <div className="settings-editor-footer"><button type="button" disabled={saving} onClick={() => {setDrafts(current => ({...current,[countryCode]:[]}));setConfirmed(current => ({...current,[countryCode]:false}));}}>전체 선택 해제</button><button className="admin-blue-outline-button" onClick={() => void save()} disabled={saving || !loaded || hiddenSelected.length > 0 || methods.length > 0 && !confirmed[countryCode]}><Save size={16}/>{saving ? '저장 중' : '선택 국가에 저장'}</button></div></>}
      {message && <p className="board-message">{message}</p>}
    </div></div>
  </section>;
}
