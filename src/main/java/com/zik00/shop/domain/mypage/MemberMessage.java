package com.zik00.shop.domain.mypage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;

@Getter
@Entity
@Table(name = "member_message")
public class MemberMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "message_id")
    private Long messageId;

    @Column(name = "user_id", nullable = false)
    private long memberId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String content;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected MemberMessage() {
    }

    public MemberMessage(long memberId, String title, String content) {
        this.memberId = memberId;
        this.title = title.trim();
        this.content = content.trim();
        this.createdAt = LocalDateTime.now();
    }

    public void markRead() {
        if (readAt == null) readAt = LocalDateTime.now();
    }
}
