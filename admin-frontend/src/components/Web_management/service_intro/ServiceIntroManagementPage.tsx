import { useState } from 'react';
import { HomepageContentManagementPage } from '../HomepageContentManagementPage';

const sections = { hero: '대표 안내', process: '이용 절차', value: '운영 기준' } as const;
type Section = keyof typeof sections;

export function ServiceIntroManagementPage() {
  const [section, setSection] = useState<Section>('hero');
  return <>
    <nav className="web-management-tabs" aria-label="서비스 소개 항목">
      {(Object.keys(sections) as Section[]).map(key => <button type="button" key={key}
        className={'web-management-tab' + (section === key ? ' active' : '')}
        aria-pressed={section === key} onClick={() => setSection(key)}>{sections[key]}</button>)}
    </nav>
    <HomepageContentManagementPage key={section} config={{
      endpoint: 'service-intro/' + section, title: '서비스 소개 관리', itemName: sections[section],
      description: '이용 안내 페이지에 공개할 내용을 관리합니다.',
      subtitleLabel: '상단 문구', contentLabel: '안내 내용', image: section === 'hero', imageRequired: false,
      previewPath: () => '/service-intro',
    }}/>
  </>;
}
