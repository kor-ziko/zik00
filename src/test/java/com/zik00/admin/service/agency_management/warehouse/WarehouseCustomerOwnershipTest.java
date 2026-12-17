package com.zik00.admin.service.agency_management.warehouse;
import com.zik00.shop.domain.User;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import com.zik00.shop.repository.*;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import com.zik00.shop.service.mypage.WarehouseOrderService;
import com.zik00.shop.dto.mypage.WarehouseReferenceRequest;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
class WarehouseCustomerOwnershipTest {
 @Test void anotherMembersOrderCannotBeReadForEditingOrModified(){
  var orders=mock(WarehouseOrderRepository.class);var purchases=mock(PurchaseRepository.class);var auth=mock(AuthenticatedUserService.class);var user=mock(User.class);when(user.getMemberId()).thenReturn(11L);when(auth.getCurrentUser()).thenReturn(user);
  var other=new WarehouseOrder(22L,null,"DELIVERY","타인 주문");other.references("ORIGINAL","");when(orders.findById(5L)).thenReturn(Optional.of(other));var service=new WarehouseOrderService(orders,purchases,auth);
  assertThatThrownBy(()->service.update(5,new WarehouseReferenceRequest("CHANGED",""))).isInstanceOf(org.springframework.web.server.ResponseStatusException.class).satisfies(e->assertThat(((org.springframework.web.server.ResponseStatusException)e).getStatusCode().value()).isEqualTo(404));assertThat(other.getLocalTrackingNumber()).isEqualTo("ORIGINAL");
 }
}
