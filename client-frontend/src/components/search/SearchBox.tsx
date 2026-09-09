import LoaderCircle from 'lucide-react/dist/esm/icons/loader-circle.js';
import Search from 'lucide-react/dist/esm/icons/search.js';
import X from 'lucide-react/dist/esm/icons/x.js';
import { FormEvent, useState } from 'react';
import { ProductUrlResolutionError, resolveProductUrl } from '../../api/product';
import { useLocale } from '../../locale';

function SearchBox() {
  const { copy } = useLocale();
  const [url, setUrl] = useState('');
  const [resolving, setResolving] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const normalized = url.trim();
    if (!normalized || resolving) return;
    try {
      const parsed = new URL(normalized);
      if (parsed.protocol !== 'http:' && parsed.protocol !== 'https:') throw new Error();
    } catch {
      setError(copy.search.invalidUrl);
      return;
    }

    setResolving(true);
    setError('');
    try {
      const result = await resolveProductUrl(normalized);
      window.location.assign(`/products/${encodeURIComponent(result.productId)}`);
    } catch (reason) {
      if (reason instanceof ProductUrlResolutionError && reason.status === 422) {
        window.location.assign(`/purchase-agency/apply?${new URLSearchParams({ url: normalized })}`);
        return;
      }
      setError(reason instanceof Error ? reason.message : copy.search.failed);
      setResolving(false);
    }
  };

  return (
    <div className="search-area">
      <form className="search-form" onSubmit={handleSubmit} aria-busy={resolving}>
        <label className="sr-only" htmlFor="product-url">{copy.search.label}</label>
        <input
          id="product-url"
          type="url"
          value={url}
          onChange={(event) => { setUrl(event.target.value); setError(''); }}
          placeholder={copy.search.placeholder}
          autoComplete="url"
        />
        {url && (
          <button className="clear-query-button" type="button" onClick={() => setUrl('')} aria-label={copy.search.clear}>
            <X size={17} />
          </button>
        )}
        <button className="search-submit" type="submit" aria-label={copy.search.submit} disabled={resolving}>
          {resolving ? <LoaderCircle className="spin" size={20} /> : <Search size={23} />}
        </button>
      </form>
      {error && <p className="search-url-error" role="alert">{error}</p>}
    </div>
  );
}

export default SearchBox;
