package com.zik00.shop.controller.mypage;
import com.zik00.shop.service.mypage.MemberBenefitsService;
import org.springframework.web.bind.annotation.*;
@RestController
public class MembershipController {
 private final MemberBenefitsService benefits;
 public MembershipController(MemberBenefitsService benefits){this.benefits=benefits;}
 @GetMapping("/api/mypage/membership") public Object membership(){return benefits.mine();}
}
