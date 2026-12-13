package com.zik00.shop.controller.mypage;
import com.zik00.admin.controller.agency_management.warehouse.WarehouseController;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import java.util.Map;
@RestControllerAdvice(assignableTypes={WarehouseOrderController.class,WarehouseController.class})
public class WarehouseExceptionHandler{
 @ExceptionHandler(IllegalArgumentException.class) public ResponseEntity<?> invalid(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("message",e.getMessage()));}
 @ExceptionHandler({OptimisticLockingFailureException.class,DataIntegrityViolationException.class}) public ResponseEntity<?> conflict(Exception e){return ResponseEntity.status(409).body(Map.of("message","다른 작업자가 먼저 변경했거나 이미 연결된 주문입니다. 새로 조회해 주세요."));}
}
