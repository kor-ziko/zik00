import { useEffect, useState, type FormEvent } from 'react';
import { getLandedPriceEstimate, getMemberGradeOptions, type LandedPriceEstimate, type MemberGradeOption } from '../../api/product';

const categories = ['패션의류', '뷰티·미용', '가전', '생활잡화', '스포츠·레저', '컬렉터블·완구·취미', '도서·음반·콘텐츠', '출산·유아동', '애견용품', '자동차용품', '기타'];
const yen = (value?: number | null) => value == null ? '-' : `¥${value.toLocaleString('ja-JP')}`;

function CostCalculatorPage() {
  const [estimate, setEstimate] = useState<LandedPriceEstimate | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [grades, setGrades] = useState<MemberGradeOption[]>([]);
  const [appliedGrade, setAppliedGrade] = useState<MemberGradeOption | null>(null);

  useEffect(() => {
    getMemberGradeOptions()
      .then((items) => setGrades(items.length ? items : [{ id: 0, name: '일반회원', discountRate: 0 }]))
      .catch(() => setGrades([{ id: 0, name: '일반회원', discountRate: 0 }]));
  }, []);

  const calculate = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    const category = String(data.get('category'));
    const weightKg = Number(data.get('weightKg'));
    const grade = grades.find((item) => item.id === Number(data.get('memberGradeId'))) ?? null;
    setLoading(true);
    setError('');
    try {
      setEstimate(await getLandedPriceEstimate({
        productName: `${category} 상품`,
        category,
        unitPrice: Number(data.get('unitPrice')),
        currency: String(data.get('currency')) as 'KRW' | 'JPY',
        quantity: Number(data.get('quantity')),
        localDistributionFee: Number(data.get('localDistributionFee')),
        productWeightGrams: weightKg > 0 ? Math.round(weightKg * 1000) : null,
      }));
      setAppliedGrade(grade);
    } catch (cause) {
      setEstimate(null);
      setAppliedGrade(null);
      setError(cause instanceof Error ? cause.message : '예상 비용을 계산하지 못했습니다.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="cost-popup">
      <h1>예상 비용 계산</h1>
      <form onSubmit={calculate}>
        <div className="cost-table">
          <div className="cost-row"><b>회원등급</b><label><span className="sr-only">회원등급</span><select name="memberGradeId" defaultValue="" required><option value="" disabled>회원등급을 선택해 주세요</option>{grades.map((grade) => <option key={grade.id} value={grade.id}>{grade.name}{grade.discountRate > 0 ? ` (할인 ${grade.discountRate}%)` : ''}</option>)}</select></label></div>
          <div className="cost-row"><b>품목</b><label><span className="sr-only">품목</span><select name="category" defaultValue="" required><option value="" disabled>품목을 선택해 주세요</option>{categories.map((category) => <option key={category}>{category}</option>)}</select></label></div>
          <div className="cost-row"><b>상품 및 총금액</b><label className="cost-inline"><span className="sr-only">통화</span><select name="currency" defaultValue="KRW"><option value="KRW">₩ KRW</option><option value="JPY">¥ JPY</option></select><span className="sr-only">상품 금액</span><input name="unitPrice" type="number" min="0" step="1" defaultValue="0" required /><small>상품 구입 비용</small></label></div>
          <div className="cost-row"><b>수량</b><label><span className="sr-only">수량</span><input name="quantity" type="number" min="1" max="10" defaultValue="1" required /></label></div>
          <div className="cost-row"><b>국내 배송비</b><label className="cost-inline"><span className="sr-only">국내 배송비</span><input name="localDistributionFee" type="number" min="0" step="1" defaultValue="0" required /><small>상품 통화 기준</small></label></div>
          <div className="cost-row"><b>무게(kg)</b><label className="cost-inline"><span className="sr-only">상품 무게</span><input name="weightKg" type="number" min="0.01" max="30" step="0.01" placeholder="모르면 비워두세요" /><small>미입력 시 품목 최대 중량 적용</small></label></div>
          <div className="cost-row"><b>적용 환율</b><p>{estimate ? `1 KRW = ${estimate.operatingExchangeRate} JPY` : '계산 시 당일 운영환율 적용'}</p></div>
          <div className="cost-row cost-detail-row"><b>상세 내역</b><dl>
            <div><dt>상품 구입비</dt><dd>{yen(estimate?.convertedProductPrice)}</dd></div>
            <div><dt>국내 배송비</dt><dd>{yen(estimate?.convertedLocalDistributionFee)}</dd></div>
            <div><dt>구매대행 수수료</dt><dd>{yen(estimate?.agencyFee)}</dd></div>
            <div><dt>회원등급 할인</dt><dd>{estimate && appliedGrade ? `- ${yen(Math.ceil(estimate.convertedProductPrice * appliedGrade.discountRate / 100))}` : '-'}</dd></div>
            <div><dt>예상 국제배송비</dt><dd>{yen(estimate?.estimatedInternationalShippingFee)}</dd></div>
            <div><dt>적용 무게</dt><dd>{estimate ? `${(estimate.estimatedWeightMaxGrams / 1000).toFixed(2)}kg` : '-'}</dd></div>
          </dl></div>
          <div className="cost-row cost-total-row"><b>예상 비용</b><dl>
            <div><dt>예상 구매비용</dt><dd>{yen(estimate ? estimate.convertedProductPrice + estimate.convertedLocalDistributionFee + estimate.agencyFee - Math.ceil(estimate.convertedProductPrice * (appliedGrade?.discountRate ?? 0) / 100) : null)}</dd></div>
            <div><dt>예상 배송비용</dt><dd>{yen(estimate?.estimatedInternationalShippingFee)}</dd></div>
            <div><dt>예상 총금액</dt><dd>{yen(estimate ? estimate.payableNow - Math.ceil(estimate.convertedProductPrice * (appliedGrade?.discountRate ?? 0) / 100) : null)}</dd></div>
          </dl></div>
        </div>
        <p className="cost-popup-notice">※ 일본 수입 관세와 소비세는 예상 총금액에 포함되지 않으며 수취인이 별도로 납부합니다.</p>
        {estimate && <p className="cost-popup-basis">{estimate.shippingEstimationBasis} · 국제배송비 범위 {yen(estimate.estimatedInternationalShippingMin)} ~ {yen(estimate.estimatedInternationalShippingMax)}</p>}
        {error && <p className="cost-popup-error" role="alert">{error}</p>}
        <div className="cost-popup-actions"><button type="submit" disabled={loading}>{loading ? '계산 중...' : '배송금액 계산'}</button><button type="button" onClick={() => window.close()}>닫기</button></div>
      </form>
    </main>
  );
}

export default CostCalculatorPage;
