import { useEffect, useState } from 'react';
import { warehouseApi, type WarehouseOrder } from '../../../api/agencyManagement';

let carrierRequest: ReturnType<typeof warehouseApi.carriers> | undefined;
function loadCarriers() {
  return carrierRequest ??= warehouseApi.carriers().catch(error => { carrierRequest = undefined; throw error; });
}

export function OrderNumbersCells({ order, purchaseId, internalNumber, refresh }: {
  order: WarehouseOrder | null; purchaseId?: number; trackingEditable?: boolean;
  internalNumber: string; refresh: () => Promise<void>; primaryOnly?: boolean;
}) {
  const [tracking, setTracking] = useState(order?.localTrackingNumber ?? '');
  const [external, setExternal] = useState(order?.externalOrderNumber ?? '');
  const [carrier, setCarrier] = useState(order?.carrier ?? '');
  const [carriers, setCarriers] = useState<Array<{code: string; name: string}>>([]);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState('');
  useEffect(() => {
    let active = true;
    void loadCarriers().then(result => { if (active) setCarriers(result); })
      .catch(() => { if (active) setMessage('택배사 목록을 불러오지 못했습니다. 새로고침해 주세요.'); });
    return () => { active = false; };
  }, []);

  async function save() {
    setBusy(true); setMessage('');
    try {
      const target = order ?? await warehouseApi.registerPurchase(purchaseId!);
      await warehouseApi.references(target, tracking, external, carrier);
      await refresh();
    } catch (error) { setMessage(error instanceof Error ? error.message : '배송 정보를 저장하지 못했습니다.'); }
    finally { setBusy(false); }
  }

  return <>
    <td><strong>{internalNumber}</strong></td>
    <td><input aria-label={`${internalNumber} 판매처 오더넘버`} maxLength={100} value={external}
      disabled={busy} onChange={event => setExternal(event.target.value)} placeholder="쇼핑몰 주문번호" /></td>
    <td><input aria-label={`${internalNumber} 트래킹넘버`} maxLength={100} value={tracking}
      disabled={busy} onChange={event => setTracking(event.target.value)} placeholder="현지 운송장 번호" /></td>
    <td><select aria-label={`${internalNumber} 택배사`} value={carrier} disabled={busy}
      onChange={event => setCarrier(event.target.value)}>
      <option value="">택배사 선택</option>
      {carriers.map(item => <option key={item.code} value={item.code}>{item.name}</option>)}
    </select><button type="button" disabled={busy} onClick={() => void save()}>{busy ? '저장 중' : '배송 정보 저장'}</button>
      {message && <small role="alert">{message}</small>}</td>
  </>;
}
