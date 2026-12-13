package com.zik00.admin.dto.member_management.member_message;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AdminMemberMessageRequest(
        @Positive(message = "회원을 선택해주세요.") long memberId,
        @NotBlank(message = "제목을 입력해주세요.") @Size(max = 255, message = "제목은 255자 이하여야 합니다.") String title,
        @NotBlank(message = "내용을 입력해주세요.") @Size(max = 5000, message = "내용은 5,000자 이하여야 합니다.") String content
) {
}
