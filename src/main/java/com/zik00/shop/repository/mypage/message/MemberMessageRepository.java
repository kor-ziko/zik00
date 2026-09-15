package com.zik00.shop.repository.mypage.message;

import com.zik00.shop.domain.mypage.MemberMessage;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberMessageRepository extends JpaRepository<MemberMessage, Long> {
    List<MemberMessage> findByMemberIdOrderByCreatedAtDescMessageIdDesc(long memberId);
    Optional<MemberMessage> findByMessageIdAndMemberId(long messageId, long memberId);
    long countByMemberIdAndReadAtIsNull(long memberId);
}
