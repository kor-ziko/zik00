package com.zik00.admin.service.member_management.member_message;

import com.zik00.admin.dto.member_management.member_message.AdminMemberMessageRequest;
import com.zik00.admin.repository.member_management.member_list.MemberListRepository;
import com.zik00.shop.domain.User;
import com.zik00.shop.domain.mypage.MemberMessage;
import com.zik00.shop.repository.mypage.message.MemberMessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminMemberMessageService {
    private final MemberListRepository memberRepository;
    private final MemberMessageRepository messageRepository;

    public AdminMemberMessageService(MemberListRepository memberRepository, MemberMessageRepository messageRepository) {
        this.memberRepository = memberRepository;
        this.messageRepository = messageRepository;
    }

    @Transactional
    public void send(AdminMemberMessageRequest request) {
        User member = memberRepository.findById(request.memberId())
                .filter(user -> "ACTIVE".equals(user.getMemberStatus()))
                .orElseThrow(() -> new IllegalArgumentException("쪽지를 받을 수 있는 회원을 찾을 수 없습니다."));
        messageRepository.save(new MemberMessage(member.getMemberId(), request.title(), request.content()));
    }
}
