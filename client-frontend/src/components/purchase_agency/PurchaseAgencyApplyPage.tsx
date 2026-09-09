import ClipboardList from 'lucide-react/dist/esm/icons/clipboard-list.js';
import ExternalLink from 'lucide-react/dist/esm/icons/external-link.js';
import SiteFooter from '../layout/SiteFooter';
import SiteHeader from '../layout/SiteHeader';
import { useState, type FormEvent } from 'react';
import { getLandedPriceEstimate, type LandedPriceEstimate } from '../../api/product';

function PurchaseAgencyApplyPage() {
  const sourceUrl = new URLSearchParams(window.location.search).get('url') || '';
  const [estimate, setEstimate] = useState<LandedPriceEstimate | null>(null);
  const [message, setMessage] = useState('');

  const calculateShipping = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    const weight = Number(data.get('weightGrams'));
    setMessage('');
    try {
      setEstimate(await getLandedPriceEstimate({
        productName: String(data.get('productName') || '상품명 미확인'),
        category: String(data.get('category') || '기타'),
        unitPrice: 0,
        currency: 'KRW',
        quantity: Number(data.get('quantity')) || 1,
        localDistributionFee: 0,
        productWeightGrams: weight > 0 ? weight : null,
      }));
    } catch (error) {
      setMessage(error instanceof Error ? error.message : '배송비를 계산하지 못했습니다.');
    }
  };

  return (
    <div className="app-shell">
      <SiteHeader />
      <main className="agency-apply-page">
        <div className="header-inner agency-apply-layout">
          <header>
            <ClipboardList size={30} aria-hidden="true" />
            <p>PURCHASE REQUEST</p>
            <h1>구매대행 신청</h1>
            <span>상품 정보를 자동으로 확인하지 못했습니다. 아래 내용을 작성해 주세요.</span>
          </header>

          <form className="agency-apply-form" onSubmit={calculateShipping}>
            <label className="agency-apply-wide">
              상품 URL
              <span className="agency-url-field">
                <input type="url" name="sourceUrl" defaultValue={sourceUrl} required />
                {sourceUrl && <a href={sourceUrl} target="_blank" rel="noreferrer" aria-label="원본 상품 페이지 열기"><ExternalLink size={18} /></a>}
              </span>
            </label>
            <label>상품명<input type="text" name="productName" placeholder="상품명을 입력해 주세요" /></label>
            <label>수량<input type="number" name="quantity" min="1" defaultValue="1" /></label>
            <label>상품 종류<select name="category" defaultValue=""><option value="" disabled>상품 종류를 선택해 주세요</option><option>패션의류</option><option>뷰티·미용</option><option>가전</option><option>생활잡화</option><option>스포츠·레저</option><option>컬렉터블·완구·취미</option><option>도서·음반·콘텐츠</option><option>출산·유아동</option><option>애견용품</option><option>자동차용품</option><option>기타</option></select></label>
            <label>상품 무게(g)<input type="number" name="weightGrams" min="1" max="30000" placeholder="모르면 비워두세요" /></label>
            <label className="agency-apply-wide">원하는 옵션<input type="text" name="option" placeholder="색상, 사이즈 등의 옵션을 입력해 주세요" /></label>
            <label className="agency-apply-wide">요청사항<textarea name="memo" rows={5} placeholder="구매 시 확인할 내용을 입력해 주세요" /></label>
            <label className="agency-file-field agency-apply-wide">참고 이미지<input type="file" accept="image/jpeg,image/png,image/webp" multiple /></label>
            {estimate && <div className="agency-apply-wide agency-shipping-result" role="status"><strong>예상 국제배송비 ¥{estimate.estimatedInternationalShippingFee.toLocaleString('ja-JP')}</strong><span>{estimate.shippingEstimationBasis}</span><small>적용 중량 {(estimate.estimatedWeightMaxGrams / 1000).toFixed(1)}kg (포장 {(estimate.packagingWeightGrams / 1000).toFixed(1)}kg 포함)</small></div>}
            {message && <p className="agency-apply-wide purchase-notice" role="alert">{message}</p>}
            <div className="agency-apply-actions agency-apply-wide">
              <a href="/">돌아가기</a>
              <button type="submit">배송비 계산</button>
            </div>
            <p className="agency-apply-wide shipping-note">상품 무게를 입력하지 않으면 상품 종류의 최대 중량과 최대 포장 중량으로 계산합니다. 실제 무게가 입력값보다 커 추가 배송비가 발생하면, 추가 결제가 확인될 때까지 발송되지 않습니다.</p>
          </form>
        </div>
      </main>
      <SiteFooter />
    </div>
  );
}

export default PurchaseAgencyApplyPage;
