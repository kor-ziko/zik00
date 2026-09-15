package com.zik00.shop.service.mypage.message;

import com.zik00.shop.domain.User;
import com.zik00.shop.domain.mypage.MemberMessage;
import com.zik00.shop.dto.mypage.message.MemberMessageResponse;
import com.zik00.shop.repository.mypage.message.MemberMessageRepository;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MypageMessageService {
    private final AuthenticatedUserService authenticatedUserService;
    private final MemberMessageRepository repository;

    public MypageMessageService(AuthenticatedUserService authenticatedUserService, MemberMessageRepository repository) {
        this.authenticatedUserService = authenticatedUserService;
        this.repository = repository;
    }

    public List<MemberMessageResponse> findAll() {
        return repository.findByMemberIdOrderByCreatedAtDescMessageIdDesc(currentMemberId())
                .stream().map(MemberMessageResponse::from).toList();
    }

    public long unreadCount() {
        return repository.countByMemberIdAndReadAtIsNull(currentMemberId());
    }

    @Transactional
    public void markRead(long messageId) {
        MemberMessage message = repository.findByMessageIdAndMemberId(messageId, currentMemberId())
                .orElseThrow(() -> new IllegalArgumentException("쪽지를 찾을 수 없습니다."));
        message.markRead();
    }

    private long currentMemberId() {
        User user = authenticatedUserService.getCurrentUser();
        return user.getMemberId();
    }
}
