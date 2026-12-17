package com.zik00.shop.service.integrations;
import com.zik00.shop.service.mypage.MemberRewardService;
import com.zik00.shop.domain.*;
import com.zik00.shop.domain.payment.PaymentTransaction;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import com.zik00.shop.repository.*;
import com.zik00.shop.repository.payment.PaymentTransactionRepository;
import com.zik00.admin.repository.settings_management.common.SettingEntryRepository;
import com.zik00.admin.domain.settings_management.common.SettingEntry;
import com.zik00.admin.domain.agency_management.fulfillment.FulfillmentRecords.Adjustment;
import com.zik00.admin.repository.agency_management.fulfillment.AdjustmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest(classes=com.zik00.shop.ShopApplication.class) @Transactional
class MemberRewardIntegrationTest {
 @Autowired MemberRewardService rewards;@Autowired UserRepository users;@Autowired PurchaseRepository purchases;@Autowired PurchaseFulfillmentRepository fulfillments;@Autowired PaymentTransactionRepository payments;@Autowired WarehouseOrderRepository orders;@Autowired AdjustmentRepository adjustments;@Autowired SettingEntryRepository settings;@Autowired JdbcTemplate jdbc;
 User member;
 @BeforeEach void setup(){for(var entry:settings.findByTypeOrderByDisplayOrderAscIdAsc("MEMBER_GRADE"))entry.update(entry.getType(),entry.getCode(),entry.getName(),entry.getContent(),entry.getFieldData(),entry.getDisplayOrder(),false);settings.saveAndFlush(new SettingEntry("MEMBER_GRADE","TEST-"+UUID.randomUUID(),"테스트 등급",null,"{\"minimumPurchaseAmount\":\"0\",\"pointRate\":\"10\",\"discountRate\":\"0\"}",0,true));member=users.saveAndFlush(new User("테스트",LocalDate.of(1990,1,1),"OTHER","reward-test","","reward-"+UUID.randomUUID(),0,0,"01012345678","test@example.invalid",0,LocalDate.now(),"일반회원",false));}
 Purchase product(String status,String paymentStatus){var p=purchases.saveAndFlush(new Purchase(0,member.getMemberId(),"REWARD-"+UUID.randomUUID(),"테스트 상품",1,1000,status,LocalDate.now()));fulfillments.saveAndFlush(new PurchaseFulfillment(p.getPurchaseId(),null,500,0L,null,10000L,"KRW","JPY"));payments.saveAndFlush(new PaymentTransaction(p.getOrderNumber(),member.getMemberId(),1000,"JPY",paymentStatus));return p;}
 void refund(Purchase p){var order=orders.saveAndFlush(new WarehouseOrder(member.getMemberId(),p.getPurchaseId(),"PURCHASE",p.getProductName()));var refund=new Adjustment(order.getId(),member.getMemberId(),"REFUND","RETURN","JPY",1000,"테스트 환불");refund.complete("TEST-"+UUID.randomUUID(),"TEST");adjustments.saveAndFlush(refund);}
 @Test void creditsVerifiedDeliveredProductsOnlyOnce(){product("배송완료","PAID");rewards.reconcile(member.getMemberId());assertThat(member.getRewardPoint()).isEqualTo(100);rewards.reconcile(member.getMemberId());assertThat(member.getRewardPoint()).isEqualTo(100);}
 @Test void testPaymentsAndUndeliveredOrdersNeverEarnPoints(){product("배송완료","TEST_PAID");product("국제 배송중","PAID");rewards.reconcile(member.getMemberId());assertThat(member.getRewardPoint()).isZero();}
 @Test void completedRefundReversesPreviouslyEarnedPoints(){var p=product("배송완료","PAID");rewards.reconcile(member.getMemberId());refund(p);rewards.reconcile(member.getMemberId());assertThat(member.getRewardPoint()).isZero();rewards.reconcile(member.getMemberId());assertThat(member.getRewardPoint()).isZero();}
 @Test void lowPointBalanceNeverBlocksRefundAndFutureRewardsRecoverTheDebt(){var p=product("배송완료","PAID");rewards.reconcile(member.getMemberId());member.adjustRewardPoint(-100);refund(p);rewards.reconcile(member.getMemberId());assertThat(member.getRewardPoint()).isZero();assertThat(jdbc.queryForObject("select sum(unrecovered) from member_reward_entitlement where member_id=?",Long.class,member.getMemberId())).isEqualTo(100);product("배송완료","PAID");rewards.reconcile(member.getMemberId());assertThat(member.getRewardPoint()).isZero();assertThat(jdbc.queryForObject("select sum(unrecovered) from member_reward_entitlement where member_id=?",Long.class,member.getMemberId())).isZero();}
}
