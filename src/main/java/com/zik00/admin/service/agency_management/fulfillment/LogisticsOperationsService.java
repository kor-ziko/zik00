package com.zik00.admin.service.agency_management.fulfillment;

import com.zik00.admin.repository.agency_management.warehouse.*;
import com.zik00.admin.repository.agency_management.fulfillment.*;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
import com.zik00.shop.service.security.PiiEncryptionService;
import com.zik00.shop.service.discovery.LocalImageFeatures;
import jakarta.validation.constraints.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.sql.Timestamp;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public class LogisticsOperationsService {
    public record Policy(long version,@Min(0)@Max(365)int arrivalDays,@Min(0)@Max(365)int inspectionDays,@Min(0)@Max(365)int dispatchDays,@Min(0)@Max(365)int caseDays){}
    public record OrderRow(long id,long version,long memberId,Long purchaseId,String orderNumber,String productName,String purchaseState,Integer expected,long expectedVersion,long received,long checked,String receiptState,long outstanding,long excess,Instant requestedAt,Instant arrivedAt,Long parcelId,String parcelState,String stage,long days,boolean delayed){}
    public record Page<T>(List<T> items,int total,int page,int size){}
    public record Photo(long id,long receiptId,long receiptVersion,String caption,String actor,Instant createdAt){}
    public record ReceiptEvidence(long receiptId,long version,String productName,List<Photo> photos){}
    public record OpenCase(@Positive long orderId,@NotBlank @Pattern(regexp="RETURN|EXCHANGE|INCIDENT")String kind,@NotBlank @Size(max=2000)String message){}
    public record CaseAction(@Min(0)long version,@NotBlank @Size(max=2000)String note,@Positive Long feeAdjustmentId,@Positive Long refundAdjustmentId,boolean refundRequired,@Positive Long replacementOrderId,boolean confirmed){}
    public record CaseView(long id,long orderId,long memberId,String kind,String state,long version,String request,String note,Long feeAdjustmentId,Long refundAdjustmentId,boolean refundRequired,Long replacementOrderId,Instant createdAt,Instant updatedAt){}
    public record CaseEvent(long id,String state,String detail,String actor,Instant createdAt){}
    public record LabelInput(@Positive long parcelId,@Min(0)long parcelVersion,@Min(0)long version,@NotBlank @Size(max=100)String carrier,@NotBlank @Size(max=100)String trackingNumber){}
    public record Label(long parcelId,long parcelVersion,long version,String carrier,String trackingNumber,String state,Instant updatedAt){}
    public record Scan(@NotBlank @Size(max=100)String trackingNumber,@Min(0)long version,boolean confirmed){}
    public record ScanPreview(Label label,long memberId,List<Long> orderIds,String destination,boolean ready,String blockingReason){}
    private static final Set<String> TERMINAL=Set.of("REJECTED","CANCELED","COMPLETED");
    private final JdbcTemplate jdbc;private final WarehouseAdminOrderRepository orders;private final WarehouseReceiptRepository receipts;
    private final ParcelRepository parcels;private final AdjustmentRepository adjustments;private final FulfillmentWorkflowService workflow;
    private final ReceivingProgressService progress;private final PiiEncryptionService encryption;
    @org.springframework.beans.factory.annotation.Autowired private LogisticsGuard guard;
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entityManager;
    public LogisticsOperationsService(JdbcTemplate jdbc,WarehouseAdminOrderRepository orders,WarehouseReceiptRepository receipts,ParcelRepository parcels,AdjustmentRepository adjustments,FulfillmentWorkflowService workflow,ReceivingProgressService progress,PiiEncryptionService encryption){this.jdbc=jdbc;this.orders=orders;this.receipts=receipts;this.parcels=parcels;this.adjustments=adjustments;this.workflow=workflow;this.progress=progress;this.encryption=encryption;}
    private Instant at(java.sql.ResultSet r,String key)throws java.sql.SQLException{var t=r.getTimestamp(key);return t==null?null:t.toInstant();}
    private String actor(){var auth=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();return auth==null?"SYSTEM":auth.getName();}
    private WarehouseOrder locked(long id){return orders.locked(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"주문서가 없습니다."));}
    private void version(long actual,long expected){if(actual!=expected)throw new ResponseStatusException(HttpStatus.CONFLICT,"다른 작업자가 변경했습니다. 새로 조회하세요.");}
    private String clean(String s){return s==null?"":s.strip();}
    private void requireText(String s){if(s==null||s.isBlank()||s.length()>2000)throw new IllegalArgumentException("처리 내용·확인 근거를 2,000자 이내로 입력하세요.");}
    @Transactional(readOnly=true) public Policy policy(){return jdbc.queryForObject("select * from logistics_delay_policy where id=1",(r,n)->new Policy(r.getLong("version"),r.getInt("arrival_days"),r.getInt("inspection_days"),r.getInt("dispatch_days"),r.getInt("case_days")));}
    public Policy policy(Policy p){for(int days:List.of(p.arrivalDays(),p.inspectionDays(),p.dispatchDays(),p.caseDays()))if(days<0||days>365)throw new IllegalArgumentException("지연 기준은 0~365일입니다. 0은 알림 중지입니다.");if(jdbc.update("update logistics_delay_policy set version=version+1,arrival_days=?,inspection_days=?,dispatch_days=?,case_days=? where id=1 and version=?",p.arrivalDays(),p.inspectionDays(),p.dispatchDays(),p.caseDays(),p.version())!=1)throw new ResponseStatusException(HttpStatus.CONFLICT);return policy();}
    public static long days(Instant from,Instant now){return from==null?0:Math.max(0,ChronoUnit.DAYS.between(from.atZone(ZoneId.of("Asia/Seoul")).toLocalDate(),now.atZone(ZoneId.of("Asia/Seoul")).toLocalDate()));}
    @Transactional(readOnly=true) public Page<OrderRow> board(String query,String state,boolean delayed,int page,int size,Long memberId){
        if(page<0||size<1||size>100||query.length()>100)throw new IllegalArgumentException("조회 조건을 확인하세요.");
        Policy policy=policy();Instant now=Instant.now();String q="%"+query.strip()+"%";
        var rows=jdbc.query("""
            select o.*, b.order_number,b.order_status,b.quantity expected_purchase,e.quantity expected_delivery,coalesce(e.version,0) expected_version,
             coalesce(r.received,0) received,coalesce(r.checked,0) checked,r.arrived_at,r.last_arrival,r.checked_at,
             p.id parcel_id,p.state parcel_state,p.created_at packed_at,c.updated_at case_at
            from warehouse_order o left join buylist b on b.purchase_id=o.purchase_id
            left join logistics_expected_quantity e on e.warehouse_order_id=o.id
            left join (select r.warehouse_order_id,sum(r.quantity) received,min(r.received_at) arrived_at,max(r.received_at) last_arrival,max(i.checked_at) checked_at,
              sum(case when i.result='PASS' and i.receipt_version=r.version and i.checked_quantity=r.quantity then r.quantity else 0 end) checked
              from warehouse_receipt r left join fulfillment_inspection i on i.receipt_id=r.id group by r.warehouse_order_id) r on r.warehouse_order_id=o.id
            left join fulfillment_parcel_order po on po.warehouse_order_id=o.id left join fulfillment_parcel p on p.id=po.parcel_id
            left join (select warehouse_order_id,min(updated_at) updated_at from logistics_case where state not in ('REJECTED','CANCELED','COMPLETED') group by warehouse_order_id) c on c.warehouse_order_id=o.id
            where (? is null or o.member_id=?) and (o.product_name like ? or b.order_number like ? or cast(o.id as char) like ? or o.local_tracking_number like ? or o.external_order_number like ?)
            order by o.id desc
            """,(r,n)->{
            long id=r.getLong("id"),received=r.getLong("received"),checked=r.getLong("checked");Long purchase=(Long)r.getObject("purchase_id");
            Integer expected=purchase==null?(Integer)r.getObject("expected_delivery"):(Integer)r.getObject("expected_purchase");
            var tally=ReceivingProgressService.calculate(id,expected,received);String parcelState=r.getString("parcel_state"),purchaseState=r.getString("order_status");
            String stage;Instant base;int threshold;
            if(at(r,"case_at")!=null){stage="CASE_WAIT";base=at(r,"case_at");threshold=policy.caseDays();}
            else if(Set.of("SHIPPED","DELIVERED").contains(parcelState==null?"":parcelState)||Set.of("취소","반송완료","교환완료").contains(purchaseState==null?"":purchaseState)){stage="DONE";base=null;threshold=0;}
            else if("PACKING".equals(parcelState)){stage="AWAITING_DISPATCH";base=at(r,"packed_at");threshold=policy.dispatchDays();}
            else if(received==0){stage="AWAITING_ARRIVAL";base=at(r,"requested_at");threshold=policy.arrivalDays();}
            else if(!"COMPLETE".equals(tally.state())){stage="PARTIAL_INBOUND";base=at(r,"arrived_at");threshold=policy.arrivalDays();}
            else if(checked<received){stage="AWAITING_INSPECTION";base=at(r,"last_arrival");threshold=policy.inspectionDays();}
            else{stage="AWAITING_PACKING";base=at(r,"checked_at");threshold=policy.dispatchDays();}
            long elapsed=days(base,now);
            return new OrderRow(id,r.getLong("version"),r.getLong("member_id"),purchase,r.getString("order_number"),r.getString("product_name"),purchaseState,expected,r.getLong("expected_version"),received,checked,tally.state(),tally.outstanding(),tally.excess(),at(r,"requested_at"),at(r,"arrived_at"),(Long)r.getObject("parcel_id"),parcelState,stage,elapsed,threshold>0&&elapsed>=threshold);
        },memberId,memberId,q,q,q,q,q);
        var filtered=rows.stream().filter(r->("ALL".equals(state)||r.receiptState().equals(state)||r.stage().equals(state))&&(!delayed||r.delayed())).toList();
        int start=(int)Math.min((long)page*size,filtered.size());return new Page<>(filtered.subList(start,Math.min(start+size,filtered.size())),filtered.size(),page,size);
    }
    public void declare(long id,int quantity,long version,Long member){var order=locked(id);if(member!=null&&order.getMemberId()!=member)throw new ResponseStatusException(HttpStatus.NOT_FOUND);progress.declare(id,quantity,version);workflow.warehouseNote(id,"EXPECTED_QUANTITY","예정 수량 "+quantity);}
    @Transactional(readOnly=true) public List<Photo> photos(long receiptId,Long member){var receipt=receipts.findById(receiptId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(member!=null&&(receipt.getWarehouseOrderId()==null||orders.findById(receipt.getWarehouseOrderId()).orElseThrow().getMemberId()!=member))throw new ResponseStatusException(HttpStatus.NOT_FOUND);return jdbc.query("select id,receipt_id,receipt_version,caption,actor,created_at from logistics_photo where receipt_id=? order by id",(r,n)->new Photo(r.getLong(1),r.getLong(2),r.getLong(3),r.getString(4),member==null?r.getString(5):"관리자",at(r,"created_at")),receiptId);}
    @Transactional(readOnly=true) public com.zik00.admin.domain.agency_management.warehouse.WarehouseReceipt receipt(long id){return receipts.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
    public Photo photo(long receiptId,long receiptVersion,String caption,byte[] bytes){
        var snapshot=receipts.findById(receiptId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        Long orderId=snapshot.getWarehouseOrderId();
        if(orderId!=null)locked(orderId);
        var receipt=receipts.locked(receiptId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        entityManager.refresh(receipt);
        if(!java.util.Objects.equals(orderId,receipt.getWarehouseOrderId()))throw new ResponseStatusException(HttpStatus.CONFLICT,"입고 연결이 변경되었습니다. 다시 조회하세요.");
        version(receipt.getVersion(),receiptVersion);if(receipt.getDispatchedAt()!=null)throw new IllegalArgumentException("출고 후 검수 사진은 추가할 수 없습니다.");
        if(caption.length()>200||jdbc.queryForObject("select count(*) from logistics_photo where receipt_id=?",Integer.class,receiptId)>=10)throw new IllegalArgumentException("사진은 입고 건당 최대 10장, 설명은 200자입니다.");
        byte[] jpg=LocalImageFeatures.thumbnail(bytes);String encrypted=encryption.encrypt(Base64.getEncoder().encodeToString(jpg));
        var key=new org.springframework.jdbc.support.GeneratedKeyHolder();jdbc.update(connection->{var statement=connection.prepareStatement("insert into logistics_photo(receipt_id,receipt_version,content_cipher,caption,actor,created_at) values(?,?,?,?,?,?)",java.sql.Statement.RETURN_GENERATED_KEYS);statement.setLong(1,receiptId);statement.setLong(2,receiptVersion);statement.setString(3,encrypted);statement.setString(4,caption);statement.setString(5,actor());statement.setTimestamp(6,Timestamp.from(Instant.now()));return statement;},key);
        if(receipt.getWarehouseOrderId()!=null)workflow.warehouseNote(receipt.getWarehouseOrderId(),"INSPECTION_PHOTO","입고 #"+receiptId+" 사진 #"+key.getKey());
        return photos(receiptId,null).stream().filter(p->p.id()==key.getKey().longValue()).findFirst().orElseThrow();
    }
    @Transactional(readOnly=true) public byte[] image(long id,Long member){var receipt=jdbc.query("select receipt_id from logistics_photo where id=?",(r,n)->r.getLong(1),id).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));photos(receipt,member);String cipher=jdbc.queryForObject("select content_cipher from logistics_photo where id=?",String.class,id);return Base64.getDecoder().decode(encryption.decrypt(cipher));}
    @Transactional(readOnly=true) public List<ReceiptEvidence> evidence(long orderId,long member){var order=orders.findById(orderId).filter(o->o.getMemberId()==member).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));return receipts.findByWarehouseOrderIdIn(List.of(order.getId())).stream().map(r->new ReceiptEvidence(r.getId(),r.getVersion(),r.getProductName(),photos(r.getId(),member))).toList();}
    private CaseView caseRow(java.sql.ResultSet r,int n)throws java.sql.SQLException{return new CaseView(r.getLong("id"),r.getLong("warehouse_order_id"),r.getLong("member_id"),r.getString("kind"),r.getString("state"),r.getLong("version"),encryption.decrypt(r.getString("request_cipher")),encryption.decrypt(r.getString("note_cipher")),(Long)r.getObject("fee_adjustment_id"),(Long)r.getObject("refund_adjustment_id"),r.getBoolean("refund_required"),(Long)r.getObject("replacement_order_id"),at(r,"created_at"),at(r,"updated_at"));}
    @Transactional(readOnly=true) public List<CaseView> cases(Long member){return jdbc.query("select * from logistics_case where (? is null or member_id=?) order by id desc",this::caseRow,member,member);}
    @Transactional(readOnly=true) public List<CaseEvent> caseEvents(long id,Long member){var c=findCase(id,false);if(member!=null&&c.memberId()!=member)throw new ResponseStatusException(HttpStatus.NOT_FOUND);return jdbc.query("select * from logistics_case_event where case_id=? order by id",(r,n)->new CaseEvent(r.getLong("id"),r.getString("state"),encryption.decrypt(r.getString("detail_cipher")),member==null?r.getString("actor"):"담당자",at(r,"created_at")),id);}
    private CaseView findCase(long id,boolean lock){return jdbc.query("select * from logistics_case where id=?"+(lock?" for update":""),this::caseRow,id).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
    private void caseEvent(long id,String state,String note){jdbc.update("insert into logistics_case_event(case_id,state,detail_cipher,actor,created_at) values(?,?,?,?,?)",id,state,encryption.encrypt(note),actor(),Timestamp.from(Instant.now()));}
    public CaseView open(OpenCase input,Long member){
        requireText(input.message());if(!Set.of("RETURN","EXCHANGE","INCIDENT").contains(input.kind()))throw new IllegalArgumentException("접수 유형을 확인하세요.");
        var order=locked(input.orderId());if(member!=null&&member!=order.getMemberId())throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if(jdbc.queryForObject("select count(*) from logistics_case where warehouse_order_id=? and (state not in ('REJECTED','CANCELED','COMPLETED') or (state='COMPLETED' and kind in ('RETURN','EXCHANGE')))",Integer.class,order.getId())>0)throw new IllegalArgumentException("기존 처리 건을 확인하세요. 중복 접수할 수 없습니다.");
        Instant now=Instant.now();var key=new org.springframework.jdbc.support.GeneratedKeyHolder();jdbc.update(connection->{var s=connection.prepareStatement("insert into logistics_case(warehouse_order_id,member_id,kind,state,request_cipher,note_cipher,refund_required,created_at,updated_at) values(?,?,?,'REQUESTED',?,?,true,?,?)",java.sql.Statement.RETURN_GENERATED_KEYS);s.setLong(1,order.getId());s.setLong(2,order.getMemberId());s.setString(3,input.kind());s.setString(4,encryption.encrypt(input.message()));s.setString(5,encryption.encrypt("접수 완료"));s.setTimestamp(6,Timestamp.from(now));s.setTimestamp(7,Timestamp.from(now));return s;},key);
        long id=key.getKey().longValue();caseEvent(id,"REQUESTED",input.message());workflow.warehouseNote(order.getId(),"CASE_OPEN",input.kind()+" #"+id);return findCase(id,false);
    }
    private void adjustment(Long id,long orderId,String kind,String requiredState){if(id==null)throw new IllegalArgumentException("연결할 정산 번호가 필요합니다.");var a=adjustments.findById(id).filter(v->v.getWarehouseOrderId()==orderId&&kind.equals(v.getKind())&&"RETURN".equals(v.getReason())).orElseThrow(()->new IllegalArgumentException("같은 주문의 반송 사유 정산만 연결할 수 있습니다."));if(requiredState!=null&&!requiredState.equals(a.getState()))throw new IllegalArgumentException("반송비 결제 또는 환불 완료를 먼저 확인하세요.");if("CANCELED".equals(a.getState()))throw new IllegalArgumentException("취소된 정산은 연결할 수 없습니다.");}
    public CaseView transition(long id,String action,CaseAction input,Long member){
        var before=findCase(id,false);var order=locked(before.orderId());var c=findCase(id,true);version(c.version(),input.version());requireText(input.note());
        if(member!=null&&(member!=c.memberId()||!"cancel".equals(action)))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if(!input.confirmed()||TERMINAL.contains(c.state()))throw new IllegalArgumentException("처리 확인과 현재 상태를 확인하세요.");
        String state;Long fee=c.feeAdjustmentId(),refund=c.refundAdjustmentId(),replacement=c.replacementOrderId();boolean refundRequired=c.refundRequired();
        switch(action){
            case "revise"->{if("REQUESTED".equals(c.state()))throw new IllegalArgumentException("접수 대기 건은 승인 단계에서 비용을 연결하세요.");fee=input.feeAdjustmentId();refund=input.refundAdjustmentId();refundRequired=input.refundRequired();if(fee!=null)adjustment(fee,order.getId(),"CHARGE",null);if(refund!=null)adjustment(refund,order.getId(),"REFUND",null);state=c.state();}
            case "cancel"->{if(!"REQUESTED".equals(c.state()))throw new IllegalArgumentException("승인 전 요청만 취소할 수 있습니다.");state="CANCELED";}
            case "reject"->{if(!"REQUESTED".equals(c.state()))throw new IllegalArgumentException("접수 대기 건만 반려할 수 있습니다.");state="REJECTED";}
            case "approve"->{if(!"REQUESTED".equals(c.state()))throw new IllegalArgumentException("이미 승인한 요청입니다.");fee=input.feeAdjustmentId();refund=input.refundAdjustmentId();refundRequired=input.refundRequired();if(fee!=null)adjustment(fee,order.getId(),"CHARGE",null);if(refund!=null)adjustment(refund,order.getId(),"REFUND",null);state="APPROVED";}
            case "return"->{if(!"APPROVED".equals(c.state())||"INCIDENT".equals(c.kind()))throw new IllegalArgumentException("승인한 반송·교환만 반송할 수 있습니다.");if(fee!=null)adjustment(fee,order.getId(),"CHARGE","PAID");state="RETURNING";}
            case "returned"->{if(!"RETURNING".equals(c.state()))throw new IllegalArgumentException("반송 진행 중인 건을 확인하세요.");state="EXCHANGE".equals(c.kind())?"WAITING_REPLACEMENT":"RETURNED";}
            case "complete"->{
                if("INCIDENT".equals(c.kind())){if(!"APPROVED".equals(c.state()))throw new IllegalArgumentException("승인 후 사고 처리를 완료하세요.");}
                else if("RETURN".equals(c.kind())){if(!"RETURNED".equals(c.state()))throw new IllegalArgumentException("반송 도착 확인이 필요합니다.");}
                else{if(!"WAITING_REPLACEMENT".equals(c.state())||input.replacementOrderId()==null||input.replacementOrderId()==order.getId())throw new IllegalArgumentException("교환품의 새 주문서를 선택하세요.");var other=locked(input.replacementOrderId());if(other.getMemberId()!=order.getMemberId())throw new IllegalArgumentException("다른 회원의 교환품은 연결할 수 없습니다.");workflow.requireInspected(other.getId());replacement=other.getId();}
                if(fee!=null)adjustment(fee,order.getId(),"CHARGE","PAID");
                if(refundRequired){refund=input.refundAdjustmentId()==null?refund:input.refundAdjustmentId();adjustment(refund,order.getId(),"REFUND","REFUNDED");}
                state="COMPLETED";
            }
            default->throw new IllegalArgumentException("지원하지 않는 처리입니다.");
        }
        jdbc.update("update logistics_case set state=?,version=version+1,note_cipher=?,fee_adjustment_id=?,refund_adjustment_id=?,refund_required=?,replacement_order_id=?,updated_at=? where id=?",state,encryption.encrypt(input.note()),fee,refund,refundRequired,replacement,Timestamp.from(Instant.now()),id);
        caseEvent(id,state,input.note());workflow.warehouseNote(order.getId(),"CASE_"+state,"처리 #"+id);
        if("COMPLETED".equals(state)&&!"INCIDENT".equals(c.kind())&&order.getPurchaseId()!=null)jdbc.update("update buylist set order_status=? where purchase_id=?","RETURN".equals(c.kind())?"반송완료":"교환완료",order.getPurchaseId());
        return findCase(id,false);
    }
    @Transactional(readOnly=true) public List<Label> labels(){return jdbc.query("select l.*,p.state from logistics_dispatch_label l join fulfillment_parcel p on p.id=l.parcel_id order by l.parcel_id desc",(r,n)->new Label(r.getLong("parcel_id"),r.getLong("parcel_version"),r.getLong("version"),r.getString("carrier"),r.getString("tracking_number"),r.getString("state"),at(r,"updated_at")));}
    public Label label(LabelInput input){
        var parcel=parcels.findById(input.parcelId()).orElseThrow(()->new IllegalArgumentException("포장 번호를 확인하세요."));parcel.getOrderIds().stream().sorted().forEach(this::locked);
        entityManager.refresh(parcel);
        version(parcel.getVersion(),input.parcelVersion());if(!"PACKING".equals(parcel.getState()))throw new IllegalArgumentException("출고 전 포장에만 송장을 등록할 수 있습니다.");
        String carrier=clean(input.carrier()),number=clean(input.trackingNumber());if(carrier.isEmpty()||carrier.length()>100||number.isEmpty()||number.length()>100||number.chars().anyMatch(Character::isISOControl)||carrier.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("택배사·송장 번호 형식을 확인하세요.");
        String key=WarehouseOrder.key(number);if(key.isBlank())throw new IllegalArgumentException("송장 번호를 확인하세요.");
        guard.requireTrackingAvailable(parcel.getId(),number);
        if(parcels.findAll().stream().anyMatch(p->!p.getId().equals(input.parcelId())&&key.equals(WarehouseOrder.key(p.getTrackingNumber()))))throw new IllegalArgumentException("다른 포장에서 사용한 송장입니다.");
        var versions=jdbc.query("select version from logistics_dispatch_label where parcel_id=? for update",(r,n)->r.getLong(1),parcel.getId());version(versions.isEmpty()?0:versions.getFirst(),input.version());
        try{if(versions.isEmpty())jdbc.update("insert into logistics_dispatch_label values(?,?,?,?,0,?,?,?)",parcel.getId(),carrier,number,key,parcel.getVersion(),Timestamp.from(Instant.now()),actor());else jdbc.update("update logistics_dispatch_label set carrier=?,tracking_number=?,tracking_key=?,version=version+1,parcel_version=?,updated_at=?,actor=? where parcel_id=?",carrier,number,key,parcel.getVersion(),Timestamp.from(Instant.now()),actor(),parcel.getId());}catch(org.springframework.dao.DuplicateKeyException duplicate){throw new IllegalArgumentException("다른 포장에 등록한 송장입니다.");}
        for(long id:parcel.getOrderIds())workflow.warehouseNote(id,"DISPATCH_LABEL","포장 #"+parcel.getId()+" 송장 등록");
        return labels().stream().filter(l->l.parcelId()==input.parcelId()).findFirst().orElseThrow();
    }
    @Transactional(readOnly=true) public Label lookupScan(String tracking){String key=WarehouseOrder.key(tracking);return labels().stream().filter(l->WarehouseOrder.key(l.trackingNumber()).equals(key)).findFirst().orElseThrow(()->new IllegalArgumentException("등록된 출고 송장이 없습니다. 먼저 송장을 등록하세요."));}
    @Transactional(readOnly=true) public ScanPreview preview(String tracking){
        var label=lookupScan(tracking);var parcel=parcels.findById(label.parcelId()).orElseThrow();String blocked="";
        try{if(!"PACKING".equals(parcel.getState()))throw new IllegalArgumentException("이미 출고했거나 취소한 포장입니다.");version(parcel.getVersion(),label.parcelVersion());for(long id:parcel.getOrderIds()){workflow.requireInspected(id);workflow.requireSettled(id);}}
        catch(IllegalArgumentException|ResponseStatusException reason){blocked=reason instanceof ResponseStatusException?"포장 정보가 변경되었습니다. 송장을 다시 확인하세요.":reason.getMessage();}
        return new ScanPreview(label,parcel.getMemberId(),List.copyOf(parcel.getOrderIds()),parcel.getDestination(),blocked.isEmpty(),blocked);
    }
    public Label scan(Scan input){
        if(!input.confirmed())throw new IllegalArgumentException("스캔한 실물 포장·수취인을 확인하세요.");var label=lookupScan(input.trackingNumber());
        var parcel=parcels.findById(label.parcelId()).orElseThrow();parcel.getOrderIds().stream().sorted().forEach(this::locked);
        entityManager.refresh(parcel);label=lookupScan(input.trackingNumber());
        version(label.version(),input.version());if(!"PACKING".equals(parcel.getState()))throw new IllegalArgumentException("이미 출고했거나 취소한 송장입니다. 중복 스캔할 수 없습니다.");
        workflow.parcelAction(parcel.getId(),"ship",new FulfillmentWorkflowService.Action(label.parcelVersion(),label.carrier(),label.trackingNumber(),null,true));
        jdbc.update("insert into logistics_scan_event(parcel_id,tracking_number,actor,created_at) values(?,?,?,?)",parcel.getId(),label.trackingNumber(),actor(),Timestamp.from(Instant.now()));return lookupScan(input.trackingNumber());
    }
    @Transactional(readOnly=true) public List<Map<String,Object>> scanHistory(){return jdbc.queryForList("select id,parcel_id,tracking_number,actor,created_at from logistics_scan_event order by id desc limit 100");}
}
