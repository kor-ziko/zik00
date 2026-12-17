package com.zik00.admin.controller.agency_management.fulfillment;
import com.zik00.admin.controller.agency_management.shipping.ShippingInvoiceController;
import com.zik00.admin.controller.agency_management.order_products.OrderProductController;
import com.zik00.shop.controller.mypage.FulfillmentCustomerController;
import com.zik00.shop.controller.mypage.ShippingInvoiceCustomerController;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import java.util.Map;
@RestControllerAdvice(assignableTypes={FulfillmentWorkflowController.class,ShippingInvoiceController.class,OrderProductController.class,FulfillmentCustomerController.class,ShippingInvoiceCustomerController.class,LogisticsOperationsController.class,com.zik00.shop.controller.mypage.LogisticsCustomerController.class})
public class FulfillmentExceptionHandler {
    @ExceptionHandler(IllegalArgumentException.class) public ResponseEntity<?> invalid(IllegalArgumentException error){return ResponseEntity.badRequest().body(Map.of("message",error.getMessage()==null?"입력값과 처리 단계를 확인해 주세요.":error.getMessage()));}
    @ExceptionHandler({org.springframework.orm.ObjectOptimisticLockingFailureException.class,org.springframework.dao.DataIntegrityViolationException.class}) public ResponseEntity<?> conflict(Exception ignored){return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message","다른 작업자가 처리했거나 중복된 기록입니다. 새로 조회해 주세요."));}
}
