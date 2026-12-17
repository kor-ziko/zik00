package com.zik00.shop.service.mypage;
import com.zik00.shop.repository.*;
import com.zik00.shop.repository.payment.PaymentTransactionRepository;
import com.zik00.admin.repository.member_management.reward_point.RewardPointHistoryRepository;
import com.zik00.admin.domain.member_management.reward_point.RewardPointHistory;
import java.math.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Idempotent reward entitlement per delivered product; refunds never depend on point balance. */
@Service @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public class MemberRewardService {
 private final UserRepository users;private final PurchaseRepository purchases;private final PurchaseFulfillmentRepository fulfillments;private final PaymentTransactionRepository payments;private final MemberBenefitsService benefits;private final RewardPointHistoryRepository histories;private final JdbcTemplate jdbc;
 @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager em;
 public MemberRewardService(UserRepository users,PurchaseRepository purchases,PurchaseFulfillmentRepository fulfillments,PaymentTransactionRepository payments,MemberBenefitsService benefits,RewardPointHistoryRepository histories,JdbcTemplate jdbc){this.users=users;this.purchases=purchases;this.fulfillments=fulfillments;this.payments=payments;this.benefits=benefits;this.histories=histories;this.jdbc=jdbc;}
 private record Credit(long purchaseId,BigDecimal rate,long entitled,long unrecovered){}
 public void reconcile(long member){
  var user=users.locked(member).orElse(null);if(user==null)return;em.flush();em.refresh(user,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);var grade=benefits.forMember(member).current();
  for(var purchase:purchases.findUserPurchases(member)){
   var existing=jdbc.query("select purchase_id,rate,entitled,unrecovered from member_reward_entitlement where purchase_id=?",(rs,n)->new Credit(rs.getLong(1),rs.getBigDecimal(2),rs.getLong(3),rs.getLong(4)),purchase.getPurchaseId()).stream().findFirst().orElse(null);
   if(existing==null&&!"배송완료".equals(purchase.getOrderStatus()))continue;var fulfillment=fulfillments.findById(purchase.getPurchaseId()).orElse(null);if(fulfillment==null||!"JPY".equals(fulfillment.getPaymentCurrency()))continue;
   var payment=payments.findByOrderNumber(purchase.getOrderNumber()).orElse(null);if(payment==null||!"PAID".equals(payment.getPaymentStatus())||!"JPY".equals(payment.getCurrency())||payment.getMemberId()!=member||payment.getPaymentAmount()<purchase.getPaymentAmount())continue;
   BigDecimal rate=existing==null?grade==null?BigDecimal.ZERO:grade.pointRate():existing.rate();if(rate.signum()<0||rate.compareTo(BigDecimal.valueOf(100))>0)throw new IllegalArgumentException("적립률 설정을 확인해 주세요.");
   Long refunds=jdbc.queryForObject("select coalesce(sum(a.amount),0) from fulfillment_adjustment a join warehouse_order o on o.id=a.warehouse_order_id where o.purchase_id=? and a.kind='REFUND' and a.currency='JPY' and a.state='REFUNDED'",Long.class,purchase.getPurchaseId());long base=Math.max(0,purchase.getPaymentAmount()-(refunds==null?0:refunds));
   long target=BigDecimal.valueOf(base).multiply(rate).divide(BigDecimal.valueOf(100),0,RoundingMode.DOWN).longValueExact();long delta=target-(existing==null?0:existing.entitled());long debt=existing==null?0:existing.unrecovered();int actual=0;
   if(delta<0){actual=-(int)Math.min(user.getRewardPoint(),-delta);debt+=-delta+actual;}
   else if(delta>0){long remaining=delta;var owed=jdbc.query("select purchase_id,rate,entitled,unrecovered from member_reward_entitlement where member_id=? and unrecovered>0 order by purchase_id",(rs,n)->new Credit(rs.getLong(1),rs.getBigDecimal(2),rs.getLong(3),rs.getLong(4)),member);for(var credit:owed){long recovery=Math.min(remaining,credit.unrecovered());jdbc.update("update member_reward_entitlement set unrecovered=unrecovered-? where purchase_id=?",recovery,credit.purchaseId());if(credit.purchaseId()==purchase.getPurchaseId())debt-=recovery;remaining-=recovery;if(remaining==0)break;}actual=Math.toIntExact(remaining);}
   if(delta!=0){user.adjustRewardPoint(actual);histories.save(new RewardPointHistory(member,actual,user.getRewardPoint(),"배송완료 상품 #"+purchase.getPurchaseId()+" 적립 정산 / 권리 변경 "+delta+" / 미회수 "+debt));}
   if(existing==null)jdbc.update("insert into member_reward_entitlement(purchase_id,member_id,rate,entitled,unrecovered,updated_at) values(?,?,?,?,?,current_timestamp(6))",purchase.getPurchaseId(),member,rate,target,debt);
   else if(delta!=0)jdbc.update("update member_reward_entitlement set entitled=?,unrecovered=?,updated_at=current_timestamp(6) where purchase_id=?",target,debt,purchase.getPurchaseId());
  }
 }
}
