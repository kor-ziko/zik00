import { HomepageContentManagementPage } from '../HomepageContentManagementPage';

export function RecommendedProductPage() {
  return <HomepageContentManagementPage config={{
    endpoint: 'recommended-products', title: '추천상품 관리', itemName: '추천상품',
    description: '사용자 홈에 노출할 상품 이미지와 상품 상세 주소를 관리합니다.',
    subtitleLabel: '상품 설명', image: true, imageRequired: true, link: true, schedule: true,
    previewPath: () => '/#recommended-products',
  }}/>;
}
