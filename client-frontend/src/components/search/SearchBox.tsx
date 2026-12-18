import {uiText} from "../../i18n/text";
import { useLocale } from '../../locale';
import Link from 'lucide-react/dist/esm/icons/link.js';
export default function SearchBox(){const {locale}=useLocale();return <div className="search-area"><a className="search-form" href="/search/url" style={{padding:'12px 18px',display:'flex',gap:10}}><Link size={20}/>{locale==='ko'?uiText("상품 URL로 찾기"):uiText("商品URLで探す")}</a></div>;}
