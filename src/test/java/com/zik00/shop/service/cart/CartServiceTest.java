package com.zik00.shop.service.cart;

import com.zik00.shop.domain.User;
import com.zik00.shop.domain.cart.CartItem;
import com.zik00.shop.dto.cart.CartCreateRequest;
import com.zik00.shop.repository.cart.CartRepository;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CartServiceTest {
    @Test void japaneseReferenceProductsCannotBePurchasedEvenWhenClientClaimsKrw(){
        var auth=mock(AuthenticatedUserService.class);var repository=mock(CartRepository.class);
        var discovery=mock(com.zik00.shop.service.discovery.DiscoveryService.class);
        var catalog=mock(com.zik00.shop.service.product.ProductDetailService.class);
        var detail=new com.zik00.shop.dto.product.ProductDetailResponse("URL-jp","https://www.qoo10.jp/g/123","比較用商品","bag",5000L,null,"https://example.test/bag.jpg",java.util.List.of("https://example.test/bag.jpg"),"Brand","","JPY",0,true,null,null,0,java.util.List.of(),java.util.List.of(),java.util.List.of());
        when(discovery.detail("URL-jp")).thenReturn(detail);
        var service=new CartService(auth,repository,new ObjectMapper());service.configureCatalog(discovery,catalog);
        var error=org.junit.jupiter.api.Assertions.assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.add(new CartCreateRequest("URL-jp","한국 상품이라고 위조",null,null,1,"KRW",null,Map.of(),1)));
        assertThat(error.getStatusCode().value()).isEqualTo(400);
        org.mockito.Mockito.verify(repository,org.mockito.Mockito.never()).save(org.mockito.ArgumentMatchers.any());
    }
    @Test void ignoresClientPriceAndRejectsInvalidOptions() {
        var user=mock(User.class);when(user.getMemberId()).thenReturn(11L);
        var auth=mock(AuthenticatedUserService.class);when(auth.getCurrentUser()).thenReturn(user);
        var repository=mock(CartRepository.class);
        when(repository.save(org.mockito.ArgumentMatchers.any())).thenAnswer(invocation->{CartItem item=invocation.getArgument(0);org.springframework.test.util.ReflectionTestUtils.setField(item,"id",33L);return item;});
        var catalog=mock(com.zik00.shop.service.product.ProductDetailService.class);
        var discovery=mock(com.zik00.shop.service.discovery.DiscoveryService.class);
        var detail=new com.zik00.shop.dto.product.ProductDetailResponse("URL-test","https://www.musinsa.com/products/1","Bag","bag",50000L,null,"bag.jpg",java.util.List.of("bag.jpg"),"Brand","","KRW",3000,true,null,null,0,
            java.util.List.of(new com.zik00.shop.dto.product.ProductOptionResponse("color",java.util.List.of("white"))),java.util.List.of(),java.util.List.of());
        when(discovery.detail("URL-test")).thenReturn(detail);
        var service=new CartService(auth,repository,new ObjectMapper());service.configureCatalog(discovery,catalog);
        var result=service.add(new CartCreateRequest("URL-test","tampered",null,null,1,"JPY",null,Map.of("color","white"),1));
        assertThat(result.unitPrice()).isEqualTo(50000L);assertThat(result.currency()).isEqualTo("KRW");assertThat(result.productName()).isEqualTo("Bag");
        org.junit.jupiter.api.Assertions.assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.add(new CartCreateRequest("URL-test","Bag",null,null,1,"KRW",null,Map.of("color","invalid"),1)));
    }
    @Test
    void addsQuantityWhenSameProductAndOptionsAlreadyExist() {
        User user = mock(User.class);
        when(user.getMemberId()).thenReturn(11L);
        AuthenticatedUserService authenticatedUserService = mock(AuthenticatedUserService.class);
        when(authenticatedUserService.getCurrentUser()).thenReturn(user);

        CartItem existing = mock(CartItem.class);
        when(existing.getId()).thenReturn(9L);
        when(existing.getProductId()).thenReturn("shoe-1");
        when(existing.getProductName()).thenReturn("운동화");
        when(existing.getUnitPrice()).thenReturn(56000L);
        when(existing.getCurrency()).thenReturn("KRW");
        when(existing.getOptionData()).thenReturn("{\"사이즈\":\"250\"}");
        when(existing.getQuantity()).thenReturn(3);

        CartRepository repository = mock(CartRepository.class);
        when(repository.findByUserIdAndProductIdAndOptionKey(org.mockito.ArgumentMatchers.eq(11L),
                org.mockito.ArgumentMatchers.eq("shoe-1"), anyString())).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        CartCreateRequest request = new CartCreateRequest("shoe-1", "운동화", "브랜드", "/shoe.webp",
                56000L, "KRW", null, Map.of("사이즈", "250"), 2);
        var result = new CartService(authenticatedUserService, repository, new ObjectMapper()).add(request);

        verify(existing).addQuantity(2);
        assertThat(result.id()).isEqualTo(9L);
    }
}
