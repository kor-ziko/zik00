import { useEffect, useState, type ClipboardEvent } from 'react';
import { warehouseApi, type WarehouseOrder } from '../../../api/agencyManagement';
import './OrderNumbersCells.css';

function numberFields(value?:string|null){
  const numbers=(value??'').split(/[\r\n,;]+/).map(number=>number.trim()).filter(Boolean);
  while(numbers.length<2)numbers.push('');
  return numbers;
}

let carrierRequest: ReturnType<typeof warehouseApi.carriers> | undefined;
function loadCarriers() {
  return carrierRequest ??= warehouseApi.carriers().catch(error => { carrierRequest = undefined; throw error; });
}

export function OrderNumbersCells({ order, purchaseId, internalNumber, refresh }: {
  order: WarehouseOrder | null; purchaseId?: number; trackingEditable?: boolean;
  internalNumber: string; refresh: () => Promise<void>; primaryOnly?: boolean;
}) {
  const [tracking, setTracking] = useState(()=>numberFields(order?.localTrackingNumber));
  const [external, setExternal] = useState(()=>numberFields(order?.externalOrderNumber));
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
      await warehouseApi.references(target, tracking.map(value=>value.trim()).filter(Boolean).join('\n'), external.map(value=>value.trim()).filter(Boolean).join('\n'), carrier);
      await refresh();
    } catch (error) { setMessage(error instanceof Error ? error.message : '배송 정보를 저장하지 못했습니다.'); }
    finally { setBusy(false); }
  }

  function pasteNumber(event:ClipboardEvent<HTMLInputElement>){
    if(/[\r\n,;]/.test(event.clipboardData.getData('text').trim())){
      event.preventDefault();setMessage('한 칸에는 번호 한 개만 입력해 주세요. 두 번째 번호는 아래 칸에 입력하세요.');
    }
  }
  function fields(values:string[],update:(values:string[])=>void,label:string){
    return <div className="order-number-fields" role="group" aria-label={`${internalNumber} ${label} 입력`}>
      {values.map((value,index)=><input key={index} type="text" aria-label={`${internalNumber} ${label} ${index+1}`} maxLength={100} value={value} disabled={busy} autoComplete="off" spellCheck={false}
        onPaste={pasteNumber} onChange={event=>{
          if(/[\r\n,;]/.test(event.target.value)){setMessage('한 칸에는 번호 한 개만 입력해 주세요.');return;}
          update(values.map((previous,i)=>i===index?event.target.value:previous));setMessage('');
        }}/>)}
    </div>;
  }
  return <>
    <td><strong>{internalNumber}</strong></td>
    <td>{fields(external,setExternal,'판매처 오더넘버')}</td>
    <td>{fields(tracking,setTracking,'트래킹넘버')}</td>
    <td><select aria-label={`${internalNumber} 택배사`} value={carrier} disabled={busy}
      onChange={event => setCarrier(event.target.value)}>
      <option value="">택배사 선택</option>
      {carriers.map(item => <option key={item.code} value={item.code}>{item.name}</option>)}
    </select><button type="button" disabled={busy} onClick={() => void save()}>{busy ? '저장 중' : '배송 정보 저장'}</button>
      {message && <small role="alert">{message}</small>}</td>
  </>;
}
