import { CheckCircle2, ExternalLink, Eye, EyeOff, Save, Search } from 'lucide-react';
import { useCallback, useEffect, useState, type CSSProperties } from 'react';
import { shoppingApiIntegrationApi, type ShoppingApiIntegration, type ShoppingApiSearchResult } from '../../../api/settingsManagement';
import { useAdminPageRefresh } from '../../../hooks/useAdminPageRefresh';
import { SettingsPageHeader } from '../SettingsManagementNav';

export function ShoppingApiIntegrationPage() {
  const [items, setItems] = useState<ShoppingApiIntegration[]>([]);
  const [selectedProvider, setSelectedProvider] = useState<ShoppingApiIntegration['provider']>('ELEVEN_ST');
  const [credentials, setCredentials] = useState<Record<string, string>>({});
  const [active, setActive] = useState(false);
  const [visibleFields, setVisibleFields] = useState<Record<string, boolean>>({});
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');
  const [query, setQuery] = useState('');
  const [searchResult, setSearchResult] = useState<ShoppingApiSearchResult | null>(null);
  const [searching, setSearching] = useState(false);
  const selected = items.find((item) => item.provider === selectedProvider);

  const load = useCallback(async () => {
    try { setItems(await shoppingApiIntegrationApi.findAll()); }
    catch (error) { setMessage(errorText(error)); }
  }, []);
  useEffect(() => { void load(); }, [load]);
  useAdminPageRefresh(load);
  useEffect(() => {
    setCredentials(selected?.values ?? {});
    setActive(selected?.active ?? false);
    setVisibleFields({});
    setSearchResult(null);
  }, [selected]);

  async function search(cursor?: string) {
    if (!selected?.active || !query.trim() || searching) return;
    setSearching(true); setMessage('');
    try { setSearchResult(await shoppingApiIntegrationApi.search(selected.provider, query.trim(), cursor)); }
    catch (error) { setMessage(errorText(error)); }
    finally { setSearching(false); }
  }

  async function save() {
    if (!selected?.supported || saving) return;
    if (active) {
      const missing = selected.credentialFields.find((field) => field.required
        && !credentials[field.key]?.trim() && !selected.configuredFields.includes(field.key));
      if (missing) { setMessage(`${missing.label}를 입력해주세요.`); return; }
    }
    setSaving(true); setMessage('');
    try {
      const saved = await shoppingApiIntegrationApi.save(selected.provider, {
        credentials: Object.fromEntries(Object.entries(credentials).map(([key, value]) => [key, value.trim()])), active,
      });
      setItems((current) => current.map((item) => item.provider === saved.provider ? saved : item));
      setCredentials(saved.values);
      setVisibleFields({});
      setMessage(active ? '인증 정보를 저장하고 연결을 확인했습니다.' : '인증 정보를 저장했습니다. 상품 검색에는 사용하지 않습니다.');
    } catch (error) { setMessage(errorText(error)); }
    finally { setSaving(false); }
  }

  return <section className="admin-page">
    <SettingsPageHeader title="API 연동" />
    <div className="settings-content-layout api-integration-layout">
      <aside className="settings-list">
        {items.map((item) => <button type="button" key={item.provider} disabled={saving || searching}
          className={item.provider === selectedProvider ? 'active' : ''} onClick={() => { setSelectedProvider(item.provider); setMessage(''); }}>
          <strong>{item.providerName}</strong>
          <span>{item.active ? '연결 확인 완료' : item.credentialConfigured ? '조건 저장됨 · 연결 대기' : item.connectionMode === 'PARTNER_JSON' ? '제휴 승인·명세 대기' : '인증 정보 대기'}</span>
        </button>)}
      </aside>
      {selected && <div className="settings-editor">
        <div className="shopping-api-heading">
          <div><strong>{selected.providerName}</strong><span>{selected.authenticationType}</span></div>
          <a href={selected.applicationUrl} target="_blank" rel="noreferrer">공식 안내 <ExternalLink size={14} /></a>
        </div>
        <p className="settings-help">{selected.description}</p>
        {selected.connectionMode === 'PARTNER_JSON' && <p className="settings-help">아직 인증 정보가 없다면 비워 둔 채 초안으로 저장할 수 있습니다. 제휴 승인 후 공식 상품 조회 주소·인증 정보·응답 항목을 등록하세요. JSON 방식 이외의 전용 서명·암호화 프로토콜은 별도 명세에 따른 연결 구현이 필요합니다.</p>}
        {selected.supported && <>
          {selected.credentialFields.map((field) => <label key={field.key} htmlFor={`api-${field.key}`}>
            {field.label}{field.required ? ' *' : ' (선택)'}
            <span className="mail-password-input">
              {['headers','queryParameters','requestBody'].includes(field.key) ? <textarea id={`api-${field.key}`}
                aria-label={field.label} rows={4} value={credentials[field.key] ?? ''} maxLength={2000}
                autoComplete="off" spellCheck={false} disabled={saving} style={field.secret && !visibleFields[field.key] ? { WebkitTextSecurity: 'disc' } as CSSProperties : undefined}
                placeholder={selected.configuredFields.includes(field.key) ? '저장됨 · 변경할 때만 입력' : field.placeholder}
                onChange={event => setCredentials(current => ({...current,[field.key]:event.target.value}))} /> :
              <input id={`api-${field.key}`} type={field.secret && !visibleFields[field.key] ? 'password' : 'text'}
                value={credentials[field.key] ?? ''} maxLength={2000} autoComplete="off" spellCheck={false} disabled={saving}
                placeholder={selected.configuredFields.includes(field.key) && field.secret ? '저장됨 · 변경할 때만 새 값 입력' : field.placeholder}
                onChange={(event) => setCredentials((current) => ({ ...current, [field.key]: event.target.value }))} />}
              {field.secret && <button type="button" aria-label={`${field.label} ${visibleFields[field.key] ? '숨기기' : '보기'}`}
                onClick={() => setVisibleFields((current) => ({ ...current, [field.key]: !current[field.key] }))}>
                {visibleFields[field.key] ? <EyeOff size={17} /> : <Eye size={17} />}
              </button>}
            </span>
          </label>)}
          <label className="settings-active"><input type="checkbox" checked={active} disabled={saving}
            onChange={(event) => setActive(event.target.checked)} /> 연결 확인 후 API 활성화</label>
          {selected.verifiedAt && <p className="api-verified"><CheckCircle2 size={16} /> 마지막 연결 확인: {new Date(selected.verifiedAt).toLocaleString('ko-KR')}</p>}
          <div className="settings-editor-footer"><span className="settings-secret-note">인증 정보는 암호화해 저장합니다. 빈칸은 기존 값을 유지하며, 새 값을 입력한 항목만 교체합니다.</span>
            <button className="admin-blue-outline-button" type="button" disabled={saving} onClick={() => void save()}>
              <Save size={16} />{saving ? '확인 중' : active ? '저장 및 연결 확인' : '저장'}
            </button>
          </div>
        </>}
        {selected.active && <form className="shopping-api-preview" onSubmit={event => {event.preventDefault();void search();}}>
          <h2>상품 검색으로 연결 확인</h2>
          <label>검색어<input value={query} maxLength={100} onChange={event=>{setQuery(event.target.value);setSearchResult(null);}} placeholder="상품명" disabled={searching}/></label>
          <button className="admin-blue-outline-button" disabled={searching||!query.trim()}><Search size={16}/>{searching?'조회 중':'API 상품 조회'}</button>
          {searchResult && <><p>현재 응답 {searchResult.items.length.toLocaleString()}개</p>
            <ul>{searchResult.items.map(item=><li key={item.productId}><a href={item.sourceUrl} target="_blank" rel="noreferrer">{item.name}</a> · {item.price.toLocaleString()}원</li>)}</ul>
            {searchResult.nextCursor&&<button type="button" disabled={searching} onClick={()=>void search(searchResult.nextCursor!)}>다음 페이지</button>}
          </>}
        </form>}
        {message && <p className="board-message" role="status">{message}</p>}
      </div>}
      {!selected && message && <p className="board-message" role="alert">{message}</p>}
    </div>
  </section>;
}
function errorText(error: unknown) { return error instanceof Error ? error.message : '요청을 처리하지 못했습니다.'; }
