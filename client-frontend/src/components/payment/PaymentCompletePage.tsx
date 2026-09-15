import CheckCircle2 from 'lucide-react/dist/esm/icons/check-circle-2.js';
import CircleX from 'lucide-react/dist/esm/icons/circle-x.js';
import Clock3 from 'lucide-react/dist/esm/icons/clock-3.js';
import { useLocale, type Locale } from '../../locale';
import SiteFooter from '../layout/SiteFooter';
import SiteHeader from '../layout/SiteHeader';

const resultCopy: Record<Locale, Record<string, string>> = {
  ko: { cancelled: '결제가 취소되었거나 승인되지 않았습니다.', complete: '결제가 완료되었습니다.', completeHelp: '주문 내역에서 처리 상태를 확인할 수 있습니다.', pending: '결제가 접수되었습니다.', pendingHelp: '입금 확인이 필요한 결제수단입니다. 결제가 확인되면 주문이 확정됩니다.', failed: '결제를 완료하지 못했습니다.', orderNumber: '주문번호', orders: '주문 내역 보기', home: '홈으로', cart: '장바구니로 돌아가기' },
  ja: { cancelled: '決済がキャンセルされたか、承認されませんでした。', complete: '決済が完了しました。', completeHelp: '注文履歴で処理状況を確認できます。', pending: '決済を受け付けました。', pendingHelp: '入金確認が必要な決済方法です。確認後に注文が確定します。', failed: '決済を完了できませんでした。', orderNumber: '注文番号', orders: '注文履歴を見る', home: 'ホームへ', cart: 'カートに戻る' },
  en: { cancelled: 'The payment was cancelled or not approved.', complete: 'Payment complete.', completeHelp: 'You can check its status in your order history.', pending: 'Payment received.', pendingHelp: 'This payment method requires confirmation. Your order will be confirmed once payment is verified.', failed: 'Payment could not be completed.', orderNumber: 'Order number', orders: 'View orders', home: 'Home', cart: 'Back to cart' },
};

function PaymentCompletePage() {
  const { locale } = useLocale();
  const text = resultCopy[locale];
  const params = new URLSearchParams(window.location.search);
  const paymentId = params.get('paymentId') || '';
  const result = params.get('status');
  const resultMessage = params.get('message');
  const message = resultMessage && (locale === 'ko' || !/[가-힣]/.test(resultMessage)) ? resultMessage : text.cancelled;
  const status = result === 'paid' ? 'success' : result === 'pending' ? 'pending' : 'error';

  return <div className="app-shell shopping-page-shell"><SiteHeader /><main className="payment-result-page header-inner">
    {status === 'success' ? <section><CheckCircle2 size={48} /><h1>{text.complete}</h1><p>{text.completeHelp}</p><small>{text.orderNumber} {paymentId}</small><div><a href="/mypage/orders">{text.orders}</a><a href="/">{text.home}</a></div></section> : status === 'pending' ? <section className="is-pending"><Clock3 size={48} /><h1>{text.pending}</h1><p>{text.pendingHelp}</p><small>{text.orderNumber} {paymentId}</small><div><a href="/mypage/orders">{text.orders}</a><a href="/">{text.home}</a></div></section> : <section className="is-error"><CircleX size={48} /><h1>{text.failed}</h1><p>{message}</p><div><a href="/cart">{text.cart}</a><a href="/">{text.home}</a></div></section>}
  </main><SiteFooter /></div>;
}

export default PaymentCompletePage;
