import Check from 'lucide-react/dist/esm/icons/check.js';
import ChevronDown from 'lucide-react/dist/esm/icons/chevron-down.js';
import ChevronLeft from 'lucide-react/dist/esm/icons/chevron-left.js';
import ChevronRight from 'lucide-react/dist/esm/icons/chevron-right.js';
import ExternalLink from 'lucide-react/dist/esm/icons/external-link.js';
import Minus from 'lucide-react/dist/esm/icons/minus.js';
import Plus from 'lucide-react/dist/esm/icons/plus.js';
import RotateCcw from 'lucide-react/dist/esm/icons/rotate-ccw.js';
import ShoppingBag from 'lucide-react/dist/esm/icons/shopping-bag.js';
import Truck from 'lucide-react/dist/esm/icons/truck.js';
import { useEffect, useMemo, useRef, useState } from 'react';
import { getDeliveryEstimate, getLandedPriceEstimate, getProductDetail, type DeliveryEstimate, type LandedPriceEstimate } from '../../api/product';
import { addCartItem, ShoppingAuthRequiredError } from '../../api/shopping';
import { loginHref } from '../../auth/authNavigation';
import { products, type Product } from '../../data';
import { useDisplayCurrency } from '../../hooks/useDisplayCurrency';
import { useLocale, type Locale } from '../../locale';
import SiteFooter from '../layout/SiteFooter';
import SiteHeader from '../layout/SiteHeader';

type ProductDetailPageProps = {
  productId: string;
};

type DetailTab = 'details' | 'shipping';

type DetailCopy = {
  maker: string;
  subtitle: string;
  optionLabel: string;
  options: string[];
  model: string;
  origin: string;
  material: string;
};

const pageCopy: Record<Locale, Record<string, string>> = {
  ko: {
    loading: '상품 정보를 불러오는 중입니다.', notFound: '상품을 찾을 수 없습니다.', unavailable: '판매가 종료되었거나 주소가 변경된 상품입니다.', backHome: '홈으로 돌아가기', home: '홈', location: '현재 위치', exchangeLoading: '환율 계산 중', shipping: '배송', about: '약', expected: '예상', calculating: '계산 중', shippingGuide: '배송안내', shippingStages: '배송 진행 단계', sellerToKorea: '판매처 → 한국 물류센터', koreaToOverseas: '한국 물류센터 → 해외 물류센터', overseasToCustomer: '해외 물류센터 → 고객', deliveryBasis: '상품별 예상 배송 일정을 계산하고 있습니다.', selectOption: '을 선택해 주세요', soldOut: '품절', singleProduct: '단일 상품', noOption: '수집 데이터에 별도 옵션 정보가 없습니다.', quantity: '수량 선택', decrease: '수량 줄이기', increase: '수량 늘리기', unavailableVariant: '선택한 옵션 조합은 현재 품절이거나 판매되지 않습니다.', selectAll: '모든 상품 옵션을 선택해 주세요.', unavailableSelection: '선택한 옵션 조합은 현재 구매할 수 없습니다.', cartAdded: '장바구니에 상품을 담았습니다.', cartFailed: '장바구니에 담지 못했습니다.', koreanPrice: '한국 상품 가격', convertedPrice: '환율 환산 상품가', domesticShipping: '국내 배송비', agencyFee: '구매대행 수수료', internationalShipping: '예상 국제배송비', applied: '결제 반영', sourceEstimated: '국내 배송비: 원본 페이지에서 확인하지 못해 기본 예상값 적용', sourceFound: '국내 배송비: 원본 상품 페이지 정보 반영', dueNow: '지금 결제 예정', shippingCostGuide: '배송비 안내', estimate: '예상액', totalEstimate: '배송비 포함 총 예상 비용', maxWeight: '최대치 적용 중량', actualWeight: '상품+포장 적용 중량', item: '상품', categoryMax: '품목 최대치', packaging: '포장', adding: '담는 중', cart: '장바구니', processing: '처리 중', buyNow: '바로 구매', detailMenu: '상품 상세 메뉴', detailInfo: '상품 상세 정보', details: '상품상세', shippingReturns: '배송·교환·반품 안내', productInfo: '상품정보', checkBefore: '구매 전 상품 정보를 확인해 주세요.', model: '상품명 / 모델명', brand: '브랜드', origin: '제조국', material: '소재 / 주요 성분', warranty: '품질보증기준', warrantyValue: '관련 법 및 소비자분쟁해결 기준에 따름', seller: '판매자', sourcePage: '판매처 원본 페이지 보기', shippingPolicy: '결제 완료 후 1–2영업일 내 출고되며, 해외 현지까지 평균 5–8일이 소요됩니다. 통관 및 현지 사정에 따라 지연될 수 있습니다.', returnGuide: '교환·반품 안내', returnPolicy: '상품 수령 후 7일 이내 신청할 수 있습니다. 단순 변심은 왕복 배송비가 발생하며, 사용 또는 훼손된 상품은 반품이 제한됩니다.', gallery: '상품 이미지', gallerySelect: '상품 이미지 선택', previousImage: '이전 상품 이미지', nextImage: '다음 상품 이미지', detailImage: '상세 이미지', image: '이미지', imageView: '번 상품 이미지 보기', days: '일', brandUnknown: '브랜드 정보 없음', option: '상품 옵션', unknown: '수집 데이터에 정보 없음', estimatedBasis: '상품 종류, 수량 및 예상 포장 중량 기준입니다.', shippingNotice: '예상 국제배송비는 최초 결제에 포함되며, 입고 후 실측 차액을 추가 청구하거나 환불합니다.', taxNotice: '수입 관세와 현지 세금은 결제 금액에 포함되지 않으며 수취인이 별도로 납부합니다.',
  },
  ja: {
    loading: '商品情報を読み込んでいます。', notFound: '商品が見つかりません。', unavailable: '販売終了、またはURLが変更された商品です。', backHome: 'ホームに戻る', home: 'ホーム', location: '現在地', exchangeLoading: '為替換算中', shipping: '配送', about: '約', expected: '予定', calculating: '計算中', shippingGuide: '配送案内', shippingStages: '配送状況', sellerToKorea: '販売元 → 韓国物流センター', koreaToOverseas: '韓国物流センター → 海外物流センター', overseasToCustomer: '海外物流センター → お客様', deliveryBasis: '商品別の配送予定を計算しています。', selectOption: 'を選択してください', soldOut: '売り切れ', singleProduct: '単一商品', noOption: '取得データに別途オプション情報はありません。', quantity: '数量選択', decrease: '数量を減らす', increase: '数量を増やす', unavailableVariant: '選択した組み合わせは売り切れ、または販売されていません。', selectAll: 'すべての商品オプションを選択してください。', unavailableSelection: '選択した組み合わせは現在購入できません。', cartAdded: 'カートに追加しました。', cartFailed: 'カートに追加できませんでした。', koreanPrice: '韓国商品価格', convertedPrice: '為替換算商品価格', domesticShipping: '韓国内送料', agencyFee: '購入代行手数料', internationalShipping: '予想国際送料', applied: '決済に反映', sourceEstimated: '韓国内送料：元の商品ページで確認できないため基本予想額を適用', sourceFound: '韓国内送料：元の商品ページの情報を反映', dueNow: '今回のお支払い予定', shippingCostGuide: '送料案内', estimate: '予想額', totalEstimate: '送料込み予想総額', maxWeight: '最大値適用重量', actualWeight: '商品＋梱包適用重量', item: '商品', categoryMax: 'カテゴリー最大値', packaging: '梱包', adding: '追加中', cart: 'カート', processing: '処理中', buyNow: '今すぐ購入', detailMenu: '商品詳細メニュー', detailInfo: '商品詳細情報', details: '商品詳細', shippingReturns: '配送・交換・返品案内', productInfo: '商品情報', checkBefore: '購入前に商品情報をご確認ください。', model: '商品名 / 型番', brand: 'ブランド', origin: '製造国', material: '素材 / 主成分', warranty: '品質保証基準', warrantyValue: '関連法令および消費者紛争解決基準に準拠', seller: '販売者', sourcePage: '販売元の商品ページを見る', shippingPolicy: '決済完了後1～2営業日以内に発送し、海外現地まで平均5～8日かかります。通関や現地事情により遅れる場合があります。', returnGuide: '交換・返品案内', returnPolicy: '商品受取後7日以内に申請できます。お客様都合の場合は往復送料が発生し、使用・破損した商品は返品できません。', gallery: '商品画像', gallerySelect: '商品画像選択', previousImage: '前の商品画像', nextImage: '次の商品画像', detailImage: '詳細画像', image: '画像', imageView: '番の商品画像を見る', days: '日', brandUnknown: 'ブランド情報なし', option: '商品オプション', unknown: '取得データに情報なし', estimatedBasis: '商品カテゴリー、数量、予想梱包重量を基準に算出しています。', shippingNotice: '予想国際送料は初回決済に含まれ、入庫後の実測差額を追加請求または返金します。', taxNotice: '輸入関税と現地税は決済金額に含まれず、受取人が別途支払います。',
  },
  en: {
    loading: 'Loading product information.', notFound: 'Product not found.', unavailable: 'This product is no longer available or its address has changed.', backHome: 'Back to home', home: 'Home', location: 'Current location', exchangeLoading: 'Converting currency', shipping: 'Delivery', about: 'About', expected: 'estimated', calculating: 'Calculating', shippingGuide: 'Delivery estimate', shippingStages: 'Delivery stages', sellerToKorea: 'Seller → Korea logistics center', koreaToOverseas: 'Korea logistics center → Overseas logistics center', overseasToCustomer: 'Overseas logistics center → Customer', deliveryBasis: 'Calculating the estimated delivery schedule for this product.', selectOption: ' — select an option', soldOut: 'Sold out', singleProduct: 'Single item', noOption: 'No separate option information was found.', quantity: 'Select quantity', decrease: 'Decrease quantity', increase: 'Increase quantity', unavailableVariant: 'The selected option combination is sold out or unavailable.', selectAll: 'Select all product options.', unavailableSelection: 'The selected option combination is unavailable.', cartAdded: 'Added to cart.', cartFailed: 'Could not add the item to your cart.', koreanPrice: 'Korean product price', convertedPrice: 'Converted product price', domesticShipping: 'Domestic shipping', agencyFee: 'Purchasing service fee', internationalShipping: 'Estimated international shipping', applied: 'included in payment', sourceEstimated: 'Domestic shipping: default estimate used because the source page did not provide it', sourceFound: 'Domestic shipping: taken from the source product page', dueNow: 'Due now', shippingCostGuide: 'Shipping estimate', estimate: 'Estimate', totalEstimate: 'Estimated total including shipping', maxWeight: 'Maximum estimated weight', actualWeight: 'Item + packaging weight', item: 'Item', categoryMax: 'category maximum', packaging: 'packaging', adding: 'Adding', cart: 'Cart', processing: 'Processing', buyNow: 'Buy now', detailMenu: 'Product detail menu', detailInfo: 'Product details', details: 'Product details', shippingReturns: 'Shipping, exchanges and returns', productInfo: 'Product information', checkBefore: 'Review the product information before purchasing.', model: 'Product / model', brand: 'Brand', origin: 'Country of manufacture', material: 'Material / ingredients', warranty: 'Warranty standard', warrantyValue: 'Subject to applicable law and consumer dispute standards', seller: 'Seller', sourcePage: 'View original product page', shippingPolicy: 'Items ship within 1–2 business days after payment and usually take 5–8 days to arrive overseas. Customs and local conditions may cause delays.', returnGuide: 'Exchanges and returns', returnPolicy: 'Requests may be made within 7 days of delivery. Change-of-mind returns incur round-trip shipping, and used or damaged items cannot be returned.', gallery: 'Product images', gallerySelect: 'Select product image', previousImage: 'Previous product image', nextImage: 'Next product image', detailImage: 'detail image', image: 'image', imageView: ' product image', days: 'days', brandUnknown: 'Brand unavailable', option: 'Product option', unknown: 'No information found', estimatedBasis: 'Estimated from the item category, quantity, and packed weight.', shippingNotice: 'Estimated international shipping is included in the initial payment. Any measured difference is charged or refunded after warehouse arrival.', taxNotice: 'Import duties and local taxes are not included and are paid separately by the recipient.',
  },
};

const detailCopy: Record<string, DetailCopy> = {
  'KREAM-489756': {
    maker: 'Polo Ralph Lauren',
    subtitle: '폴로 랄프 로렌 우먼 케이블 니트 코튼 쇼트 슬리브 스웨터 옐로우 - 25FW(KW5CTSSRLE2YL), 정품 검수 완료, 실시간 시세 확인',
    optionLabel: '상품 옵션',
    options: [],
    model: 'KW5CTSSRLE2YL',
    origin: '수집 데이터에 정보 없음',
    material: '코튼 니트 (상품명 기준)',
  },
  2: {
    maker: 'LUMENA',
    subtitle: '책상 위 어디서나 시원한 저소음 데스크 팬',
    optionLabel: '색상',
    options: ['클라우드 화이트', '딥 네이비'],
    model: 'FAN MINI 2',
    origin: '대한민국 디자인 / 중국 제조',
    material: 'ABS, 알루미늄',
  },
  3: {
    maker: 'LOCK&LOCK',
    subtitle: '하루 종일 차갑게 유지하는 대용량 텀블러',
    optionLabel: '색상',
    options: ['오프화이트', '세이지 그린'],
    model: '메트로 킹 텀블러 900ml',
    origin: '대한민국 디자인 / 중국 제조',
    material: '스테인리스 스틸, 폴리프로필렌',
  },
  4: {
    maker: 'MARDI MERCREDI',
    subtitle: '가볍고 통기성이 좋은 여름 데일리 캡',
    optionLabel: '색상',
    options: ['라이트 데님', '워시드 블랙'],
    model: 'SUMMER MESH CAP',
    origin: '대한민국',
    material: '면 100%',
  },
  5: {
    maker: 'SAPPUN',
    subtitle: '가볍게 높이를 더하는 편안한 스트랩 샌들',
    optionLabel: '사이즈',
    options: ['230', '235', '240', '245'],
    model: 'PLATFORM STRAP SANDAL',
    origin: '대한민국',
    material: '합성피혁, 합성고무',
  },
};

function formatSourcePrice(price: number, currency: 'KRW' | 'JPY') {
  return `${currency === 'KRW' ? '₩' : '¥'}${price.toLocaleString()}`;
}

function displayProductInfo(value?: string) {
  const normalized = value?.trim();
  return !normalized || normalized === '수집 데이터에 정보 없음' ? '-' : normalized;
}

function ProductGallery({ product, text }: { product: Product; text: Record<string, string> }) {
  const [selected, setSelected] = useState(0);
  const galleryImages = product.images?.length ? product.images : [product.image];

  return (
    <section className="detail-gallery" aria-label={text.gallery}>
      <div className="detail-thumbnails" role="tablist" aria-label={text.gallerySelect}>
        {galleryImages.map((image, index) => (
          <button
            key={image}
            type="button"
            className={selected === index ? 'active' : ''}
            onClick={() => setSelected(index)}
            aria-label={`${index + 1}${text.imageView}`}
            aria-selected={selected === index}
            role="tab"
          >
            <img src={image} alt="" />
          </button>
        ))}
      </div>
      <div className="detail-main-image">
        <img src={galleryImages[selected]} alt={`${product.name} ${text.image} ${selected + 1}`} />
        {galleryImages.length > 1 && (
          <>
            <button
              className="gallery-arrow gallery-arrow-prev"
              type="button"
              onClick={() => setSelected((index) => Math.max(0, index - 1))}
              disabled={selected === 0}
              aria-label={text.previousImage}
            >
              <ChevronLeft size={28} />
            </button>
            <button
              className="gallery-arrow gallery-arrow-next"
              type="button"
              onClick={() => setSelected((index) => Math.min(galleryImages.length - 1, index + 1))}
              disabled={selected === galleryImages.length - 1}
              aria-label={text.nextImage}
            >
              <ChevronRight size={28} />
            </button>
          </>
        )}
        <span aria-live="polite">{selected + 1} / {galleryImages.length}</span>
      </div>
    </section>
  );
}

function ProductDetailPage({ productId }: ProductDetailPageProps) {
  const { locale } = useLocale();
  const text = pageCopy[locale];
  const { currency: displayCurrency, convert: convertDisplayPrice, format: formatDisplayPrice } = useDisplayCurrency();
  const displayPrice = (value: number, currency: 'KRW' | 'JPY') => formatDisplayPrice(value, currency) ?? text.exchangeLoading;
  const localProduct = products.find((item) => (item.slug ?? String(item.id)) === productId || String(item.id) === productId);
  const [remoteProduct, setRemoteProduct] = useState<Product | null>(null);
  const [loading, setLoading] = useState(!localProduct);
  const [loadFailed, setLoadFailed] = useState(false);
  const [quantity, setQuantity] = useState(1);
  const [selectedOptions, setSelectedOptions] = useState<Record<string, string>>({});
  const [addingCart, setAddingCart] = useState(false);
  const [notice, setNotice] = useState('');
  const [activeTab, setActiveTab] = useState<DetailTab>('details');
  const [priceEstimate, setPriceEstimate] = useState<LandedPriceEstimate | null>(null);
  const [deliveryEstimate, setDeliveryEstimate] = useState<DeliveryEstimate | null>(null);
  const priceRefreshAttempts = useRef(0);

  const product = localProduct ?? remoteProduct;
  const detail = product
    ? detailCopy[String(product.id)] ?? {
      maker: product.brand || text.brandUnknown,
      subtitle: product.description || product.name,
      optionLabel: text.option,
      options: [],
      model: String(product.id),
      origin: text.unknown,
      material: text.unknown,
    }
    : undefined;
  const productOptions = product?.options?.length
    ? product.options
    : detail?.options.length
      ? [{ optionType: detail.optionLabel, values: detail.options }]
      : [];
  const allOptionsSelected = productOptions.every((option) => Boolean(selectedOptions[option.optionType]));
  const selectedVariant = useMemo(() => {
    if (!product?.variants?.length || !allOptionsSelected) return undefined;

    return product.variants.find((variant) => (
      Object.entries(selectedOptions).every(
        ([optionType, value]) => variant.attributes[optionType] === value,
      )
    ));
  }, [allOptionsSelected, product?.variants, selectedOptions]);
  const hasVariantCatalog = Boolean(product?.variants?.some((variant) => (
    productOptions.every((option) => Object.hasOwn(variant.attributes, option.optionType))
  )));
  const variantUnavailable = hasVariantCatalog
    && allOptionsSelected
    && (!selectedVariant || !selectedVariant.available);
  const effectivePrice = selectedVariant?.price ?? product?.price ?? 0;

  useEffect(() => {
    if (localProduct) {
      setLoading(false);
      return undefined;
    }

    const controller = new AbortController();
    setLoading(true);
    setLoadFailed(false);
    setRemoteProduct(null);
    getProductDetail(productId, controller.signal)
      .then((value) => {
        setRemoteProduct(value);
        setLoadFailed(value === null);
      })
      .catch((reason: unknown) => {
        if (reason instanceof DOMException && reason.name === 'AbortError') return;
        setLoadFailed(true);
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });

    return () => controller.abort();
  }, [localProduct, productId]);

  useEffect(() => {
    setSelectedOptions({});
    priceRefreshAttempts.current = 0;
  }, [productId]);

  useEffect(() => {
    if (localProduct || !remoteProduct || remoteProduct.price > 0 || priceRefreshAttempts.current >= 3) {
      return undefined;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      priceRefreshAttempts.current += 1;
      getProductDetail(productId, controller.signal)
        .then((value) => {
          if (value) setRemoteProduct(value);
        })
        .catch((reason: unknown) => {
          if (!(reason instanceof DOMException && reason.name === 'AbortError')) {
            // The existing cached product remains visible while the background refresh continues.
          }
        });
    }, 3_000);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [localProduct, productId, remoteProduct]);

  const discount = useMemo(() => {
    if (!product?.originalPrice || effectivePrice >= product.originalPrice) return 0;
    return Math.round((1 - effectivePrice / product.originalPrice) * 100);
  }, [effectivePrice, product?.originalPrice]);
  const productUnitPrice = effectivePrice;
  const localDistributionFeeUnit = product?.domesticShippingFee ?? 3_000;
  const productSubtotal = productUnitPrice * quantity;
  const localDistributionFee = localDistributionFeeUnit;

  useEffect(() => {
    if (!product) return undefined;
    const controller = new AbortController();
    getLandedPriceEstimate({
      productName: product.name,
      category: product.category,
      unitPrice: effectivePrice,
      currency: product.currency ?? 'KRW',
      quantity,
      localDistributionFee,
      productWeightGrams: product.weightGrams,
    }, controller.signal).then(setPriceEstimate).catch((reason: unknown) => {
      if (!(reason instanceof DOMException && reason.name === 'AbortError')) setPriceEstimate(null);
    });
    return () => controller.abort();
  }, [effectivePrice, localDistributionFee, product, quantity]);

  useEffect(() => {
    if (!product) return undefined;
    const controller = new AbortController();
    setDeliveryEstimate(null);
    getDeliveryEstimate({
      productName: product.name,
      category: product.category,
      sourceUrl: product.sourceUrl,
    }, controller.signal).then(setDeliveryEstimate).catch((reason: unknown) => {
      if (!(reason instanceof DOMException && reason.name === 'AbortError')) setDeliveryEstimate(null);
    });
    return () => controller.abort();
  }, [product]);

  const displayedProductSubtotal = productSubtotal;
  const displayedUnitPrice = Math.ceil(displayedProductSubtotal / quantity);
  const sourceCurrency: 'KRW' | 'JPY' = product?.currency ?? 'KRW';
  const displayedCurrency: 'KRW' | 'JPY' = sourceCurrency;
  const displayedOriginalPrice = product?.originalPrice
    ? product.originalPrice
    : null;
  const convertedAmount = (value: number, currency: 'KRW' | 'JPY') => {
    const converted = convertDisplayPrice(value, currency);
    return converted === null ? null : Math.ceil(converted);
  };
  const estimateTotal = (shipping: number) => {
    if (!priceEstimate) return convertedAmount(productSubtotal, sourceCurrency);
    const amounts = [
      convertedAmount(productSubtotal, sourceCurrency),
      convertedAmount(localDistributionFee, sourceCurrency),
      convertedAmount(priceEstimate.agencyFee, 'JPY'),
      convertedAmount(shipping, 'JPY'),
    ];
    return amounts.some((value) => value === null)
      ? null
      : amounts.reduce<number>((sum, value) => sum + (value ?? 0), 0);
  };
  const displayedPayable = estimateTotal(priceEstimate?.estimatedInternationalShippingFee ?? 0);
  const displayedEstimateMin = priceEstimate ? estimateTotal(priceEstimate.estimatedInternationalShippingMin) : null;
  const displayedEstimateMax = priceEstimate ? estimateTotal(priceEstimate.estimatedInternationalShippingMax) : null;

  if (loading) {
    return (
      <div className="app-shell">
        <SiteHeader />
        <main className="auth-loading" role="status" aria-live="polite">{text.loading}</main>
        <SiteFooter />
      </div>
    );
  }

  if (!product || !detail || loadFailed) {
    return (
      <div className="app-shell">
        <SiteHeader />
        <main className="detail-not-found">
          <span>404</span>
          <h1>{text.notFound}</h1>
          <p>{text.unavailable}</p>
          <a href="/">{text.backHome}</a>
        </main>
        <SiteFooter />
      </div>
    );
  }

  const productSnapshot = {
    productId: String(product.id),
    productName: product.name,
    brand: product.brand || detail.maker,
    imageUrl: product.image,
    price: effectivePrice,
    currency: product.currency ?? 'KRW' as const,
    sourceUrl: product.sourceUrl,
  };

  const requireLogin = () => window.location.replace(loginHref(window.location.pathname));

  const handlePurchaseAction = async (kind: 'cart' | 'buy') => {
    if (!allOptionsSelected) {
      setNotice(text.selectAll);
      return;
    }
    if (variantUnavailable) {
      setNotice(text.unavailableSelection);
      return;
    }
    setAddingCart(true);
    try {
      const cartItem = await addCartItem({ ...productSnapshot, selectedOptions, quantity });
      if (kind === 'buy') {
        window.location.assign(`/checkout?items=${cartItem.id}`);
        return;
      }
      setNotice(text.cartAdded);
    } catch (reason) {
      if (reason instanceof ShoppingAuthRequiredError) requireLogin();
      else setNotice(locale === 'ko' && reason instanceof Error ? reason.message : text.cartFailed);
    } finally {
      setAddingCart(false);
    }
  };

  return (
    <div className="app-shell">
      <SiteHeader />
      <main className="product-detail-main">
        <nav className="detail-breadcrumb header-inner" aria-label={text.location}>
          <a href="/">{text.home}</a><ChevronRight size={13} />
          <a href="/">{product.category.split(' > ')[0]}</a><ChevronRight size={13} />
          <span>{product.category.split(' > ').at(-1)}</span>
        </nav>

        <div className="product-overview header-inner">
          <ProductGallery product={product} text={text} />

          <section className="purchase-panel" aria-labelledby="product-title">
            <div className="product-heading-row">
              <div>
                <a
                  className="product-maker"
                  href={product.sourceUrl}
                  target="_blank"
                  rel="noreferrer"
                >
                  {detail.maker}<ChevronRight size={14} />
                </a>
                <h1 id="product-title">{product.name}</h1>
                <p>{detail.subtitle}</p>
              </div>
            </div>

            <div className="detail-price">
              {displayedOriginalPrice !== null && <p><del>{displayPrice(displayedOriginalPrice, sourceCurrency)}</del></p>}
              <div>
                {discount > 0 && <strong>{discount}%</strong>}
                <b>{displayPrice(displayedUnitPrice, displayedCurrency)}</b>
                {sourceCurrency === 'KRW' && displayCurrency !== 'KRW' && <small className="detail-source-price">({formatSourcePrice(effectivePrice, 'KRW')})</small>}
              </div>
            </div>

            <div className="purchase-shipping">
              <div className="shipping-estimate">
                <span className="shipping-title"><Truck size={21} /><strong>{text.shipping}</strong></span>
                <span className="shipping-range"><small>{text.about}</small><b>{deliveryEstimate ? `${deliveryEstimate.minimumDays}~${deliveryEstimate.maximumDays} ${text.days}` : text.calculating}</b><small>{text.expected}</small></span>
              </div>
              <div className="shipping-breakdown">
                <strong>{text.shippingGuide}</strong>
                <ol className="shipping-flow" aria-label={text.shippingStages}>
                  {(deliveryEstimate?.stages ?? [
                    { code: 'SELLER_TO_KOREA', label: '판매처 → 한국 물류센터', minimumDays: 2, maximumDays: 4 },
                    { code: 'KOREA_TO_JAPAN', label: '한국 물류센터 → 일본 물류센터', minimumDays: 3, maximumDays: 6 },
                    { code: 'JAPAN_TO_CUSTOMER', label: '일본 물류센터 → 고객', minimumDays: 1, maximumDays: 3 },
                  ]).map((stage) => (
                    <li key={stage.code}><i aria-hidden="true" /><span>{({ SELLER_TO_KOREA: text.sellerToKorea, KOREA_TO_JAPAN: text.koreaToOverseas, JAPAN_TO_CUSTOMER: text.overseasToCustomer } as Record<string, string>)[stage.code] ?? stage.label}</span><b>{stage.minimumDays}~{stage.maximumDays} {text.days}</b></li>
                  ))}
                </ol>
                <small className="shipping-basis">{locale === 'ko' ? deliveryEstimate?.basis ?? text.deliveryBasis : text.deliveryBasis}</small>
              </div>
            </div>

            {productOptions.length > 0 ? (
              productOptions.map((option) => (
                <label className="option-field" key={option.optionType}>
                  <span>{option.optionType} <b>*</b></span>
                  <div>
                    <select
                      value={selectedOptions[option.optionType] ?? ''}
                      onChange={(event) => {
                        setSelectedOptions((current) => ({ ...current, [option.optionType]: event.target.value }));
                        setNotice('');
                      }}
                    >
                      <option value="">{option.optionType}{text.selectOption}</option>
                      {option.values.map((value) => {
                        const candidate = { ...selectedOptions, [option.optionType]: value };
                        const unavailable = hasVariantCatalog && !product?.variants?.some((variant) => (
                          variant.available
                          && Object.entries(candidate).every(
                            ([optionType, selectedValue]) => !selectedValue || variant.attributes[optionType] === selectedValue,
                          )
                        ));
                        return <option key={value} value={value} disabled={unavailable}>{value}{unavailable ? ` (${text.soldOut})` : ''}</option>;
                      })}
                    </select>
                    <ChevronDown size={17} />
                  </div>
                </label>
              ))
            ) : (
              <div className="single-product-option"><Check size={16} /><span><strong>{text.singleProduct}</strong><small>{text.noOption}</small></span></div>
            )}

            {(allOptionsSelected || productOptions.length === 0) && (
              <div className="selected-product">
                <span className="selected-product-copy">
                  <span className="selected-name-tooltip">
                    <strong tabIndex={0} aria-describedby="selected-product-full-name">{product.name}</strong>
                    <span id="selected-product-full-name" className="selected-name-popover" role="tooltip">
                      {product.name}
                    </span>
                  </span>
                  <small>{productOptions.length > 0 ? Object.values(selectedOptions).join(' / ') : text.singleProduct}</small>
                </span>
                <div className="quantity-control" aria-label={text.quantity}>
                  <button type="button" onClick={() => setQuantity((value) => Math.max(1, value - 1))} aria-label={text.decrease}><Minus size={14} /></button>
                  <span>{quantity}</span>
                  <button type="button" onClick={() => setQuantity((value) => Math.min(10, value + 1))} aria-label={text.increase}><Plus size={14} /></button>
                </div>
                <b>{displayPrice(displayedProductSubtotal, displayedCurrency)}</b>
              </div>
            )}

            {variantUnavailable && (
              <p className="purchase-notice" role="alert">{text.unavailableVariant}</p>
            )}

            <div className="purchase-total">
              <dl className="purchase-price-breakdown">
                <div>
                  <dt>{text.koreanPrice}</dt>
                  <dd>{formatSourcePrice(productSubtotal, sourceCurrency)}</dd>
                </div>
                {priceEstimate && sourceCurrency !== displayCurrency && <div>
                  <dt><i aria-hidden="true">↳</i> {text.convertedPrice}</dt>
                  <dd>{displayPrice(productSubtotal, sourceCurrency)}</dd>
                </div>}
                <div>
                  <dt><i aria-hidden="true">+</i> {text.domesticShipping}</dt>
                  <dd>{displayPrice(localDistributionFee, sourceCurrency)}</dd>
                </div>
                {priceEstimate && <div>
                  <dt><i aria-hidden="true">+</i> {text.agencyFee}</dt>
                  <dd>{displayPrice(priceEstimate.agencyFee, 'JPY')}</dd>
                </div>}
                <div>
                  <dt><i aria-hidden="true">+</i> {text.internationalShipping}</dt>
                  <dd className="is-unconfirmed">{priceEstimate
                    ? `${displayPrice(priceEstimate.estimatedInternationalShippingFee, 'JPY')} ${text.applied} (${displayPrice(priceEstimate.estimatedInternationalShippingMin, 'JPY')}~${displayPrice(priceEstimate.estimatedInternationalShippingMax, 'JPY')})`
                    : text.calculating}</dd>
                </div>
              </dl>
              <small className="price-source-note">{product.domesticShippingFeeEstimated || product.domesticShippingFee === undefined ? text.sourceEstimated : text.sourceFound}</small>
              <div className="purchase-total-heading">
                <span>{text.dueNow}</span>
                <strong>{displayedPayable === null ? text.exchangeLoading : formatDisplayPrice(displayedPayable, displayCurrency)}</strong>
              </div>
              {priceEstimate && <div className="customs-estimate">
                <div className="customs-estimate-heading"><strong>{text.shippingCostGuide}</strong><span>{text.estimate}</span></div>
                {displayedEstimateMin !== null && displayedEstimateMax !== null && <p><span>{text.totalEstimate}</span><strong>{formatDisplayPrice(displayedEstimateMin, displayCurrency)} ~ {formatDisplayPrice(displayedEstimateMax, displayCurrency)}</strong></p>}
                <small>{priceEstimate.weightEstimated ? text.maxWeight : text.actualWeight} {(priceEstimate.estimatedWeightMaxGrams / 1000).toFixed(1)}kg · {text.item} {priceEstimate.productWeightGrams ? `${(priceEstimate.productWeightGrams / 1000).toFixed(2)}kg` : text.categoryMax} + {text.packaging} {(priceEstimate.packagingWeightGrams / 1000).toFixed(1)}kg</small>
                <small>{locale === 'ko' ? priceEstimate.shippingEstimationBasis : text.estimatedBasis}</small>
                {(locale === 'ko' ? priceEstimate.notices : [text.shippingNotice, text.taxNotice]).map((item) => <small key={item}>{item}</small>)}
              </div>}
            </div>
            {notice && <p className="purchase-notice" role="status">{notice}</p>}
            <div className="purchase-actions">
              <button type="button" disabled={variantUnavailable || addingCart} onClick={() => handlePurchaseAction('cart')}><ShoppingBag size={20} />{addingCart ? text.adding : text.cart}</button>
              <button type="button" disabled={variantUnavailable || addingCart} onClick={() => handlePurchaseAction('buy')}>{addingCart ? text.processing : text.buyNow}</button>
            </div>
          </section>
        </div>

        <nav className="detail-tabs" aria-label={text.detailMenu}>
          <div className="header-inner" role="tablist" aria-label={text.detailInfo}>
            <button
              id="detail-tab-details"
              type="button"
              role="tab"
              aria-selected={activeTab === 'details'}
              aria-controls="detail-tab-panel"
              className={activeTab === 'details' ? 'active' : ''}
              onClick={() => setActiveTab('details')}
            >
              {text.details}
            </button>
            <button
              id="detail-tab-shipping"
              type="button"
              role="tab"
              aria-selected={activeTab === 'shipping'}
              aria-controls="detail-tab-panel"
              className={activeTab === 'shipping' ? 'active' : ''}
              onClick={() => setActiveTab('shipping')}
            >
              {text.shippingReturns}
            </button>
          </div>
        </nav>

        <div
          id="detail-tab-panel"
          key={activeTab}
          className="detail-body header-inner"
          role="tabpanel"
          aria-labelledby={`detail-tab-${activeTab}`}
          tabIndex={0}
        >
          {activeTab === 'details' && (
            <>
              <section className="detail-section product-story">
                <h2>{product.name}</h2>
                <p>{product.description || detail.subtitle}</p>
                <div className="story-image"><img src={product.images?.[1] || product.image} alt={`${product.name} ${text.detailImage}`} /></div>
              </section>
              <section className="detail-section info-section">
                <div className="detail-section-heading"><h2>{text.productInfo}</h2><p>{text.checkBefore}</p></div>
                <dl className="product-spec-table">
                  <div><dt>{text.model}</dt><dd>{displayProductInfo(detail.model)}</dd><dt>{text.brand}</dt><dd>{displayProductInfo(detail.maker)}</dd></div>
                  <div><dt>{text.origin}</dt><dd>{displayProductInfo(detail.origin)}</dd><dt>{text.material}</dt><dd>{displayProductInfo(detail.material)}</dd></div>
                  <div><dt>{text.warranty}</dt><dd>{text.warrantyValue}</dd><dt>{text.seller}</dt><dd>ZIK:00</dd></div>
                </dl>
                {product.sourceUrl && (
                  <a
                    className="source-page-link"
                    href={product.sourceUrl}
                    target="_blank"
                    rel="noreferrer"
                  >
                    {text.sourcePage} <ExternalLink size={17} />
                  </a>
                )}
              </section>
            </>
          )}

          {activeTab === 'shipping' && (
            <section className="detail-section shipping-section">
              <div className="detail-section-heading"><h2>{text.shippingReturns}</h2></div>
              <div className="policy-grid">
                <article><Truck size={22} /><div><h3>{text.shippingGuide}</h3><p>{text.shippingPolicy}</p></div></article>
                <article><RotateCcw size={22} /><div><h3>{text.returnGuide}</h3><p>{text.returnPolicy}</p></div></article>
              </div>
            </section>
          )}
        </div>
      </main>
      <SiteFooter />
    </div>
  );
}

export default ProductDetailPage;
