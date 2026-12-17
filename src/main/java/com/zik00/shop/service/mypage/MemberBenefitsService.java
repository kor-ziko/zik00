package com.zik00.shop.service.mypage;
import com.zik00.admin.service.settings_management.common.SettingEntryService;
import com.zik00.shop.repository.*;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import java.math.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;

@Service @Transactional(readOnly=true)
public class MemberBenefitsService {
 @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.repository.payment.PaymentTransactionRepository payments;
 public record Grade(String code,String name,long minimumJpy,BigDecimal pointRate,BigDecimal agencyDiscountRate){}
 public record Membership(boolean configured,Grade current,Grade next,long completedPurchaseJpy,long remainingJpy,int progressPercent,String currency,String basis,long pendingPointRecovery){}
 private final SettingEntryService settings;private final PurchaseRepository purchases;private final PurchaseFulfillmentRepository fulfillments;private final AuthenticatedUserService auth;private final JdbcTemplate jdbc;
 public MemberBenefitsService(SettingEntryService settings,PurchaseRepository purchases,PurchaseFulfillmentRepository fulfillments,AuthenticatedUserService auth,JdbcTemplate jdbc){this.settings=settings;this.purchases=purchases;this.fulfillments=fulfillments;this.auth=auth;this.jdbc=jdbc;}
 public Membership mine(){return forMember(auth.getCurrentUser().getMemberId());}
 public Membership forMember(long member){
  var grades=new ArrayList<Grade>();for(var entry:settings.findAll("MEMBER_GRADE")){if(!entry.active())continue;try{var f=entry.fields();long minimum=new BigDecimal(f.get("minimumPurchaseAmount")).longValueExact();var points=new BigDecimal(f.get("pointRate"));var discount=new BigDecimal(f.get("discountRate"));if(minimum<0||points.signum()<0||points.compareTo(BigDecimal.valueOf(100))>0||discount.signum()<0||discount.compareTo(BigDecimal.valueOf(100))>0)continue;grades.add(new Grade(entry.code(),entry.name(),minimum,points,discount));}catch(RuntimeException invalid){}}
  grades.sort(Comparator.comparingLong(Grade::minimumJpy));long amount=0;
  for(var p:purchases.findUserPurchases(member)){
   if(!"배송완료".equals(p.getOrderStatus()))continue;var f=fulfillments.findById(p.getPurchaseId()).orElse(null);if(f==null||!"JPY".equals(f.getPaymentCurrency()))continue;
   if(payments!=null){var paid=payments.findByOrderNumber(p.getOrderNumber()).orElse(null);if(paid==null||!"PAID".equals(paid.getPaymentStatus())||!"JPY".equals(paid.getCurrency())||paid.getMemberId()!=member||paid.getPaymentAmount()<p.getPaymentAmount())continue;}
   Long refunds=jdbc.queryForObject("select coalesce(sum(a.amount),0) from fulfillment_adjustment a join warehouse_order o on o.id=a.warehouse_order_id where o.purchase_id=? and a.kind='REFUND' and a.currency='JPY' and a.state='REFUNDED'",Long.class,p.getPurchaseId());amount=Math.addExact(amount,Math.max(0,p.getPaymentAmount()-(refunds==null?0:refunds)));
  }
  Grade current=null,next=null;for(var grade:grades){if(grade.minimumJpy()<=amount)current=grade;else{next=grade;break;}}long remaining=next==null?0:next.minimumJpy()-amount;int progress=next==null?100:(int)Math.min(100,BigDecimal.valueOf(amount).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(Math.max(1,next.minimumJpy())),0,RoundingMode.DOWN).longValue());
  return new Membership(!grades.isEmpty(),current,next,amount,remaining,grades.isEmpty()?0:progress,"JPY","배송완료 상품의 확인된 JPY 결제액에서 완료된 환불을 차감 / 配送完了商品のJPY決済額から確認済み返金を控除",Optional.ofNullable(jdbc.queryForObject("select coalesce(sum(unrecovered),0) from member_reward_entitlement where member_id=?",Long.class,member)).orElse(0L));
 }
 public long discountedAgencyFee(long original){try{var grade=mine().current();if(grade==null)return original;return BigDecimal.valueOf(original).multiply(BigDecimal.valueOf(100).subtract(grade.agencyDiscountRate())).divide(BigDecimal.valueOf(100),0,RoundingMode.CEILING).longValueExact();}catch(IllegalStateException unauthenticated){return original;}}
}
