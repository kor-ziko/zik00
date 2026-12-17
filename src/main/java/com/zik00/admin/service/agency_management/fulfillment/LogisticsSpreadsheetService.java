package com.zik00.admin.service.agency_management.fulfillment;

import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.zik00.admin.service.agency_management.warehouse.WarehouseService;
import com.zik00.admin.dto.agency_management.warehouse.WarehouseDtos.References;
import com.zik00.shop.domain.warehouse.WarehouseOrder;

@Service
public class LogisticsSpreadsheetService {
    public static final List<String> LABELS=List.of("parcel_id","parcel_version","label_version","carrier","tracking_number");
    public static final List<String> REFERENCES=List.of("warehouse_order_id","order_version","carrier","external_order_number","local_tracking_number");
    public record Row(int row,List<String> values,String error){}
    public record Preview(String kind,int rows,List<Row> items,boolean valid,boolean applied){}
    private final LogisticsOperationsService operations;private final WarehouseService warehouse;
    @org.springframework.beans.factory.annotation.Autowired private FulfillmentWorkflowService workflow;
    public LogisticsSpreadsheetService(LogisticsOperationsService operations,WarehouseService warehouse){this.operations=operations;this.warehouse=warehouse;}
    public List<String> header(String kind){return switch(kind){case "labels"->LABELS;case "references"->REFERENCES;default->throw new IllegalArgumentException("양식을 선택하세요.");};}
    public byte[] template(String kind){return LogisticsXlsx.write(List.of(header(kind)));}
    private long number(String value){try{if(!value.matches("[0-9]{1,18}"))throw new Exception();return Long.parseLong(value);}catch(Exception bad){throw new IllegalArgumentException("번호·버전은 지수 표기 없는 정수로 입력하세요.");}}
    @Transactional
    public Preview importFile(String kind,byte[] bytes,boolean apply){
        var rows=LogisticsXlsx.read(bytes);if(rows.isEmpty()||!rows.getFirst().equals(header(kind)))throw new IllegalArgumentException("열 이름·순서가 기본 양식과 다릅니다. 양식을 다시 내려받으세요.");
        var result=new ArrayList<Row>();var ids=new HashSet<Long>();var tracking=new HashSet<String>();
        for(int i=1;i<rows.size();i++){
            var values=new ArrayList<>(rows.get(i));if(values.stream().allMatch(String::isBlank))continue;while(values.size()<5)values.add("");String error="";
            try{
                if(values.size()!=5)throw new IllegalArgumentException("5개 열을 모두 입력하세요. 마지막 열이 빈 경우에도 양식을 유지하세요.");
                long id=number(values.get(0));if(id<1||!ids.add(id))throw new IllegalArgumentException("번호가 중복되었거나 유효하지 않습니다.");number(values.get(1));
                if("labels".equals(kind)){
                    number(values.get(2));if(values.get(3).isBlank()||values.get(3).length()>100||values.get(4).isBlank()||values.get(4).length()>100)throw new IllegalArgumentException("택배사·송장을 100자 이내로 입력하세요.");
                    if(!tracking.add(WarehouseOrder.key(values.get(4))))throw new IllegalArgumentException("파일 안에 중복 송장이 있습니다.");
                    // Verify parcel and optimistic versions again during the all-or-nothing apply phase.
                    var parcel=operationsParcel(id);if(!"PACKING".equals(parcel.getState())||parcel.getVersion()!=number(values.get(1)))throw new IllegalArgumentException("출고 전 포장 번호·버전을 확인하세요.");
                    var current=operations.labels().stream().filter(l->l.parcelId()==id).findFirst().orElse(null);
                    if((current==null?0:current.version())!=number(values.get(2)))throw new IllegalArgumentException("송장 버전이 변경되었습니다.");
                    if(operations.labels().stream().anyMatch(l->l.parcelId()!=id&&WarehouseOrder.key(l.trackingNumber()).equals(WarehouseOrder.key(values.get(4)))))throw new IllegalArgumentException("이미 등록된 송장입니다.");
                }else{
                    var order=warehouse.findOrder(id);if(order.getVersion()!=number(values.get(1)))throw new IllegalArgumentException("주문서 버전이 변경되었습니다.");
                    workflow.requireReceiptEditable(id);
                    var validation=new WarehouseOrder(order.getMemberId(),order.getPurchaseId(),order.getServiceType(),order.getProductName());validation.references(values.get(4),values.get(3),values.get(2));
                    if("DELIVERY".equals(order.getServiceType())&&values.get(4).isBlank())throw new IllegalArgumentException("배송대행 트래킹넘버가 필요합니다.");
                    if(!warehouse.trackingEditable(order))throw new IllegalArgumentException("포장·출고된 주문은 수정할 수 없습니다.");
                }
            }catch(RuntimeException invalid){error=invalid.getMessage()==null?"입력 값을 확인하세요.":invalid.getMessage();}
            result.add(new Row(i+1,List.copyOf(values),error));
        }
        if(result.isEmpty())throw new IllegalArgumentException("등록할 데이터가 없습니다.");boolean valid=result.stream().allMatch(r->r.error().isBlank());
        if(apply){
            if(!valid)throw new IllegalArgumentException("오류 행이 있습니다. 미리보기를 확인하세요. 어떤 행도 저장하지 않았습니다.");
            for(var row:result){var v=row.values();long id=number(v.get(0));
                if("labels".equals(kind))operations.label(new LogisticsOperationsService.LabelInput(id,number(v.get(1)),number(v.get(2)),v.get(3),v.get(4)));
                else warehouse.references(id,new References(v.get(4),v.get(3),number(v.get(1)),v.get(2)));
            }
        }
        return new Preview(kind,result.size(),result,valid,apply);
    }
    @org.springframework.beans.factory.annotation.Autowired private com.zik00.admin.repository.agency_management.fulfillment.ParcelRepository parcels;
    private com.zik00.admin.domain.agency_management.fulfillment.FulfillmentRecords.Parcel operationsParcel(long id){return parcels.findById(id).orElseThrow(()->new IllegalArgumentException("포장 번호를 확인하세요."));}
    @Transactional(readOnly=true) public byte[] export(String kind,String query,String state){
        var rows=new ArrayList<List<String>>();
        if("labels".equals(kind)){
            rows.add(LABELS);var labels=operations.labels();for(var p:parcels.findTop200ByOrderByIdDesc()){
                var l=labels.stream().filter(v->v.parcelId()==p.getId()).findFirst().orElse(null);
                rows.add(List.of(p.getId().toString(),Long.toString(p.getVersion()),l==null?"0":Long.toString(l.version()),l==null?"":l.carrier(),l==null?"":l.trackingNumber()));
            }
        }else if("references".equals(kind)){
            rows.add(REFERENCES);for(var o:warehouse.orders(query,"ALL")){var order=o.order();rows.add(List.of(order.getId().toString(),Long.toString(order.getVersion()),Objects.toString(order.getCarrier(),""),Objects.toString(order.getExternalOrderNumber(),""),Objects.toString(order.getLocalTrackingNumber(),"")));}
        }else if("orders".equals(kind)){
            rows.add(List.of("warehouse_order_id","order_number","product","expected","received","outstanding","excess","stage","days","delayed"));
            var page=operations.board(query,state,false,0,100,null);int total=page.total();if(total>10000)throw new IllegalArgumentException("검색 조건을 줄여 10,000건 이하로 내려받으세요.");
            for(int index=0;index*100<total;index++)for(var o:(index==0?page:operations.board(query,state,false,index,100,null)).items())rows.add(List.of(Long.toString(o.id()),Objects.toString(o.orderNumber(),""),o.productName(),Objects.toString(o.expected(),"미확인"),Long.toString(o.received()),Long.toString(o.outstanding()),Long.toString(o.excess()),o.stage(),Long.toString(o.days()),Boolean.toString(o.delayed())));
        }else throw new IllegalArgumentException("내려받기 종류를 확인하세요.");
        return LogisticsXlsx.write(rows);
    }
}
