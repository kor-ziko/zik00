# ZIK:00 사용자 메인 디자인 하네스

이 문서는 사용자 프론트 메인 화면의 기준 디자인과 동작을 정리한다. 현재 단계에서는 실제 상품 API 대신 `src/data.ts`의 목업 데이터를 사용한다.

## 실행

```bash
cd zik00/client-frontend
npm install
npm run dev
```

브라우저에서 `http://localhost:5174`를 연다. Google 로그인 세션 쿠키를 Spring Boot와 공유하기 위해 `localhost`를 사용한다.

## 화면 구조

```text
App
├── SiteHeader
│   ├── 회원 메뉴
│   ├── 상품 URL 입력
│   └── 마이페이지·찜·장바구니
├── HeroCarousel
├── ServiceStrip
├── ProductSection
├── QuickMenu
└── SiteFooter
```

## 디자인 기준

- 최대 콘텐츠 폭: `1240px`
- 주요 색상: 검정 `#20242b`, 파랑 `#246bfd`, 빨강 `#e45163`, 노랑 `#f2bf3d`
- 글꼴: `Noto Sans KR`
- 데스크톱 우선으로 구성하고 `820px`, `540px`에서 모바일 레이아웃으로 변경한다.
- 오른쪽 빠른 메뉴는 스크롤 중에도 화면 오른쪽에 고정한다.
- 상품 이미지는 동일한 비율을 유지해 상품명이 바뀌어도 레이아웃이 흔들리지 않게 한다.

## 상품 URL 가져오기

헤더 입력창에는 상품을 판매하는 페이지의 `http` 또는 `https` URL만 입력한다.
URL 확인에 성공하면 가져온 상품의 상세 페이지로 이동한다. 상품명 키워드 검색과
최근·인기 검색어 기능은 제공하지 않는다.

## API 연결 지점

백엔드가 준비되면 다음 순서로 목업을 교체한다.

| 기능 | 현재 | 예정 API |
|---|---|---|
| 메인 배너 | `heroSlides` | `GET /api/banners?placement=MAIN` |
| 여름 추천 상품 | `products` | `GET /api/products?theme=SUMMER` |
| 상품 URL 가져오기 | 백엔드 연동 | `POST /api/products/url/resolve` |
| 찜하기 | 화면 버튼만 존재 | `POST /api/wishlist/{productId}` |

## 주요 파일

```text
src/
├── components/
│   ├── home/
│   ├── layout/
│   └── search/
├── data.ts
├── App.tsx
└── styles.css
```

`data.ts`는 디자인 확인용 데이터, `components`는 화면, `hooks`는 화면과 분리된 상태 관리 역할을 담당한다.
