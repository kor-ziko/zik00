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
import type { DisplayCurrency, Locale } from '../../locale';
import { useLocale } from '../../locale';
import SiteFooter from '../layout/SiteFooter';
import SiteHeader from '../layout/SiteHeader';

declare global {
  interface Window {
    EXIMBAY?: { request_pay: (request: Record<string, unknown>) => void };
  }
}

const checkoutCopy: Record<Locale, Record<string, string>> = {
  ko: { exchangeLoading: '환율 계산 중', addressLoadFailed: '배송지 정보를 불러오지 못했습니다.', orderFailed: '주문 정보를 준비하지 못했습니다.', configRequired: '엑심베이 계약 정보 또는 공개 콜백 주소 설정이 완료되지 않았습니다.', sdkFailed: '엑심베이 결제창을 불러오지 못했습니다.', moduleFailed: '엑심베이 결제 모듈을 시작하지 못했습니다.', paymentFailed: '결제를 완료하지 못했습니다.', testFailed: '테스트 결제 결과를 처리하지 못했습니다.', location: '현재 위치', home: '홈', cart: '장바구니', checkout: '주문/결제', heading: '주문/결제', intro: '배송지와 결제수단을 확인한 뒤 결제를 진행하세요.', close: '닫기', preparing: '주문 정보를 준비하는 중입니다.', noItems: '결제할 상품이 선택되지 않았습니다.', selectCart: '장바구니에서 주문할 상품을 선택해 주세요.', backCart: '장바구니로 돌아가기', noAddress: '등록된 배송지가 없습니다.', addAddressFirst: '결제를 진행하려면 먼저 배송지를 등록해 주세요.', addAddress: '배송지 등록하기', address: '배송지', manageAddress: '배송지 관리', default: '기본', orderItems: '주문 상품', count: '건', brandUnknown: '브랜드 정보 없음', single: '단일 상품', quantity: '수량', unit: '개', paymentMethod: '결제수단', paymentMethodSelect: '결제수단 선택', methodDescription: '선택한 방식으로 안전하게 결제합니다.', noMethods: '사용 가능한 결제수단이 등록되지 않았습니다.', provider: '선택한 결제수단의 엑심베이 보안 결제화면으로 이동합니다.', providerConfig: '엑심베이 계약 정보와 공개 콜백 주소를 등록하면 실제 결제창이 열립니다.', devTest: '개발용 결제 결과 테스트', devTestHelp: '실제 결제 없이 결과 화면과 주문 저장을 확인합니다.', successTest: '성공 테스트', failureTest: '실패 테스트', finalAmount: '최종 결제 금액', productAmount: '상품 금액', domesticShipping: '국내 배송비', agencyFee: '구매대행 수수료', internationalShipping: '예상 국제배송비', shippingRange: '예상 국제배송비 범위', shippingAdjustment: '실측 배송비 차액은 입고 후 추가 청구 또는 환불됩니다.', taxNotice: '수입 관세와 현지 세금은 결제 금액에 포함되지 않으며, 수취인이 별도로 납부합니다.', paymentAmount: '결제 금액', actualCurrency: '실제 결제 통화', agreement: '주문 내용과 결제 정보를 확인했으며 구매에 동의합니다.', connecting: '결제창 연결 중', pay: '결제하기', verification: '결제 완료 여부와 금액은 서버에서 다시 확인합니다.', card: '신용·체크카드', convenience: '일본 편의점 결제', virtualAccount: '해외 가상계좌' },
  ja: { exchangeLoading: '為替換算中', addressLoadFailed: '配送先情報を読み込めませんでした。', orderFailed: '注文情報を準備できませんでした。', configRequired: 'Eximbayの契約情報または公開コールバックURLが設定されていません。', sdkFailed: 'Eximbay決済画面を読み込めませんでした。', moduleFailed: 'Eximbay決済モジュールを開始できませんでした。', paymentFailed: '決済を完了できませんでした。', testFailed: 'テスト決済結果を処理できませんでした。', location: '現在地', home: 'ホーム', cart: 'カート', checkout: '注文・決済', heading: '注文・決済', intro: '配送先と決済方法を確認して決済を進めてください。', close: '閉じる', preparing: '注文情報を準備しています。', noItems: '決済する商品が選択されていません。', selectCart: 'カートから注文する商品を選択してください。', backCart: 'カートに戻る', noAddress: '登録済みの配送先がありません。', addAddressFirst: '決済前に配送先を登録してください。', addAddress: '配送先を登録', address: '配送先', manageAddress: '配送先管理', default: '基本', orderItems: '注文商品', count: '件', brandUnknown: 'ブランド情報なし', single: '単一商品', quantity: '数量', unit: '個', paymentMethod: '決済方法', paymentMethodSelect: '決済方法を選択', methodDescription: '選択した方法で安全に決済します。', noMethods: '利用可能な決済方法が登録されていません。', provider: '選択した方法のEximbayセキュア決済画面へ移動します。', providerConfig: 'Eximbayの契約情報と公開コールバックURLを登録すると実決済画面が開きます。', devTest: '開発用決済結果テスト', devTestHelp: '実決済なしで結果画面と注文保存を確認します。', successTest: '成功テスト', failureTest: '失敗テスト', finalAmount: '最終決済金額', productAmount: '商品金額', domesticShipping: '韓国内送料', agencyFee: '購入代行手数料', internationalShipping: '予想国際送料', shippingRange: '予想国際送料の範囲', shippingAdjustment: '実測送料との差額は入庫後に追加請求または返金されます。', taxNotice: '輸入関税と現地税は決済金額に含まれず、受取人が別途支払います。', paymentAmount: '決済金額', actualCurrency: '実際の決済通貨', agreement: '注文内容と決済情報を確認し、購入に同意します。', connecting: '決済画面に接続中', pay: '決済する', verification: '決済完了と金額はサーバーで再確認します。', card: 'クレジット・デビットカード', convenience: '日本のコンビニ決済', virtualAccount: '海外仮想口座' },
  en: { exchangeLoading: 'Converting currency', addressLoadFailed: 'Could not load delivery addresses.', orderFailed: 'Could not prepare the order.', configRequired: 'Eximbay contract details or the public callback URL have not been configured.', sdkFailed: 'Could not load the Eximbay checkout.', moduleFailed: 'Could not start the Eximbay payment module.', paymentFailed: 'Could not complete the payment.', testFailed: 'Could not process the test payment result.', location: 'Current location', home: 'Home', cart: 'Cart', checkout: 'Checkout', heading: 'Checkout', intro: 'Review your delivery address and payment method before paying.', close: 'Close', preparing: 'Preparing your order.', noItems: 'No items selected for payment.', selectCart: 'Select the items you want to order from your cart.', backCart: 'Back to cart', noAddress: 'No delivery address is registered.', addAddressFirst: 'Register a delivery address before continuing.', addAddress: 'Add delivery address', address: 'Delivery address', manageAddress: 'Manage addresses', default: 'Default', orderItems: 'Order items', count: 'items', brandUnknown: 'Brand unavailable', single: 'Single item', quantity: 'Quantity', unit: '', paymentMethod: 'Payment method', paymentMethodSelect: 'Select payment method', methodDescription: 'Pay securely with this method.', noMethods: 'No payment methods are available.', provider: 'You will continue to Eximbay’s secure checkout for the selected method.', providerConfig: 'Add the Eximbay contract details and public callback URL to open the live checkout.', devTest: 'Development payment result test', devTestHelp: 'Verify the result screen and order storage without a live payment.', successTest: 'Test success', failureTest: 'Test failure', finalAmount: 'Order total', productAmount: 'Products', domesticShipping: 'Domestic shipping', agencyFee: 'Purchasing service fee', internationalShipping: 'Estimated international shipping', shippingRange: 'Estimated international shipping range', shippingAdjustment: 'Any difference from the measured shipping cost is charged or refunded after warehouse arrival.', taxNotice: 'Import duties and local taxes are not included and are paid separately by the recipient.', paymentAmount: 'Total', actualCurrency: 'Actual payment currency', agreement: 'I have reviewed the order and payment details and agree to the purchase.', connecting: 'Opening checkout', pay: 'Pay', verification: 'Payment completion and amount are verified again by the server.', card: 'Credit or debit card', convenience: 'Japanese convenience store payment', virtualAccount: 'Overseas virtual account' },
};

function loadEximbaySdk(src: string, errorMessage: string) {
  if (window.EXIMBAY) return Promise.resolve();
  return new Promise<void>((resolve, reject) => {
    const existing = document.querySelector<HTMLScriptElement>(`script[src="${src}"]`);
    const script = existing || Object.assign(document.createElement('script'), { src, async: true });
    script.addEventListener('load', () => resolve(), { once: true });
    script.addEventListener('error', () => reject(new Error(errorMessage)), { once: true });
    if (!existing) document.head.appendChild(script);
  });
}

function selectedCartIds() {
  const raw = new URLSearchParams(window.location.search).get('items') || '';
  return [...new Set(raw.split(',').map(Number).filter((value) => Number.isInteger(value) && value > 0))];
}

function CheckoutPage() {
  const { country, locale } = useLocale();
  const text = checkoutCopy[locale];
  const { currency: displayCurrency, format: formatDisplayPrice } = useDisplayCurrency();
  const paymentCurrency = displayCurrency;
  const displayPrice = (value: number, currency: DisplayCurrency) => formatDisplayPrice(value, currency) ?? text.exchangeLoading;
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
      setError(locale === 'ko' && reason instanceof Error ? reason.message : text.addressLoadFailed);
      setLoading(false);
    });
  }, [cartItemIds, locale, text.addressLoadFailed]);

  useEffect(() => {
    if (addressId === null || !cartItemIds.length) return;
    setLoading(true);
    setError('');
    setOrder(null);
    preparePayment(cartItemIds, addressId, paymentCurrency, country).then((value) => {
      setOrder(value);
      setPaymentMethod((current) => value.paymentMethods.some((method) => method.code === current)
        ? current
        : value.paymentMethods[0]?.code || '');
    }).catch((reason: unknown) => {
      if (reason instanceof ShoppingAuthRequiredError) {
        window.location.replace(loginHref(window.location.pathname + window.location.search));
        return;
      }
      setError(locale === 'ko' && reason instanceof Error ? reason.message : text.orderFailed);
    }).finally(() => setLoading(false));
  }, [addressId, cartItemIds, country, locale, paymentCurrency, text.orderFailed]);

  const requestPayment = async () => {
    if (!order || !agreed || !paymentMethod || paying) return;
    if (!order.paymentEnabled) {
      setError(text.configRequired);
      return;
    }
    setPaying(true);
    setError('');
    try {
      const response = await startPayment(order.paymentId, paymentMethod);
      await loadEximbaySdk(response.sdkUrl, text.sdkFailed);
      if (!window.EXIMBAY) throw new Error(text.moduleFailed);
      window.EXIMBAY.request_pay(response.request);
    } catch (reason) {
      setError(locale === 'ko' && reason instanceof Error ? reason.message : text.paymentFailed);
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
      setError(locale === 'ko' && reason instanceof Error ? reason.message : text.testFailed);
      setPaying(false);
    }
  };

  return (
    <div className="app-shell shopping-page-shell">
      <SiteHeader />
      <main className="checkout-page header-inner">
        <nav className="information-breadcrumb" aria-label={text.location}><a href="/">{text.home}</a><ChevronRight size={13} /><a href="/cart">{text.cart}</a><ChevronRight size={13} /><span>{text.checkout}</span></nav>
        <header className="shopping-page-heading"><p>CHECKOUT</p><h1>{text.heading}</h1><span>{text.intro}</span></header>
        {error && <p className="shopping-page-error" role="alert">{error}<button type="button" onClick={() => setError('')}>{text.close}</button></p>}
        {loading ? <div className="information-loading" role="status">{text.preparing}</div> : !cartItemIds.length ? (
          <section className="shopping-empty"><PackageCheck size={34} /><h2>{text.noItems}</h2><p>{text.selectCart}</p><a href="/cart">{text.backCart}</a></section>
        ) : !addresses.length ? (
          <section className="shopping-empty"><MapPin size={34} /><h2>{text.noAddress}</h2><p>{text.addAddressFirst}</p><a href="/mypage/profile">{text.addAddress}</a></section>
        ) : order ? (
          <div className="checkout-layout">
            <div className="checkout-main">
              <section className="checkout-section">
                <div className="checkout-section-title"><MapPin size={19} /><h2>{text.address}</h2><a href="/mypage/profile">{text.manageAddress}</a></div>
                <div className="checkout-address-list">
                  {addresses.map((address) => <label className={addressId === address.id ? 'is-selected' : ''} key={address.id}><input type="radio" name="address" checked={addressId === address.id} onChange={() => setAddressId(address.id)} /><span><strong>{address.addressName}{address.defaultAddress && <b>{text.default}</b>}</strong><small>{address.receiverName} · {address.receiverPhone}</small><small>〒{address.zipCode} {address.province} {address.detailAddress}</small></span></label>)}
                </div>
              </section>

              <section className="checkout-section">
                <div className="checkout-section-title"><PackageCheck size={19} /><h2>{text.orderItems}</h2><span>{order.items.length} {text.count}</span></div>
                <div className="checkout-product-list">
                  {order.items.map((item) => <article key={item.cartItemId}><img src={item.imageUrl || '/assets/product-shoes.webp'} alt={item.productName} /><div><small>{item.brand || text.brandUnknown}</small><h3>{item.productName}</h3>{Object.keys(item.selectedOptions).length ? <p>{Object.entries(item.selectedOptions).map(([name, value]) => `${name}: ${value}`).join(' / ')}</p> : <p>{text.single}</p>}<span>{text.quantity} {item.quantity}{text.unit}</span></div><strong>{displayPrice(item.subtotal, order.currency)}</strong></article>)}
                </div>
              </section>

              <section className="checkout-section">
                <div className="checkout-section-title"><CreditCard size={19} /><h2>{text.paymentMethod}</h2></div>
                <div className="checkout-payment-methods" role="radiogroup" aria-label={text.paymentMethodSelect}>
                  {order.paymentMethods.map((method) => {
                    const MethodIcon = method.code === 'P000' ? CreditCard : method.code === 'P354' ? Smartphone : WalletCards;
                    return <label className={paymentMethod === method.code ? 'is-selected' : ''} key={method.code}>
                      <input type="radio" name="paymentMethod" value={method.code} checked={paymentMethod === method.code} onChange={() => setPaymentMethod(method.code)} />
                      <MethodIcon size={23} />
                      <span><strong>{method.code === 'P000' ? text.card : method.label}</strong><small>{locale === 'ko' ? method.description : text.methodDescription}</small></span>
                      <Check className="checkout-payment-check" size={17} />
                    </label>;
                  })}
                </div>
                {!order.paymentMethods.length && <p className="checkout-config-notice">{text.noMethods}</p>}
                <p className="checkout-provider-note">{text.provider}</p>
                {!order.paymentEnabled && <p className="checkout-config-notice">{text.providerConfig}</p>}
                {order.testSimulationEnabled && <div className="checkout-test-payment">
                  <strong>{text.devTest}</strong>
                  <span>{text.devTestHelp}</span>
                  <div><button type="button" disabled={paying} onClick={() => testPayment('success')}>{text.successTest}</button><button type="button" disabled={paying} onClick={() => testPayment('failure')}>{text.failureTest}</button></div>
                </div>}
              </section>
            </div>

            <aside className="checkout-summary">
              <h2>{text.finalAmount}</h2><dl>
                <div><dt>{text.productAmount}</dt><dd>{displayPrice(order.productAmount, order.currency)}</dd></div>
                <div><dt>{text.domesticShipping}</dt><dd>{displayPrice(order.domesticShippingFee, order.currency)}</dd></div>
                {order.agencyFee > 0 && <div><dt>{text.agencyFee}</dt><dd>{displayPrice(order.agencyFee, order.currency)}</dd></div>}
                <div><dt>{text.internationalShipping}</dt><dd>{displayPrice(order.estimatedShippingFee, order.currency)}</dd></div>
              </dl>
              <p className="checkout-config-notice">{text.shippingRange} {displayPrice(order.estimatedShippingMin, order.currency)}~{displayPrice(order.estimatedShippingMax, order.currency)} · {text.shippingAdjustment}</p>
              <p className="checkout-config-notice">{text.taxNotice}</p>
              <div className="checkout-total"><span>{text.paymentAmount}</span><strong>{displayPrice(order.totalAmount, order.currency)}</strong></div>
              {displayCurrency !== order.currency && <p className="checkout-config-notice">{text.actualCurrency}: {new Intl.NumberFormat(locale === 'ko' ? 'ko-KR' : locale === 'ja' ? 'ja-JP' : 'en', { style: 'currency', currency: order.currency, maximumFractionDigits: 0 }).format(order.totalAmount)}</p>}
              <label className="checkout-agreement"><input type="checkbox" checked={agreed} onChange={(event) => setAgreed(event.target.checked)} /><span>{text.agreement}</span></label>
              <button type="button" disabled={!agreed || !paymentMethod || paying} onClick={requestPayment}><Check size={18} />{paying ? text.connecting : `${displayPrice(order.totalAmount, order.currency)} ${text.pay}`}</button>
              <small><ShieldCheck size={15} />{text.verification}</small>
            </aside>
          </div>
        ) : null}
      </main>
      <SiteFooter />
    </div>
  );
}

export default CheckoutPage;
