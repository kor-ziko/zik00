import { Save } from 'lucide-react';
import { useCallback, useEffect, useState } from 'react';
import { getCountryPaymentCatalog, settingsEntryApi, type CountryPaymentCatalog, type SettingEntry } from '../../../api/settingsManagement';
import { useAdminPageRefresh } from '../../../hooks/useAdminPageRefresh';
import { SettingsPageHeader } from '../SettingsManagementNav';

const api = settingsEntryApi('country-payment-methods');

export function CountryPaymentMethodPage() {
  const [catalog, setCatalog] = useState<CountryPaymentCatalog>({ countries: [], paymentMethods: [] });
  const [items, setItems] = useState<SettingEntry[]>([]);
  const [countryCode, setCountryCode] = useState('');
  const [methods, setMethods] = useState<string[]>([]);
  const [message, setMessage] = useState('');
  const [saving, setSaving] = useState(false);

  const selectCountry = (code: string, entries = items) => {
    setCountryCode(code);
    setMethods((entries.find((item) => item.code === code)?.fields.paymentMethods ?? '').split(',').filter(Boolean));
    setMessage('');
  };

  const load = useCallback(async () => {
    try {
      const [nextCatalog, nextItems] = await Promise.all([getCountryPaymentCatalog(), api.findAll()]);
      setCatalog(nextCatalog);
      setItems(nextItems);
      const nextCountry = nextItems[0]?.code || nextCatalog.countries[0]?.code || '';
      selectCountry(nextCountry, nextItems);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : '설정을 불러오지 못했습니다.');
    }
  }, []);

  useEffect(() => { void load(); }, [load]);
  useAdminPageRefresh(load);

  const toggle = (code: string) => setMethods((current) => (
    current.includes(code) ? current.filter((item) => item !== code) : [...current, code]
  ));

  const save = async () => {
    if (!countryCode) return setMessage('국가를 선택해주세요.');
    if (!methods.length) return setMessage('결제수단을 하나 이상 선택해주세요.');
    const country = catalog.countries.find((item) => item.code === countryCode);
    const existing = items.find((item) => item.code === countryCode);
    const payload = {
      code: countryCode,
      name: country?.name ?? countryCode,
      content: null,
      fields: { paymentMethods: methods.join(',') },
      displayOrder: catalog.countries.findIndex((item) => item.code === countryCode) + 1,
      active: true,
    };
    setSaving(true);
    setMessage('');
    try {
      const saved = existing ? await api.update(existing.id, payload) : await api.create(payload);
      setItems((current) => existing ? current.map((item) => item.id === saved.id ? saved : item) : [...current, saved]);
      setMessage('국가별 결제수단을 저장했습니다.');
    } catch (error) {
      setMessage(error instanceof Error ? error.message : '저장하지 못했습니다.');
    } finally {
      setSaving(false);
    }
  };

  return <section className="admin-page">
    <SettingsPageHeader title="국가별 결제수단 관리" description="국가별 결제 화면에 노출할 Eximbay 결제수단을 설정합니다." />
    <div className="settings-content-layout singleton"><div className="settings-editor country-payment-editor">
      <label>국가<select value={countryCode} onChange={(event) => selectCountry(event.target.value)}><option value="" disabled hidden>국가를 선택하세요</option>{catalog.countries.map((country) => <option key={country.code} value={country.code}>{country.name} ({country.code})</option>)}</select></label>
      <div className="country-payment-methods"><strong>노출할 결제수단</strong>
        {catalog.paymentMethods.map((method) => <label key={method.code} className={methods.includes(method.code) ? 'selected' : ''}>
          <input type="checkbox" checked={methods.includes(method.code)} onChange={() => toggle(method.code)} />
          <span><b>{method.label}</b><small>{method.description}</small></span><code>{method.code}</code>
        </label>)}
        {!catalog.paymentMethods.length && <p>Eximbay 환경설정에 활성화된 결제수단이 없습니다.</p>}
      </div>
      <p className="settings-help">Eximbay 계약에서 승인된 결제수단만 선택해주세요. 국가 설정이 없으면 기존 환경설정의 결제수단을 노출합니다.</p>
      <div className="settings-editor-footer"><span /> <button className="admin-blue-outline-button" onClick={() => void save()} disabled={saving || !catalog.paymentMethods.length}><Save size={16}/>{saving ? '저장 중' : '저장'}</button></div>
      {message && <p className="board-message">{message}</p>}
    </div></div>
  </section>;
}
