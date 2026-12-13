package com.zik00.shop.controller.mypage.message;

import com.zik00.shop.dto.mypage.message.MemberMessageResponse;
import com.zik00.shop.service.mypage.message.MypageMessageService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mypage/messages")
public class MypageMessageController {
    private final MypageMessageService service;

    public MypageMessageController(MypageMessageService service) {
        this.service = service;
    }

    @GetMapping
    public List<MemberMessageResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/unread-count")
    public UnreadCountResponse unreadCount() {
        return new UnreadCountResponse(service.unreadCount());
    }

    @PutMapping("/{messageId}/read")
    public ResponseEntity<Void> markRead(@PathVariable long messageId) {
        service.markRead(messageId);
        return ResponseEntity.noContent().build();
    }

    public record UnreadCountResponse(long count) {
    }
}
