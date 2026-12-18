package com.zik00.shop.service.discovery;

import com.zik00.shop.domain.search.*;
import com.zik00.shop.dto.product.*;
import com.zik00.shop.dto.product.pricing.LandedPriceEstimateRequest;
import com.zik00.shop.repository.search.*;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import com.zik00.shop.service.product.ProductDetailService;
import com.zik00.shop.service.product.pricing.LandedPriceService;
import com.zik00.shop.service.product.url.ProductUrlImportService;
import com.zik00.shop.service.security.SafeWebReader;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

@Service
public class DiscoveryService {
    public record Quote(long productJpy,long localShippingJpy,long agencyFeeJpy,long internationalShippingJpy,
                        Long estimatedTaxJpy,long otherFeesJpy,long totalJpy,boolean includesAllCosts,
                        java.math.BigDecimal exchangeRate,Instant calculatedAt,String note){}
    public record View(ProductDetailResponse product,String country,String mall,boolean manual,Instant checkedAt,String matchStatus,Quote quote){}
    public record Resolution(boolean success,View item,String sourceUrl,String country,String mall,String fallbackToken,String message,String failureCode){public Resolution(boolean success,View item,String sourceUrl,String country,String mall,String fallbackToken,String message){this(success,item,sourceUrl,country,mall,fallbackToken,message,null);}}
    public record Results(String query,String koreanQuery,List<View> items,String note,View reference,List<com.zik00.shop.service.integrations.LiveProductSearch.Offer> externalOffers,List<com.zik00.shop.service.integrations.LiveProductSearch.Offer> japaneseOffers,String analysisMode,com.zik00.shop.service.integrations.AiProductAnalysis.Intent analysis,String searchStatus,String japaneseSearchStatus){
      public Results(String query,String koreanQuery,List<View> items,String note,View reference){this(query,koreanQuery,items,note,reference,List.of(),List.of(),"LOCAL",null,"LOCAL","LOCAL");}
    }
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.service.integrations.AiProductAnalysis ai;
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.service.integrations.LiveProductSearch live;
    public record HistoryView(long id,String kind,String query,String productId,Instant createdAt){}
    public record Manual(@NotBlank @Size(max=36) String token,@NotBlank @Size(max=200) String name,
                         @Min(1) @Max(100000000) long price,@Min(1) @Max(10) int quantity,
                         @Size(max=500) String options,@NotNull @Size(min=1,max=3) List<@Size(max=700000) String> images){}
    private final DiscoveryProductRepository products;private final SearchHistoryRepository histories;
    private final ProductUrlImportService importer;private final ProductDetailService details;private final LandedPriceService pricing;
    private final AuthenticatedUserService auth;private final ManualImportGate gate;private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;private final SafeWebReader web;
    @org.springframework.beans.factory.annotation.Autowired(required=false) private com.zik00.shop.repository.wishlist.WishlistRepository wishlist;
    public DiscoveryService(DiscoveryProductRepository products,SearchHistoryRepository histories,ProductUrlImportService importer,
          ProductDetailService details,LandedPriceService pricing,AuthenticatedUserService auth,ManualImportGate gate,JdbcTemplate jdbc,ObjectMapper mapper,SafeWebReader web){
        this.products=products;this.histories=histories;this.importer=importer;this.details=details;this.pricing=pricing;this.auth=auth;this.gate=gate;this.jdbc=jdbc;this.mapper=mapper;this.web=web;
    }
    private Long optionalUser(){try{return auth.getCurrentUser().getMemberId();}catch(IllegalStateException ignored){return null;}}
    private long user(){Long owner=optionalUser();if(owner==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);return owner;}
    private DiscoveryProduct owned(String id){
        var product=products.findById(id).orElseGet(()->{
            if(!id.matches("URL-[a-f0-9]{20}"))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            var detail=details.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
            var region=ShopRegion.of(detail.sourceUrl());
            return products.save(new DiscoveryProduct(id,null,region.country(),region.mall(),mapper.writeValueAsString(detail),false,null));
        });
        var authentication=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();boolean admin=authentication!=null&&authentication.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMIN"));
        if(product.getOwnerId()!=null&&!product.getOwnerId().equals(optionalUser())&&!admin)throw new ResponseStatusException(HttpStatus.NOT_FOUND);return product;
    }
    public ProductDetailResponse detail(String id){return mapper.readValue(owned(id).getDetailJson(),ProductDetailResponse.class);}
    public View product(String id){return view(owned(id),"UNVERIFIED",1);}
    @Transactional public View refresh(String id,HttpSession session){var current=owned(id);if(current.isManual())throw new IllegalArgumentException("직접 입력 상품은 원본 정보를 별도로 확인해 주세요. / 手入力の商品は元の商品情報を確認してください。");limit(session);var old=mapper.readValue(current.getDetailJson(),ProductDetailResponse.class);var detail=importer.refresh(old.sourceUrl());var region=ShopRegion.of(detail.sourceUrl());if(!region.currency().equals(detail.currency()))throw new IllegalArgumentException("원본 통화가 일치하지 않습니다.");var saved=products.save(new DiscoveryProduct(id,current.getOwnerId(),region.country(),region.mall(),mapper.writeValueAsString(detail),false,null));return view(saved,"UNVERIFIED",1);}
    public View quote(String id,int quantity){if(quantity<1||quantity>10)throw new IllegalArgumentException("数量を確認してください。");return view(owned(id),"UNVERIFIED",quantity);}
    public View quote(String id,int quantity,Map<String,String> options){
        if(quantity<1||quantity>10)throw new IllegalArgumentException("数量を確認してください。");
        var entity=owned(id);var detail=mapper.readValue(entity.getDetailJson(),ProductDetailResponse.class);
        Long price=null;
        if(options!=null&&!options.isEmpty()&&detail.variants()!=null&&!detail.variants().isEmpty()){
            price=detail.variants().stream().filter(v->v.available()&&v.attributes().equals(options)).findFirst()
                .orElseThrow(()->new IllegalArgumentException("選択した商品は購入できません。")).price();
        }
        return view(entity,"UNVERIFIED",quantity,price);
    }

    @Transactional
    public Resolution resolve(String source,HttpSession session){
        if(source==null||source.length()>2000)throw new IllegalArgumentException("商品URLを確認してください。");
        var region=ShopRegion.of(source);limit(session);
        try{
            var resolution=importer.resolve(source);var detail=details.findById(resolution.productId()).orElseThrow();
            if(detail.price()<=0||detail.image()==null||detail.image().isBlank())throw new IllegalStateException();
            if(!region.currency().equals(detail.currency()))throw new IllegalStateException();
            String signature=null;
            try{String image=detail.image();if(image.startsWith("/api/product-images/proxy?url="))image=java.net.URLDecoder.decode(image.substring(image.indexOf("=")+1),java.nio.charset.StandardCharsets.UTF_8);signature=LocalImageFeatures.signature(web.read(image,1500000,"image/jpeg,image/png"));}catch(Exception ignored){}
            var saved=products.save(new DiscoveryProduct(detail.id(),null,region.country(),region.mall(),mapper.writeValueAsString(detail),false,signature));
            gate.clear(session);history("URL",source,detail.id(),null);
            return new Resolution(true,view(saved,"UNVERIFIED",1),source,region.country(),region.mall(),null,"商品情報を取得しました。");
        }catch(RuntimeException failure){
            if(failure instanceof ResponseStatusException status)throw status;
            String token=gate.grant(session,source);
            return new Resolution(false,null,source,region.country(),region.mall(),token,"商品情報を自動で読み込めませんでした。直接入力をご利用ください。",SafeWebReader.failureCode(failure));
        }
    }

    @Transactional
    public View manual(Manual input,HttpSession session){
        long owner=user();var permit=gate.require(session,input.token());var region=ShopRegion.of(permit.url());
        List<byte[]> images=new ArrayList<>();
        for(String image:input.images()){
            if(image==null||!image.matches("data:image/(?:jpeg|png);base64,[A-Za-z0-9+/=]+"))throw new IllegalArgumentException("JPG・PNG画像を追加してください。");
            try{images.add(LocalImageFeatures.thumbnail(Base64.getDecoder().decode(image.substring(image.indexOf(',')+1))));}catch(Exception invalid){throw new IllegalArgumentException("有効な商品画像を追加してください。");}
        }
        synchronized(session){
            gate.require(session,input.token());var imageUrls=new ArrayList<String>();
            for(byte[] image:images){String id=UUID.randomUUID().toString();jdbc.update("insert into discovery_image(id,owner_id,content) values(?,?,?)",id,owner,image);imageUrls.add("/api/discovery/manual-images/"+id);}
            String id="MANUAL-"+UUID.randomUUID();
            var options=input.options()==null||input.options().isBlank()?List.<ProductOptionResponse>of():List.of(new ProductOptionResponse("希望オプション",List.of(input.options().strip())));
            var detail=new ProductDetailResponse(id,permit.url(),input.name().strip(),"その他",input.price(),null,imageUrls.getFirst(),imageUrls,"","お客様の入力情報・価格は未確認",region.currency(),region.country().equals("KR")?3000:0,true,null,null,0,options,List.of(),List.of("CUSTOMER_INPUT"));
            var saved=products.save(new DiscoveryProduct(id,owner,region.country(),region.mall(),mapper.writeValueAsString(detail),true,LocalImageFeatures.signature(images.getFirst())));
            gate.clear(session);history("URL",permit.url(),id,null);return view(saved,"UNVERIFIED",input.quantity());
        }
    }
    public byte[] image(String id){
        var authentication=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        boolean admin=authentication!=null&&authentication.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMIN"));
        var images=admin?jdbc.query("select content from discovery_image where id=?",(rs,n)->rs.getBytes(1),id)
                :jdbc.query("select content from discovery_image where id=? and owner_id=?",(rs,n)->rs.getBytes(1),id,user());
        return images.stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional
    public Results search(String query,String category,Long budget,String sort,String referenceId,String signature,boolean save){
        return searchCore(query,category,budget,sort,referenceId,signature,save,null,false);
    }
    public Results searchImage(byte[] image,String query){
        byte[] thumbnail=LocalImageFeatures.thumbnail(image);String signature=LocalImageFeatures.signature(image);
        var analysis=ai==null?null:ai.analyze(query,thumbnail);
        return searchCore(query,"ALL",null,"RELEVANCE",null,signature,true,analysis,true);
    }
    private Results searchCore(String query,String category,Long budget,String sort,String referenceId,String signature,boolean save,com.zik00.shop.service.integrations.AiProductAnalysis.Analysis supplied,boolean imageSearch){
        DiscoveryProduct ref=referenceId==null||referenceId.isBlank()?null:owned(referenceId);
        if(ref!=null&&!ref.getCountry().equals("JP"))throw new IllegalArgumentException("日本の商品を比較元にしてください。");
        ProductDetailResponse refDetail=ref==null?null:mapper.readValue(ref.getDetailJson(),ProductDetailResponse.class);
        String originalQuery=query==null?"":query;String effectiveQuery=originalQuery.isBlank()&&refDetail!=null?refDetail.name().substring(0,Math.min(200,refDetail.name().length())):originalQuery;
        var analysis=supplied!=null?supplied:ai!=null&&signature==null&&!effectiveQuery.isBlank()?ai.analyze(effectiveQuery,null):null;
        String searchText=analysis!=null&&analysis.intent()!=null?analysis.intent().koreanQuery():effectiveQuery;
        boolean semanticImage=imageSearch&&analysis!=null&&analysis.intent()!=null;
        var parsed=LocalQueryParser.parse(searchText);Long limit=budget==null?analysis!=null&&analysis.intent()!=null&&analysis.intent().budgetJpy()!=null?analysis.intent().budgetJpy():parsed.budgetJpy():budget;
        if(limit!=null&&(limit<1||limit>100000000))throw new IllegalArgumentException("予算を確認してください。");

        var candidates=new ArrayList<Map.Entry<Double,View>>();
        for(var entry:products.findTop200ByCountryAndOwnerIdIsNullOrderByCheckedAtDesc("KR")){
            var detail=mapper.readValue(entry.getDetailJson(),ProductDetailResponse.class);
            String searchable=(detail.name()+" "+detail.brand()+" "+detail.category()).toLowerCase(Locale.ROOT);
            long termMatches=parsed.terms().stream().filter(term->LocalQueryParser.matches(searchable,term)).count();
            if(!parsed.terms().isEmpty()&&termMatches!=parsed.terms().size())continue;
            double score=parsed.terms().isEmpty()?1:termMatches;
            if(refDetail!=null){var referenceTerms=LocalQueryParser.parse((refDetail.name()+" "+refDetail.brand()).substring(0,Math.min(200,(refDetail.name()+" "+refDetail.brand()).length()))).terms();long referenceMatches=referenceTerms.stream().filter(term->LocalQueryParser.matches(searchable,term)).count();if(parsed.terms().isEmpty()&&referenceMatches==0)continue;score+=referenceMatches;}
            if(signature!=null&&!semanticImage){if(entry.getImageSignature()==null)continue;score=LocalImageFeatures.similarity(signature,entry.getImageSignature());if(score<0.72)continue;}
            if(score<=0)continue;
            if(category!=null&&!category.isBlank()&&!category.equals("ALL")&&!LocalQueryParser.matches(searchable,category.toLowerCase(Locale.ROOT)))continue;
            String match=refDetail!=null&&sameIdentity(refDetail,detail)?"IDENTICAL":"SIMILAR";
            View view=view(entry,match,1);if(limit!=null&&(view.quote()==null||view.quote().totalJpy()>limit))continue;
            candidates.add(Map.entry(score,view));
        }
        Comparator<Map.Entry<Double,View>> ordering=Comparator.<Map.Entry<Double,View>>comparingDouble(Map.Entry::getKey).reversed();
        if("PRICE_ASC".equals(sort))ordering=Comparator.comparingLong(e->e.getValue().quote()==null?Long.MAX_VALUE:e.getValue().quote().totalJpy());
        if("POPULAR".equals(sort)&&wishlist!=null&&!candidates.isEmpty()){
            var counts=new HashMap<String,Long>();
            for(var row:wishlist.popularity(candidates.stream().map(e->e.getValue().product().id()).toList()))counts.put((String)row[0],((Number)row[1]).longValue());
            ordering=Comparator.<Map.Entry<Double,View>>comparingLong(e->counts.getOrDefault(e.getValue().product().id(),0L)).reversed().thenComparing(ordering);
        }
        List<View> result=candidates.stream().sorted(ordering).limit(60).map(Map.Entry::getValue).toList();
        if(save)history(imageSearch||signature!=null?"IMAGE":"KEYWORD",semanticImage?analysis.intent().koreanQuery():originalQuery.isBlank()?parsed.original():originalQuery,referenceId,semanticImage?null:signature);
        String note;
        var external=live==null?null:live.search(parsed.korean().isBlank()&&refDetail!=null?refDetail.name().substring(0,Math.min(200,refDetail.name().length())):parsed.korean(),"KR");
        com.zik00.shop.service.integrations.LiveProductSearch.Found japanese=null;
        note=(analysis==null?"":analysis.notice()+" ")+"登録済み商品と外部検索を表示します。外部候補は詳細取得後に価格・オプションを確認してください。 / 저장 상품과 외부 검색 후보를 표시하며 상세 정보를 불러온 후 가격·옵션을 확인합니다."+(external!=null&&!external.status().equals("LIVE")?" 外部検索: "+external.status():"");
        return new Results(query,parsed.korean(),result,note,ref==null?null:view(ref,"REFERENCE",1),external==null?List.of():external.offers(),japanese==null?List.of():japanese.offers(),analysis==null?"LOCAL":analysis.mode(),analysis==null?null:analysis.intent(),external==null?"NOT_CONFIGURED":external.status(),japanese==null?"EMPTY_QUERY":japanese.status());
    }
    public static boolean sameIdentity(ProductDetailResponse a,ProductDetailResponse b){
        if(a.options()==null||b.options()==null||!a.options().isEmpty()||!b.options().isEmpty())return false;
        if(a.tags()==null||b.tags()==null)return false;
        var ids=a.tags().stream().filter(s->s.startsWith("GTIN:")).map(s->ProductIdentity.gtin(s.substring(5))).filter(Objects::nonNull).collect(Collectors.toSet());return b.tags().stream().filter(s->s.startsWith("GTIN:")).map(s->ProductIdentity.gtin(s.substring(5))).filter(Objects::nonNull).anyMatch(ids::contains);
    }
    private View view(DiscoveryProduct entity,String match,int quantity){
        return view(entity,match,quantity,null);
    }
    private View view(DiscoveryProduct entity,String match,int quantity,Long variantPrice){
        var product=mapper.readValue(entity.getDetailJson(),ProductDetailResponse.class);Quote quote=null;
        if(entity.getCountry().equals("KR"))try{
            var e=pricing.estimate(new LandedPriceEstimateRequest(product.name(),product.category(),variantPrice==null?product.price():variantPrice,product.currency(),quantity,product.domesticShippingFee(),product.weightGrams()));
            quote=new Quote(e.convertedProductPrice(),e.convertedLocalDistributionFee(),e.agencyFee(),e.estimatedInternationalShippingFee(),null,0,e.payableNow(),false,e.operatingExchangeRate(),Instant.now(),"概算・関税等は未確定です。入庫後の実測で追加決済または返金が発生する場合があります。");
        }catch(RuntimeException unavailable){}
        return new View(product,entity.getCountry(),entity.getMall(),entity.isManual(),entity.getCheckedAt(),match,quote);
    }
    private void history(String kind,String query,String productId,String signature){Long owner=optionalUser();if(owner!=null)histories.save(new SearchHistory(owner,kind,query==null?"":query,productId,signature));}
    public List<HistoryView> histories(){return histories.findTop100ByOwnerIdOrderByCreatedAtDesc(user()).stream().map(h->new HistoryView(h.getId(),h.getKind(),h.getQueryText(),h.getProductId(),h.getCreatedAt())).toList();}
    @Transactional public void deleteHistory(Long id){long owner=user();if(id==null)histories.deleteByOwnerId(owner);else histories.delete(histories.findByIdAndOwnerId(id,owner).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND)));}
    public Results replay(long id){var h=histories.findByIdAndOwnerId(id,user()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(h.getKind().equals("URL"))return new Results(h.getQueryText(),"",List.of(product(h.getProductId())),"保存した商品情報です。価格確認日時をご確認ください。",null);return search(h.getQueryText(),"ALL",null,"RELEVANCE",h.getProductId(),h.getImageSignature(),false);}
    public List<View> featured(){return products.findTop200ByCountryAndOwnerIdIsNullOrderByCheckedAtDesc("KR").stream().limit(12).map(p->view(p,"UNVERIFIED",1)).toList();}
    public void limit(HttpSession session){synchronized(session){String key="koreafind.resolve-limit";long[] state=(long[])session.getAttribute(key);long now=System.currentTimeMillis();if(state==null||now-state[0]>60000)state=new long[]{now,0};if(++state[1]>12)throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"しばらくしてから再度お試しください。");session.setAttribute(key,state);}}
}
