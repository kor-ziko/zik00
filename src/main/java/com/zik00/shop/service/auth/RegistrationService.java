package com.zik00.shop.service.auth;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Map;
import java.util.Set;

import com.zik00.shop.domain.DeliveryAddress;
import com.zik00.shop.domain.User;
import com.zik00.shop.dto.auth.RegistrationDetailRequest;
import com.zik00.shop.dto.mypage.JapanPostalCodeResponse;
import com.zik00.shop.repository.DeliveryAddressRepository;
import com.zik00.shop.repository.UserRepository;
import com.zik00.admin.domain.member_management.reward_point.RewardPointHistory;
import com.zik00.admin.domain.settings_management.common.SettingEntry;
import com.zik00.admin.repository.member_management.reward_point.RewardPointHistoryRepository;
import com.zik00.admin.repository.settings_management.common.SettingEntryRepository;
import com.zik00.shop.service.JapanPostalCodeSearchService;
import com.zik00.shop.util.PhoneNumberFormatter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
@Transactional(readOnly = true)
public class RegistrationService {
    private static final Set<String> ISO_COUNTRIES = Set.of(Locale.getISOCountries());
    private final AuthenticatedUserService authenticatedUserService;
    private final UserRepository userRepository;
    private final DeliveryAddressRepository deliveryAddressRepository;
    private final JapanPostalCodeSearchService postalCodeSearchService;
    private final SettingEntryRepository settingRepository;
    private final RewardPointHistoryRepository pointHistoryRepository;
    private final ObjectMapper objectMapper;

    public RegistrationService(
            AuthenticatedUserService authenticatedUserService,
            UserRepository userRepository,
            DeliveryAddressRepository deliveryAddressRepository,
            JapanPostalCodeSearchService postalCodeSearchService,
            SettingEntryRepository settingRepository,
            RewardPointHistoryRepository pointHistoryRepository,
            ObjectMapper objectMapper
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.userRepository = userRepository;
        this.deliveryAddressRepository = deliveryAddressRepository;
        this.postalCodeSearchService = postalCodeSearchService;
        this.settingRepository = settingRepository;
        this.pointHistoryRepository = pointHistoryRepository;
        this.objectMapper = objectMapper;
    }

    public boolean isCurrentUserRegistrationComplete() {
        return isRegistrationComplete(authenticatedUserService.getCurrentUser());
    }

    public boolean isRegistrationComplete(User user) {
        return user.hasCompletedRegistration()
                && deliveryAddressRepository.existsByMemberId(user.getMemberId());
    }

    public PreparedRegistration prepareRegistration(RegistrationDetailRequest request) {
        JapanPostalCodeResponse selectedAddress = verifySelectedAddress(request);
        String telephone = PhoneNumberFormatter.formatTelephone(request.getTelephone());
        String mobilePhone = PhoneNumberFormatter.formatMobilePhone(request.getMobilePhone());
        return new PreparedRegistration(
                request.getNameKanji(),
                request.getNameKatakana(),
                request.getBirthDate(),
                request.getGender(),
                request.getNickname(),
                telephone,
                mobilePhone,
                verifyCountryCode(request.getCountryCode()),
                selectedAddress.getZipCode(),
                selectedAddress.getProvince(),
                joinAddress(selectedAddress.getDetailAddress(), request.getDetailAddress()),
                verifyReferrer(request.getReferrerId())
        );
    }

    @Transactional
    public User completeOAuthRegistration(
            PendingOAuthRegistrationService.AcceptedOAuthRegistration acceptedRegistration,
            PreparedRegistration detail
    ) {
        OAuthProfile oauthAccount = acceptedRegistration.account();
        String loginId = oauthAccount.loginId();
        Optional<User> existingMember = userRepository.findByLoginId(loginId);
        boolean newMember = existingMember.isEmpty();
        User user = existingMember
                .orElseGet(() -> User.createOAuthUser(
                        loginId,
                        oauthAccount.email()
                ));
        boolean rejoining = "WITHDRAWN".equals(user.getMemberStatus());
        List<DeliveryAddress> deliveryAddresses = user.getMemberId() > 0
                ? deliveryAddressRepository.findUserAddresses(user.getMemberId())
                : List.of();
        boolean hasDeliveryAddress = !deliveryAddresses.isEmpty();
        if (!rejoining && user.hasCompletedRegistration() && hasDeliveryAddress) {
            return user;
        }

        user.completeRegistration(
                detail.nameKanji(),
                detail.nameKatakana(),
                detail.birthDate(),
                detail.gender(),
                detail.nickname(),
                detail.telephone(),
                detail.mobilePhone(),
                detail.countryCode(),
                acceptedRegistration.alarmConsent()
        );
        if (rejoining) {
            user.changeMemberStatus("ACTIVE");
        }
        user = userRepository.save(user);
        if (newMember && !detail.referrerId().isEmpty()) {
            rewardReferrer(detail.referrerId());
        }

        if (rejoining && hasDeliveryAddress) {
            DeliveryAddress primaryAddress = deliveryAddresses.getFirst();
            deliveryAddresses.forEach(DeliveryAddress::clearDefaultAddress);
            primaryAddress.update(
                    "기본 배송지",
                    detail.nameKanji(),
                    detail.mobilePhone(),
                    detail.zipCode(),
                    detail.province(),
                    detail.detailAddress(),
                    true
            );
        } else if (!hasDeliveryAddress) {
            deliveryAddressRepository.save(new DeliveryAddress(
                    0,
                    user.getMemberId(),
                    "기본 배송지",
                    detail.nameKanji(),
                    detail.mobilePhone(),
                    detail.zipCode(),
                    detail.province(),
                    detail.detailAddress(),
                    true
            ));
        }
        return user;
    }

    private JapanPostalCodeResponse verifySelectedAddress(RegistrationDetailRequest request) {
        List<JapanPostalCodeResponse> candidates = postalCodeSearchService.findByPostalCode(request.getZipCode());
        return candidates.stream()
                .filter(candidate -> candidate.getProvince().equals(normalize(request.getProvince())))
                .filter(candidate -> candidate.getDetailAddress().equals(normalize(request.getBaseAddress())))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("우편번호를 다시 조회해 주소를 선택해주세요."));
    }

    private String joinAddress(String baseAddress, String detailAddress) {
        return normalize(baseAddress) + " " + normalize(detailAddress);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private String verifyReferrer(String referrerId) {
        String normalized = normalize(referrerId);
        if (normalized.isEmpty()) return "";
        User referrer = userRepository.findByAccessId(normalized)
                .orElseThrow(() -> new IllegalArgumentException("추천인 아이디를 확인해주세요."));
        if (!"ACTIVE".equals(referrer.getMemberStatus())) {
            throw new IllegalArgumentException("활성 회원만 추천인으로 등록할 수 있습니다.");
        }
        return normalized;
    }

    private String verifyCountryCode(String countryCode) {
        String normalized = normalize(countryCode).toUpperCase(Locale.ROOT);
        if (!ISO_COUNTRIES.contains(normalized)) throw new IllegalArgumentException("지원하지 않는 국가입니다.");
        return normalized;
    }

    private void rewardReferrer(String referrerId) {
        int reward = referralReward();
        if (reward <= 0) return;
        User referrer = userRepository.findByAccessId(referrerId)
                .orElseThrow(() -> new IllegalArgumentException("추천인 아이디를 확인해주세요."));
        referrer.adjustRewardPoint(reward);
        pointHistoryRepository.save(new RewardPointHistory(
                referrer.getMemberId(), reward, referrer.getRewardPoint(), "회원 추천 보상"
        ));
    }

    private int referralReward() {
        return settingRepository.findByTypeOrderByDisplayOrderAscIdAsc("REFERRAL_REWARD").stream()
                .filter(SettingEntry::isActive)
                .findFirst()
                .map(setting -> {
                    try {
                        Map<?, ?> fields = objectMapper.readValue(setting.getFieldData(), Map.class);
                        Object value = fields.get("rewardPoint");
                        return Integer.parseInt(value == null ? "0" : String.valueOf(value));
                    } catch (JacksonException | NumberFormatException exception) {
                        return 0;
                    }
                })
                .orElse(0);
    }

    public record PreparedRegistration(
            String nameKanji,
            String nameKatakana,
            java.time.LocalDate birthDate,
            String gender,
            String nickname,
            String telephone,
            String mobilePhone,
            String countryCode,
            String zipCode,
            String province,
            String detailAddress,
            String referrerId
    ) {
    }
}
