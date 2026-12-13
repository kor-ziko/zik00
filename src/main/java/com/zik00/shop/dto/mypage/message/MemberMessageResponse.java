package com.zik00.shop.dto.mypage.message;

import com.zik00.shop.domain.mypage.MemberMessage;
import java.time.LocalDateTime;

public record MemberMessageResponse(
        long id, String title, String content, boolean read, LocalDateTime createdAt, LocalDateTime readAt
) {
    public static MemberMessageResponse from(MemberMessage message) {
        return new MemberMessageResponse(
                message.getMessageId(), message.getTitle(), message.getContent(),
                message.getReadAt() != null, message.getCreatedAt(), message.getReadAt()
        );
    }
}
