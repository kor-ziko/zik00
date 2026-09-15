import { products } from '../../data';
import { useDisplayCurrency } from '../../hooks/useDisplayCurrency';
import { useLocale } from '../../locale';

function ProductSection() {
  const { copy } = useLocale();
  const { currency: displayCurrency, format: formatDisplayPrice } = useDisplayCurrency();
  return (
    <section className="recommendations" id="recommendations">
      <span className="section-anchor" id="reviews" aria-hidden="true" />
      <div className="section-heading">
        <div>
          <span>{copy.products.eyebrow}</span>
          <h2>{copy.products.title}</h2>
        </div>
      </div>

      <div className="product-grid">
        {products.map((product) => {
          const sourceCurrency = product.currency ?? 'KRW';
          const displayPrice = formatDisplayPrice(product.price, sourceCurrency);
          const displayOriginalPrice = product.originalPrice
            ? formatDisplayPrice(product.originalPrice, sourceCurrency)
            : null;
          return <article className="product-card" key={product.id}>
            <div className="product-image-wrap">
              <a className="product-image-link" href={`/products/${product.slug ?? product.id}`}>
                <img
                  className={product.currency === 'KRW' ? 'kream-product-image' : undefined}
                  src={product.image}
                  alt={product.name}
                  loading="lazy"
                  decoding="async"
                />
              </a>
              {product.badge && <span>{product.badge}</span>}
            </div>

            <a className="product-info" href={`/products/${product.slug ?? product.id}`}>
              <p className="product-category">{product.category}</p>
              <h3>{product.name}</h3>
              <div className="price-row">
                <strong>{displayPrice ?? '환율 계산 중'}</strong>
                {sourceCurrency === 'KRW' && displayCurrency !== 'KRW' && <small className="product-source-price">(₩{product.price.toLocaleString('ko-KR')})</small>}
                {displayOriginalPrice !== null && <del>{displayOriginalPrice ?? '환율 계산 중'}</del>}
              </div>
              <p className="shipping-note">예상 국제배송비는 결제 시 반영</p>
            </a>
          </article>;
        })}
      </div>
    </section>
  );
}

export default ProductSection;
