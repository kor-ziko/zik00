import Calculator from 'lucide-react/dist/esm/icons/calculator.js';
import Clock3 from 'lucide-react/dist/esm/icons/clock-3.js';
import PackageCheck from 'lucide-react/dist/esm/icons/package-check.js';
import { useLocale } from '../../locale';
import { useHomepageContent } from '../../homepage/HomepageContentContext';
import { managedHref } from '../../homepage/managedLink';

function ServiceStrip() {
  const { copy, locale } = useLocale();
  const managed = useHomepageContent('OTHER_BANNER');
  const icons = [PackageCheck, Calculator, Clock3];
  const items = managed.length
    ? managed.map((item, index) => locale === 'ko' ? item : {
      ...item,
      title: copy.service[index]?.title ?? item.title,
      subtitle: copy.service[index]?.body ?? item.subtitle,
    })
    : copy.service.map((item,index)=>({id:index,title:item.title,subtitle:item.body,linkUrl:null,imageUrl:null}));
  return (
    <section className="service-strip" id="service" aria-label={copy.header.navigation[1]}>
      {items.map((item,index)=>{
        const Icon=icons[index%icons.length];
        const body=<>{item.imageUrl?<img className="service-strip-image" src={item.imageUrl} alt=""/>:<Icon size={22}/>}<span><strong>{item.title}</strong>{item.subtitle}</span></>;
        if(item.linkUrl)return <a key={item.id} href={managedHref(item.linkUrl)}>{body}</a>;
        return <div key={item.id}>{body}</div>;
      })}
    </section>
  );
}

export default ServiceStrip;
