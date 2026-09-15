import { type FormEvent, useEffect, useMemo, useRef, useState } from 'react';
import ArrowLeft from 'lucide-react/dist/esm/icons/arrow-left.js';
import Check from 'lucide-react/dist/esm/icons/check.js';
import ChevronRight from 'lucide-react/dist/esm/icons/chevron-right.js';
import LoaderCircle from 'lucide-react/dist/esm/icons/loader-circle.js';
import MapPin from 'lucide-react/dist/esm/icons/map-pin.js';
import Search from 'lucide-react/dist/esm/icons/search.js';
import UserRound from 'lucide-react/dist/esm/icons/user-round.js';
import {
  ApiError,
  type RegistrationDetailPayload,
  type AddressResult,
  getRegistrationDetailSession,
  searchJapaneseAddress,
  submitRegistrationDetail,
} from '../../api/auth';
import { consumeLoginDestination } from '../../auth/authNavigation';
import { countries, type CountryCode, useLocale } from '../../locale';
import AuthShell from './AuthShell';

const prefectures = [
  '北海道', '青森県', '岩手県', '宮城県', '秋田県', '山形県', '福島県',
  '茨城県', '栃木県', '群馬県', '埼玉県', '千葉県', '東京都', '神奈川県',
  '新潟県', '富山県', '石川県', '福井県', '山梨県', '長野県', '岐阜県',
  '静岡県', '愛知県', '三重県', '滋賀県', '京都府', '大阪府', '兵庫県',
  '奈良県', '和歌山県', '鳥取県', '島根県', '岡山県', '広島県', '山口県',
  '徳島県', '香川県', '愛媛県', '高知県', '福岡県', '佐賀県', '長崎県',
  '熊本県', '大分県', '宮崎県', '鹿児島県', '沖縄県',
];

const initialForm: RegistrationDetailPayload = {
  nameKanji: '', nameKatakana: '', birthDate: '', gender: '', nickname: '',
  zipCode: '', province: '', baseAddress: '', detailAddress: '',
  telephone: '', mobilePhone: '', referrerId: '',
  countryCode: 'JP',
};

const detailCopies = {
  ko: {
    step: '회원가입 3 / 4', title: '회원정보를 완성해주세요.', intro: '첫 로그인에 한 번만 입력합니다. 입력한 주소는 기본 배송지로 저장됩니다.',
    country: '국가/지역', countryHelp: '선택한 국가의 언어와 통화로 화면이 표시됩니다. 배송지는 현재 일본 주소를 기준으로 합니다.',
    basic: '기본 정보', basicHelp: '수령인 확인에 필요한 정보를 입력해주세요.', nameKanji: '이름(한자)', nameKana: '이름(카타카나)', birth: '생년월일', gender: '성별', genderRequired: '성별을 선택해주세요.', genders: ['남자', '여자', '기타'], nickname: '닉네임', telephone: '일반전화', mobile: '휴대전화', referrer: '추천인 아이디', referrerPlaceholder: '추천인이 있다면 입력해주세요.',
    address: '기본 배송지', addressHelp: '일본 내 상품을 받을 주소를 등록해주세요.', postal: '우편번호', lookup: '주소 조회', province: '도도부현', select: '선택해주세요', foundAddress: '조회 주소', detailAddress: '상세 주소', back: '약관동의로 돌아가기', submit: '가입 완료', saving: '저장 중', checking: '로그인 정보를 확인하고 있습니다.', sessionTitle: '가입 정보를 확인하지 못했습니다.', loginBack: '로그인으로 돌아가기',
  },
  ja: {
    step: '会員登録 3 / 4', title: '会員情報を入力してください。', intro: '初回ログイン時のみ入力します。入力した住所は基本配送先として保存されます。',
    country: '国・地域', countryHelp: '選択した国の言語と通貨で表示します。配送先は現在、日本国内の住所に対応しています。',
    basic: '基本情報', basicHelp: '受取人の確認に必要な情報を入力してください。', nameKanji: '氏名（漢字）', nameKana: '氏名（カタカナ）', birth: '生年月日', gender: '性別', genderRequired: '性別を選択してください。', genders: ['男性', '女性', 'その他'], nickname: 'ニックネーム', telephone: '電話番号', mobile: '携帯電話', referrer: '紹介者ID', referrerPlaceholder: '紹介者がいる場合は入力してください。',
    address: '基本配送先', addressHelp: '日本国内の受取住所を登録してください。', postal: '郵便番号', lookup: '住所検索', province: '都道府県', select: '選択してください', foundAddress: '検索した住所', detailAddress: '番地・建物名', back: '利用規約へ戻る', submit: '登録完了', saving: '保存中', checking: 'ログイン情報を確認しています。', sessionTitle: '登録情報を確認できませんでした。', loginBack: 'ログインへ戻る',
  },
  en: {
    step: 'Sign up 3 / 4', title: 'Complete your profile.', intro: 'You only need to enter this once. This address will be saved as your default delivery address.',
    country: 'Country or region', countryHelp: 'Language and displayed currency follow this choice. Delivery addresses currently support Japan.',
    basic: 'Basic information', basicHelp: 'Enter the information needed to identify the recipient.', nameKanji: 'Name (Kanji)', nameKana: 'Name (Katakana)', birth: 'Date of birth', gender: 'Gender', genderRequired: 'Select a gender.', genders: ['Male', 'Female', 'Other'], nickname: 'Nickname', telephone: 'Telephone', mobile: 'Mobile phone', referrer: 'Referrer ID', referrerPlaceholder: 'Enter it if someone referred you.',
    address: 'Default delivery address', addressHelp: 'Register an address in Japan where you can receive the item.', postal: 'Postal code', lookup: 'Find address', province: 'Prefecture', select: 'Select', foundAddress: 'Address', detailAddress: 'Street and building', back: 'Back to terms', submit: 'Complete sign up', saving: 'Saving', checking: 'Checking your login information.', sessionTitle: 'We could not verify your registration.', loginBack: 'Back to login',
  },
} as const;

function formatTelephone(value: string) {
  const digits = value.replace(/\D/g, '').slice(0, 10);
  if (digits.startsWith('02') && digits.length === 9) return `${digits.slice(0, 2)}-${digits.slice(2, 5)}-${digits.slice(5)}`;
  if (digits.startsWith('02') && digits.length === 10) return `${digits.slice(0, 2)}-${digits.slice(2, 6)}-${digits.slice(6)}`;
  if (digits.length === 10) return `${digits.slice(0, 3)}-${digits.slice(3, 6)}-${digits.slice(6)}`;
  return value;
}

function formatMobilePhone(value: string) {
  const digits = value.replace(/\D/g, '').slice(0, 11);
  return digits.length === 11 ? `${digits.slice(0, 3)}-${digits.slice(3, 7)}-${digits.slice(7)}` : value;
}

function yesterday() {
  const date = new Date();
  date.setDate(date.getDate() - 1);
  return date.toISOString().slice(0, 10);
}

function RegistrationDetailPage() {
  const { country, locale, setCountry } = useLocale();
  const copy = detailCopies[locale];
  const [form, setForm] = useState(initialForm);
  const [addresses, setAddresses] = useState<AddressResult[]>([]);
  const [checkingSession, setCheckingSession] = useState(true);
  const [sessionError, setSessionError] = useState('');
  const [searchingAddress, setSearchingAddress] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [errors, setErrors] = useState<string[]>([]);
  const [genderError, setGenderError] = useState('');
  const [addressMessage, setAddressMessage] = useState('');
  const submittingRef = useRef(false);
  const maxBirthDate = useMemo(yesterday, []);

  useEffect(() => {
    let active = true;
    getRegistrationDetailSession()
      .catch((error) => {
        if (!active) return;
        if (error instanceof ApiError && error.status === 409) {
          window.location.replace('/login/terms');
          return;
        }
        if (error instanceof ApiError && error.status === 401) {
          window.location.replace('/login?reason=registration-expired');
          return;
        }
        setSessionError('가입 정보를 확인하지 못했습니다. 잠시 후 다시 시도해주세요.');
      })
      .finally(() => {
        if (active) setCheckingSession(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const update = (name: keyof RegistrationDetailPayload, value: string) => {
    setForm((current) => ({ ...current, [name]: value }));
  };

  const handleAddressSearch = async () => {
    const postalCode = form.zipCode.replace(/\D/g, '');
    setErrors([]);
    setAddresses([]);
    if (postalCode.length !== 7) {
      setAddressMessage('7자리 일본 우편번호를 입력해주세요. 예: 1000005');
      return;
    }
    setSearchingAddress(true);
    setAddressMessage('주소를 조회하고 있습니다.');
    try {
      const results = await searchJapaneseAddress(postalCode);
      setAddresses(results);
      if (results.length === 0) setAddressMessage('해당 우편번호의 주소를 찾지 못했습니다.');
      else if (results.length === 1) selectAddress(results[0]);
      else setAddressMessage('주소가 여러 개 검색되었습니다. 알맞은 주소를 선택해주세요.');
    } catch {
      setAddressMessage('주소 조회에 실패했습니다. 잠시 후 다시 시도해주세요.');
    } finally {
      setSearchingAddress(false);
    }
  };

  const selectAddress = (address: AddressResult) => {
    setForm((current) => ({
      ...current,
      zipCode: address.zipCode,
      province: address.province,
      baseAddress: address.detailAddress,
      detailAddress: '',
    }));
    setAddresses([]);
    setAddressMessage('조회한 주소를 입력했습니다. 나머지 상세 주소를 작성해주세요.');
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!form.gender) {
      setGenderError(copy.genderRequired);
      return;
    }
    setGenderError('');
    if (submittingRef.current) return;
    submittingRef.current = true;
    setErrors([]);
    setSubmitting(true);
    try {
      await submitRegistrationDetail({ ...form, countryCode: country });
      window.location.replace(consumeLoginDestination() ?? '/');
    } catch (error) {
      if (error instanceof ApiError) {
        if (error.status === 401) {
          window.location.replace('/login?reason=registration-expired');
          return;
        }
        setErrors(error.messages);
      } else {
        setErrors(['회원정보 저장 중 오류가 발생했습니다. 다시 시도해주세요.']);
      }
    } finally {
      submittingRef.current = false;
      setSubmitting(false);
    }
  };

  if (checkingSession) {
    return <div className="auth-loading"><LoaderCircle className="spin" aria-hidden="true" /><span>{copy.checking}</span></div>;
  }

  if (sessionError) {
    return (
      <AuthShell>
        <main className="auth-container oauth-callback-page">
          <h1>{copy.sessionTitle}</h1>
          <p className="form-alert" role="alert">{sessionError}</p>
          <a href="/login">{copy.loginBack}</a>
        </main>
      </AuthShell>
    );
  }

  return (
    <AuthShell step={copy.step}>
      <main className="auth-container additional-layout">
        <header className="additional-heading">
          <div><p className="auth-kicker">COMPLETE YOUR PROFILE</p><h1>{copy.title}</h1></div>
          <p>{copy.intro}</p>
        </header>

        <div className="signup-progress" aria-label="가입 진행 단계">
          <span className="done"><Check size={14} /> Google 인증</span>
          <i />
          <span className="done"><Check size={14} /> 약관동의</span>
          <i />
          <span className="active">추가정보 입력</span>
          <i />
          <span>가입 완료</span>
        </div>

        <form className="additional-form" onSubmit={handleSubmit}>
          {errors.length > 0 && <div className="form-alert error-list" role="alert">{errors.map((error) => <p key={error}>{error}</p>)}</div>}

          <section className="form-section" aria-labelledby="personal-title">
            <div className="form-section-heading"><span><UserRound size={21} /></span><div><h2 id="personal-title">{copy.basic}</h2><p>{copy.basicHelp}</p></div></div>
            <div className="form-grid form-grid-two">
              <label className="country-preference"><span>{copy.country} <b>*</b></span><select required value={country} onChange={(event) => setCountry(event.target.value as CountryCode)}>{countries.map((code) => <option key={code} value={code}>{new Intl.DisplayNames([locale], { type: 'region' }).of(code) ?? code}</option>)}</select><small>{copy.countryHelp}</small></label>
              <label><span>{copy.nameKanji} <b>*</b></span><input required maxLength={100} value={form.nameKanji} onChange={(e) => update('nameKanji', e.target.value)} placeholder="山田 太郎" autoComplete="name" /></label>
              <label><span>{copy.nameKana} <b>*</b></span><input required maxLength={100} value={form.nameKatakana} onChange={(e) => update('nameKatakana', e.target.value)} placeholder="ヤマダ タロウ" /></label>
              <label><span>{copy.birth} <b>*</b></span><input required type="date" max={maxBirthDate} value={form.birthDate} onChange={(e) => update('birthDate', e.target.value)} /></label>
              <fieldset className="gender-field"><legend>{copy.gender} <b>*</b></legend><div className="gender-options">{copy.genders.map((label, index) => { const value = ['남자', '여자', '기타'][index]; return <label key={value} className={form.gender === value ? 'selected' : ''}><input type="radio" name="gender" value={value} checked={form.gender === value} onChange={(e) => { update('gender', e.target.value); setGenderError(''); }} /><span>{label}</span></label>; })}</div>{genderError && <p className="field-error" role="alert">{genderError}</p>}</fieldset>
              <label><span>{copy.nickname} <b>*</b></span><input required maxLength={100} value={form.nickname} onChange={(e) => update('nickname', e.target.value)} placeholder="ZIK:00" /></label>
              <label><span>{copy.telephone} <b>*</b></span><input required type="tel" maxLength={13} value={form.telephone} onChange={(e) => update('telephone', e.target.value)} onBlur={(e) => update('telephone', formatTelephone(e.target.value))} placeholder="02-123-1234" autoComplete="tel" /></label>
              <label><span>{copy.mobile} <b>*</b></span><input required type="tel" maxLength={13} value={form.mobilePhone} onChange={(e) => update('mobilePhone', e.target.value)} onBlur={(e) => update('mobilePhone', formatMobilePhone(e.target.value))} placeholder="090-1234-1234" autoComplete="tel-national" /></label>
              <label><span>{copy.referrer}</span><input maxLength={36} value={form.referrerId} onChange={(e) => update('referrerId', e.target.value)} placeholder={copy.referrerPlaceholder} autoComplete="off" /></label>
            </div>
          </section>

          <section className="form-section" aria-labelledby="address-title">
            <div className="form-section-heading"><span><MapPin size={21} /></span><div><h2 id="address-title">{copy.address}</h2><p>{copy.addressHelp}</p></div></div>
            <div className="address-fields">
              <div className="postal-search-row">
                <label><span>{copy.postal} <b>*</b></span><input required value={form.zipCode} onChange={(e) => { update('zipCode', e.target.value); update('baseAddress', ''); }} placeholder="100-0005" inputMode="numeric" /></label>
                <button type="button" onClick={handleAddressSearch} disabled={searchingAddress}>{searchingAddress ? <LoaderCircle className="spin" size={18} /> : <Search size={18} />} {copy.lookup}</button>
              </div>
              {addressMessage && <p className="address-message" aria-live="polite">{addressMessage}</p>}
              {addresses.length > 0 && <div className="address-result-list">{addresses.map((address) => <button type="button" key={`${address.zipCode}-${address.detailAddress}`} onClick={() => selectAddress(address)}><MapPin size={17} /><span><strong>{address.zipCode}</strong>{address.province} {address.detailAddress}</span><ChevronRight size={17} /></button>)}</div>}
              <div className="form-grid">
                <label><span>{copy.province} <b>*</b></span><select required value={form.province} onChange={(e) => update('province', e.target.value)}><option value="">{copy.select}</option>{prefectures.map((item) => <option value={item} key={item}>{item}</option>)}</select></label>
                <label><span>{copy.foundAddress} <b>*</b></span><input required readOnly value={form.baseAddress} placeholder={copy.lookup} /></label>
                <label><span>{copy.detailAddress} <b>*</b></span><input required maxLength={150} value={form.detailAddress} onChange={(e) => update('detailAddress', e.target.value)} placeholder="1-2-3 ○○マンション 101号室" autoComplete="street-address" /></label>
              </div>
            </div>
          </section>

          <div className="form-submit-row">
            <a className="detail-back-button" href="/login/terms"><ArrowLeft size={18} /> {copy.back}</a>
            <button className="complete-button" type="submit" disabled={submitting}>{submitting ? <><LoaderCircle className="spin" size={19} /> {copy.saving}</> : <>{copy.submit} <ChevronRight size={20} /></>}</button>
          </div>
        </form>
      </main>
    </AuthShell>
  );
}

export default RegistrationDetailPage;
