/** Korean seller -> Korean warehouse is still inbound, never international dispatch. */
export function orderGroup(status:string):'BUY'|'WAREHOUSE'|'SHIP'|'DONE'|'OTHER'{
 const value=status.replace(/\s/g,'');
 if(/배송완료|수령|delivered|completed/i.test(value))return 'DONE';
 if(/국내배송중|한국내배송|韓国内配送|LOCAL_SHIPPING/i.test(value))return 'BUY';
 if(/배송중|발송|shipping|shipped/i.test(value))return 'SHIP';
 if(/입고|검수|추가결제|포장|warehouse|inspection|packing/i.test(value))return 'WAREHOUSE';
 return /결제완료|구매|주문중|낙찰|paid|purchase|pending/i.test(value)?'BUY':'OTHER';
}
