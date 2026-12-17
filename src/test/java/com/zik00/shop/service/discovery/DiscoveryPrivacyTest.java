package com.zik00.shop.service.discovery;

import com.zik00.shop.domain.User;
import com.zik00.shop.domain.search.DiscoveryProduct;
import com.zik00.shop.repository.search.*;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import com.zik00.shop.service.product.ProductDetailService;
import com.zik00.shop.service.product.pricing.LandedPriceService;
import com.zik00.shop.service.product.url.ProductUrlImportService;
import com.zik00.shop.service.security.SafeWebReader;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DiscoveryPrivacyTest {
    private final DiscoveryProductRepository products=mock(DiscoveryProductRepository.class);
    private final SearchHistoryRepository histories=mock(SearchHistoryRepository.class);
    private final AuthenticatedUserService auth=mock(AuthenticatedUserService.class);
    private final ManualImportGate gate=new ManualImportGate();
    private final DiscoveryService service=new DiscoveryService(products,histories,mock(ProductUrlImportService.class),
        mock(ProductDetailService.class),mock(LandedPriceService.class),auth,gate,mock(JdbcTemplate.class),new ObjectMapper(),mock(SafeWebReader.class));

    private void user(long id){var user=mock(User.class);when(user.getMemberId()).thenReturn(id);when(auth.getCurrentUser()).thenReturn(user);}
    @Test void privateProductsCannotBeReadByAnotherMember() {
        user(2);when(products.findById("MANUAL-private")).thenReturn(Optional.of(new DiscoveryProduct("MANUAL-private",1L,"KR","Shop","{}",true,null)));
        var exception=assertThrows(ResponseStatusException.class,()->service.detail("MANUAL-private"));
        assertEquals(404,exception.getStatusCode().value());
    }
    @Test void historyDeletionChecksOwnership() {
        user(2);when(histories.findByIdAndOwnerId(5,2)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class,()->service.deleteHistory(5L));
        verify(histories,never()).delete(any());
    }
    @Test void directManualSubmissionWithoutFailedImportIsRejected() {
        user(1);assertThrows(IllegalArgumentException.class,()->service.manual(new DiscoveryService.Manual("forged","Bag",1000,1,"",List.of("data:image/png;base64,AA==")),new MockHttpSession()));
        verify(products,never()).save(any());
    }
    @Test void malformedManualImageDoesNotConsumePermit() {
        user(1);var session=new MockHttpSession();String token=gate.grant(session,"https://www.musinsa.com/products/0");
        assertThrows(IllegalArgumentException.class,()->service.manual(new DiscoveryService.Manual(token,"Bag",1000,1,"",List.of("data:image/svg+xml;base64,AA==")),session));
        assertNotNull(gate.require(session,token));verify(products,never()).save(any());
    }
    @Test void unverifiedNamesAndImagesNeverProveProductIdentity() {
        var a=new com.zik00.shop.dto.product.ProductDetailResponse("a","https://www.qoo10.jp/","Bag","bag",1000,null,"same.jpg",List.of("same.jpg"),"brand","same description","JPY",0,true,null,null,0,List.of(),List.of(),List.of());
        var b=new com.zik00.shop.dto.product.ProductDetailResponse("b","https://www.musinsa.com/","Bag","bag",10000,null,"same.jpg",List.of("same.jpg"),"brand","same description","KRW",0,true,null,null,0,List.of(),List.of(),List.of());
        assertFalse(DiscoveryService.sameIdentity(a,b));
    }
}
