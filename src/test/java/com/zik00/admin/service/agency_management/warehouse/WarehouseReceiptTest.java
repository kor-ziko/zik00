package com.zik00.admin.service.agency_management.warehouse;
import com.zik00.admin.domain.agency_management.warehouse.WarehouseReceipt;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class WarehouseReceiptTest{
 final Instant arrival=Instant.parse("2026-11-20T14:59:00Z");
 WarehouseReceipt receipt(){return new WarehouseReceipt("상품","123-456","ORDER-1","",2,arrival,arrival);}
 @Test void countsWarehouseCalendarDaysFromZero(){var r=receipt();assertThat(r.storageDays(arrival)).isZero();assertThat(r.storageDays(Instant.parse("2026-11-20T15:00:00Z"))).isEqualTo(1);}
 @Test void matchingAndUnmatchingPreserveOriginalArrival(){var r=receipt();r.match(10);r.unmatch();r.match(20);assertThat(r.getReceivedAt()).isEqualTo(arrival);assertThat(r.storageDays(Instant.parse("2026-11-23T14:59:00Z"))).isEqualTo(3);}
 @Test void dispatchFreezesCountAndPreventsRematching(){var r=receipt();r.match(10);r.dispatch(Instant.parse("2026-11-21T15:00:00Z"));assertThat(r.storageDays(Instant.parse("2027-01-01T00:00:00Z"))).isEqualTo(2);assertThatThrownBy(()->r.unmatch()).isInstanceOf(IllegalArgumentException.class);assertThatThrownBy(()->r.match(20)).isInstanceOf(IllegalArgumentException.class);}
 @Test void cannotDispatchUnknownOrFutureArrival(){assertThatThrownBy(()->receipt().dispatch(arrival)).isInstanceOf(IllegalArgumentException.class);assertThatThrownBy(()->new WarehouseReceipt("상품","","","",1,arrival.plusSeconds(1),arrival)).isInstanceOf(IllegalArgumentException.class);var r=receipt();r.match(10);assertThatThrownBy(()->r.dispatch(arrival.minusSeconds(1))).isInstanceOf(IllegalArgumentException.class);}
 @Test void countsSeparateParcelsIndividually(){var a=receipt();var b=new WarehouseReceipt("상품","","","",1,arrival.plusSeconds(86400),arrival.plusSeconds(86400));a.match(10);b.match(10);Instant now=arrival.plusSeconds(86400*3);assertThat(a.storageDays(now)).isEqualTo(3);assertThat(b.storageDays(now)).isEqualTo(2);}
 @Test void matchesTrackingIgnoringSpacingAndHyphens(){assertThat(WarehouseOrder.key("ab-12 34–56")).isEqualTo("AB123456");}

 @org.junit.jupiter.api.Test void correctingUnknownParcelNeverRestartsItsStoragePeriod(){
  var arrived=java.time.Instant.parse("2026-11-01T03:00:00Z");var now=java.time.Instant.parse("2026-11-05T03:00:00Z");
  var receipt=new com.zik00.admin.domain.agency_management.warehouse.WarehouseReceipt("미확인 상품","","","선반 A",1,arrived,now);
  receipt.updateDetails("확인한 신발","TRACK-123","ORDER-456","선반 B",2);receipt.match(12);
  org.assertj.core.api.Assertions.assertThat(receipt.getReceivedAt()).isEqualTo(arrived);org.assertj.core.api.Assertions.assertThat(receipt.storageDays(now)).isEqualTo(4);org.assertj.core.api.Assertions.assertThat(receipt.getProductName()).isEqualTo("확인한 신발");
  receipt.dispatch(now);org.assertj.core.api.Assertions.assertThatThrownBy(()->receipt.updateDetails("변경","","","",1)).isInstanceOf(IllegalArgumentException.class);org.assertj.core.api.Assertions.assertThat(receipt.storageDays(now.plusSeconds(86400))).isEqualTo(4);
 }
}
