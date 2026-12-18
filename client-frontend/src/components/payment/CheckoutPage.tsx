import {uiText,uiFormat} from "../../i18n/text";
import Check from 'lucide-react/dist/esm/icons/check.js';
import ChevronRight from 'lucide-react/dist/esm/icons/chevron-right.js';
import CreditCard from 'lucide-react/dist/esm/icons/credit-card.js';
import MapPin from 'lucide-react/dist/esm/icons/map-pin.js';
import PackageCheck from 'lucide-react/dist/esm/icons/package-check.js';
import Smartphone from 'lucide-react/dist/esm/icons/smartphone.js';
import ShieldCheck from 'lucide-react/dist/esm/icons/shield-check.js';
import WalletCards from 'lucide-react/dist/esm/icons/wallet-cards.js';
import { useEffect, useMemo, useState } from 'react';
import { getMypageSection, type DeliveryAddress, type ProfileData } from '../../api/mypage';
import { preparePayment, simulatePaymentResult, startPayment, type PaymentPrepareResponse } from '../../api/payment';
import { ShoppingAuthRequiredError } from '../../api/shopping';
import { loginHref } from '../../auth/authNavigation';
import { useDisplayCurrency } from '../../hooks/useDisplayCurrency';
import SiteFooter from '../layout/SiteFooter';
import SiteHeader from '../layout/SiteHeader';

declare global {
  interface Window {
    EXIMBAY?: { request_pay: (request: Record<string, unknown>) => void };
  }
}

function loadEximbaySdk(src: string) {
  if (window.EXIMBAY) return Promise.resolve();
  return new Promise<void>((resolve, reject) => {
    const existing = document.querySelector<HTMLScriptElement>(`script[src="${src}"]`);
    const script = existing || Object.assign(document.createElement('script'), { src, async: true });
    script.addEventListener('load', () => resolve(), { once: true });
    script.addEventListener('error', () => reject(new Error(uiText("엑심베이 결제창을 불러오지 못했습니다."))), { once: true });
    if (!existing) document.head.appendChild(script);
  });
}

function selectedCartIds() {
  const raw = new URLSearchParams(window.location.search).get('items') || '';
  return [...new Set(raw.split(',').map(Number).filter((value) => Number.isInteger(value) && value > 0))];
}

function CheckoutPage() {
  const { currency: displayCurrency, format: formatDisplayPrice } = useDisplayCurrency();
  const displayPrice = (value: number, currency: 'KRW' | 'JPY') => formatDisplayPrice(value, currency) ?? '환율 계산 중';
  const cartItemIds = useMemo(selectedCartIds, []);
  const [addresses, setAddresses] = useState<DeliveryAddress[]>([]);
  const [addressId, setAddressId] = useState<number | null>(null);
  const [order, setOrder] = useState<PaymentPrepareResponse | null>(null);
  const [agreed, setAgreed] = useState(false);
  const [loading, setLoading] = useState(true);
  const [paying, setPaying] = useState(false);
  const [paymentMethod, setPaymentMethod] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    if (!cartItemIds.length) {
      setLoading(false);
      return;
    }
    getMypageSection('profile').then((value) => {
      const profile = value as ProfileData;
      setAddresses(profile.addresses);
      const initial = profile.addresses.find((address) => address.defaultAddress) || profile.addresses[0];
      if (initial) setAddressId(initial.id);
      else setLoading(false);
    }).catch((reason: unknown) => {
      setError(reason instanceof Error ? reason.message : uiText("배송지 정보를 불러오지 못했습니다."));
      setLoading(false);
    });
  }, [cartItemIds]);

  useEffect(() => {
    if (addressId === null || !cartItemIds.length) return;
    setLoading(true);
    setError('');
    setOrder(null);
    preparePayment(cartItemIds, addressId).then((value) => {
      setOrder(value);
      setPaymentMethod((current) => value.paymentMethods.some((method) => method.code === current)
        ? current
        : value.paymentMethods[0]?.code || '');
    }).catch((reason: unknown) => {
      if (reason instanceof ShoppingAuthRequiredError) {
        window.location.replace(loginHref(window.location.pathname + window.location.search));
        return;
      }
      setError(reason instanceof Error ? reason.message : uiText("주문 정보를 준비하지 못했습니다."));
    }).finally(() => setLoading(false));
  }, [addressId, cartItemIds]);

  const requestPayment = async () => {
    if (!order || !agreed || !paymentMethod || paying) return;
    if (!order.paymentEnabled) {
      setError(uiText("엑심베이 계약 정보 또는 공개 콜백 주소 설정이 완료되지 않았습니다."));
      return;
    }
    setPaying(true);
    setError('');
    try {
      const response = await startPayment(order.paymentId, paymentMethod);
      await loadEximbaySdk(response.sdkUrl);
      if (!window.EXIMBAY) throw new Error(uiText("엑심베이 결제 모듈을 시작하지 못했습니다."));
      window.EXIMBAY.request_pay(response.request);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : uiText("결제를 완료하지 못했습니다."));
    } finally {
      setPaying(false);
    }
  };

  const testPayment = async (result: 'success' | 'failure') => {
    if (!order || paying) return;
    setPaying(true);
    setError('');
    try {
      const response = await simulatePaymentResult(order.paymentId, result);
      window.location.assign(response.redirectUrl);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : uiText("테스트 결제 결과를 처리하지 못했습니다."));
      setPaying(false);
    }
  };

  return (
    <div className="app-shell shopping-page-shell">
      <SiteHeader />
      <main className="checkout-page header-inner">
        <nav className="information-breadcrumb" aria-label={uiText("현재 위치")}><a href="/">{uiText("홈")}</a><ChevronRight size={13} /><a href="/cart">{uiText("장바구니")}</a><ChevronRight size={13} /><span>{uiText("주문/결제")}</span></nav>
        <header className="shopping-page-heading"><p>CHECKOUT</p><h1>{uiText("주문/결제")}</h1><span>{uiText("배송지와 결제수단을 확인한 뒤 결제를 진행하세요.")}</span></header>
        {error && <p className="shopping-page-error" role="alert">{uiText(error)}<button type="button" onClick={() => setError('')}>{uiText("닫기")}</button></p>}
        {loading ? <div className="information-loading" role="status">{uiText("주문 정보를 준비하는 중입니다.")}</div> : !cartItemIds.length ? (
          <section className="shopping-empty"><PackageCheck size={34} /><h2>{uiText("결제할 상품이 선택되지 않았습니다.")}</h2><p>{uiText("장바구니에서 주문할 상품을 선택해 주세요.")}</p><a href="/cart">{uiText("장바구니로 돌아가기")}</a></section>
        ) : !addresses.length ? (
          <section className="shopping-empty"><MapPin size={34} /><h2>{uiText("등록된 배송지가 없습니다.")}</h2><p>{uiText("결제를 진행하려면 먼저 배송지를 등록해 주세요.")}</p><a href="/mypage/profile">{uiText("배송지 등록하기")}</a></section>
        ) : order ? (
          <div className="checkout-layout">
            <div className="checkout-main">
              <section className="checkout-section">
                <div className="checkout-section-title"><MapPin size={19} /><h2>{uiText("배송지")}</h2><a href="/mypage/profile">{uiText("배송지 관리")}</a></div>
                <div className="checkout-address-list">
                  {addresses.map((address) => <label className={addressId === address.id ? 'is-selected' : ''} key={address.id}><input type="radio" name="address" checked={addressId === address.id} onChange={() => setAddressId(address.id)} /><span><strong>{uiText(address.addressName)}{address.defaultAddress && <b>{uiText("기본")}</b>}</strong><small>{address.receiverName} · {address.receiverPhone}</small><small>〒{address.zipCode} {address.province} {address.detailAddress}</small></span></label>)}
                </div>
              </section>

              <section className="checkout-section">
                <div className="checkout-section-title"><PackageCheck size={19} /><h2>{uiText("주문 상품")}</h2><span>{uiText(order.items.length)}{uiText("건")}</span></div>
                <div className="checkout-product-list">
                  {order.items.map((item) => <article key={item.cartItemId}><img src={item.imageUrl || '/assets/product-shoes.webp'} alt={item.productName} /><div><small>{item.brand || '브랜드 정보 없음'}</small><h3>{item.productName}</h3>{Object.keys(item.selectedOptions).length ? <p>{Object.entries(item.selectedOptions).map(([name, value]) => `${name}: ${value}`).join(' / ')}</p> : <p>{uiText("단일 상품")}</p>}<span>{uiText("수량 ")}{uiText(item.quantity)}{uiText("개")}</span></div><strong>{displayPrice(item.subtotal, order.currency)}</strong></article>)}
                </div>
              </section>

              <section className="checkout-section">
                <div className="checkout-section-title"><CreditCard size={19} /><h2>{uiText("결제수단")}</h2></div>
                <div className="checkout-payment-methods" role="radiogroup" aria-label={uiText("결제수단 선택")}>
                  {order.paymentMethods.map((method) => {
                    const MethodIcon = method.code === 'P000' ? CreditCard : method.code === 'P354' ? Smartphone : WalletCards;
                    return <label className={paymentMethod === method.code ? 'is-selected' : ''} key={method.code}>
                      <input type="radio" name="paymentMethod" value={method.code} checked={paymentMethod === method.code} onChange={() => setPaymentMethod(method.code)} />
                      <MethodIcon size={23} />
                      <span><strong>{uiText(method.label)}</strong><small>{method.description}</small></span>
                      <Check className="checkout-payment-check" size={17} />
                    </label>;
                  })}
                </div>
                {!order.paymentMethods.length && <p className="checkout-config-notice">{uiText("사용 가능한 결제수단이 등록되지 않았습니다.")}</p>}
                <p className="checkout-provider-note">{uiText("선택한 결제수단의 엑심베이 보안 결제화면으로 이동합니다.")}</p>
                {!order.paymentEnabled && <p className="checkout-config-notice">{uiText("엑심베이 계약 정보와 공개 콜백 주소를 등록하면 실제 결제창이 열립니다.")}</p>}
                {order.testSimulationEnabled && <div className="checkout-test-payment">
                  <strong>{uiText("개발용 결제 결과 테스트")}</strong>
                  <span>{uiText("실제 결제 없이 결과 화면과 주문 저장을 확인합니다.")}</span>
                  <div><button type="button" disabled={paying} onClick={() => testPayment('success')}>{uiText("성공 테스트")}</button><button type="button" disabled={paying} onClick={() => testPayment('failure')}>{uiText("실패 테스트")}</button></div>
                </div>}
              </section>
            </div>

            <aside className="checkout-summary">
              <h2>{uiText("최종 결제 금액")}</h2><dl>
                <div><dt>{uiText("상품 금액")}</dt><dd>{displayPrice(order.productAmount, order.currency)}</dd></div>
                <div><dt>{uiText("국내 배송비")}</dt><dd>{displayPrice(order.domesticShippingFee, order.currency)}</dd></div>
                {order.agencyFee > 0 && <div><dt>{uiText("구매대행 수수료")}</dt><dd>{displayPrice(order.agencyFee, order.currency)}</dd></div>}
                <div><dt>{uiText("예상 국제배송비")}</dt><dd>{displayPrice(order.estimatedShippingFee, order.currency)}</dd></div>
              </dl>
              <p className="checkout-config-notice">{uiText("예상 국제배송비 범위 ")}{displayPrice(order.estimatedShippingMin, order.currency)}~{displayPrice(order.estimatedShippingMax, order.currency)} {uiText(" · 실측 배송비 차액은 입고 후 추가 청구 또는 환불됩니다.")}</p>
              <p className="checkout-config-notice">{uiText("일본 수입 관세와 소비세는 결제 금액에 포함되지 않으며, 수취인이 통관 또는 배송 과정에서 별도로 납부합니다.")}</p>
              <div className="checkout-total"><span>{uiText("결제 금액")}</span><strong>{displayPrice(order.totalAmount, order.currency)}</strong></div>
              {displayCurrency !== order.currency && <p className="checkout-config-notice">{uiText("실제 결제 통화: ")}{new Intl.NumberFormat('ja-JP', { style: 'currency', currency: order.currency, maximumFractionDigits: 0 }).format(order.totalAmount)}</p>}
              <label className="checkout-agreement"><input type="checkbox" checked={agreed} onChange={(event) => setAgreed(event.target.checked)} /><span>{uiText("주문 내용과 결제 정보를 확인했으며 구매에 동의합니다.")}</span></label>
              <button type="button" disabled={!agreed || !paymentMethod || paying} onClick={requestPayment}><Check size={18} />{paying ? uiText("결제창 연결 중") : uiFormat("{0} 결제하기",displayPrice(order.totalAmount, order.currency))}</button>
              <small><ShieldCheck size={15} />{uiText("결제 완료 여부와 금액은 서버에서 다시 확인합니다.")}</small>
            </aside>
          </div>
        ) : null}
      </main>
      <SiteFooter />
    </div>
  );
}

export default CheckoutPage;
