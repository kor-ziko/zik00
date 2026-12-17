export type SearchState = {searchStatus?:string;japaneseSearchStatus?:string;analysisMode?:string};
export function searchNotice(state:SearchState,korean:boolean):string{
 if(state.analysisMode==='OPENAI')return korean?'AI가 분석한 후보입니다. 동일 상품 여부와 가격·옵션은 별도 확인이 필요합니다.':'AIが分析した候補です。同一商品かどうかと価格・オプションは別途確認が必要です。';
 return korean?'등록 상품과 외부 검색 후보입니다. 상품 정보를 불러온 뒤 가격·옵션을 확인해주세요.':'登録商品と外部検索の候補です。商品情報を読み込んで価格・オプションをご確認ください。';
}
export function searchFeedback(state:SearchState|null, capabilities:{ai:boolean;liveSearch:boolean}|null, image:boolean, korean:boolean):string[] {
  const text=(ja:string,ko:string)=>korean?ko:ja;
  const messages:string[]=[];
  if(image&&capabilities&&!capabilities.ai)messages.push(text('画像AIは未設定です。現在は読み込み済み商品の色・形の近さで検索します。ブランドやモデルの認識は利用できません。','사진 AI가 미설정입니다. 현재는 불러온 상품의 색·형태 유사도로 검색하며 브랜드·모델 인식은 사용할 수 없습니다.'));
  if(state?.analysisMode==='LOCAL_FALLBACK')messages.push(text('AIに接続できず、登録済み商品の検索に切り替えました。','AI 연결에 실패하여 등록된 상품 검색으로 전환했습니다.'));
  const status=state?.searchStatus;
  if(status==='PARTIAL')messages.push(text('一部の商品検索サービスに接続できませんでした。取得できた候補を表示しています。','일부 상품검색 서비스에 연결하지 못했습니다. 조회에 성공한 후보를 표시합니다.'));
  if(status==='NOT_CONFIGURED'||(!state&&capabilities&&!capabilities.liveSearch))messages.push(text('外部商品検索は未設定です。商品URL検索または登録済み商品をご利用ください。','외부 상품 검색이 미설정입니다. 상품 URL 검색 또는 등록된 상품을 이용해주세요.'));
  if(status==='UNAUTHORIZED')messages.push(text('外部商品検索の認証に失敗しました。管理者による接続設定の確認が必要です。','외부 상품 검색 인증에 실패했습니다. 관리자의 연결 설정 확인이 필요합니다.'));
  if(status==='DAILY_LIMIT'||status==='RATE_LIMITED')messages.push(text('外部検索の利用上限に達しました。登録済み商品の結果を表示します。','외부 검색 사용 한도에 도달했습니다. 등록된 상품의 검색 결과를 표시합니다.'));
  if(status==='UNAVAILABLE')messages.push(text('外部商品検索に接続できませんでした。しばらくしてから再検索してください。','외부 상품 검색에 연결하지 못했습니다. 잠시 후 다시 검색해주세요.'));
  if(state?.japaneseSearchStatus&&['UNAVAILABLE','UNAUTHORIZED','DAILY_LIMIT','RATE_LIMITED'].includes(state.japaneseSearchStatus))messages.push(text('日本側の外部検索結果を取得できませんでした。比較価格は未確認です。','일본 측 외부 검색 결과를 받지 못했습니다. 비교 가격은 미확인입니다.'));
  return messages;
}

/** Never display upstream HTML or include credentials in a client error. */
export async function discoveryResponse<T>(response:Response):Promise<T>{
  const raw=await response.text();let data:unknown;
  try{data=raw?JSON.parse(raw):undefined;}catch{data=undefined;}
  if(!response.ok){
    const record=data&&typeof data==='object'?data as Record<string,unknown>:{};
    const messages=Array.isArray(record.messages)?record.messages.filter((value):value is string=>typeof value==='string'&&value.trim().length>0):[];
    const message=messages[0]||(typeof record.message==='string'?record.message:typeof record.detail==='string'?record.detail:'');
    if(response.status===401)throw new Error('ログインしてください。 / 로그인이 필요합니다.');
    if(response.status===403&&(/CORS|허용되지 않은.*출처|허용되지 않은.*요청/.test(message)||raw.trim()==='Invalid CORS request'))throw new Error('接続元が許可されていません。管理者にお問い合わせください。 / 접속 주소가 허용되지 않았습니다. 관리자에게 문의해주세요.');
    if([502,503,504].includes(response.status))throw new Error('サーバーに接続できません。 / 서버에 연결하지 못했습니다. 잠시 후 다시 시도해주세요.');
    if(response.status===429)throw new Error('しばらくしてから再検索してください。 / 요청이 많습니다. 잠시 후 다시 검색해주세요.');
    throw new Error(message||'処理できませんでした。再読み込みしてお試しください。 / 처리하지 못했습니다. 새로고침 후 다시 시도해주세요.');
  }
  if(raw&&data===undefined)throw new Error('APIの応答を確認できません。 / API 응답 형식이 올바르지 않습니다. 관리자에게 문의해주세요.');
  return data as T;
}
