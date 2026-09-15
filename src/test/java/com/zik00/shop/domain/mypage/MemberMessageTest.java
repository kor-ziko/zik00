package com.zik00.shop.domain.mypage;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MemberMessageTest {
    @Test
    void marksUnreadMessageAsRead() {
        MemberMessage message = new MemberMessage(1L, "제목", "내용");

        message.markRead();

        assertThat(message.getReadAt()).isNotNull();
    }
}
