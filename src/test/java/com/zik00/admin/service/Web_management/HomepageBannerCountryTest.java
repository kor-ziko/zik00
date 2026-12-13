package com.zik00.admin.service.Web_management;

import com.zik00.admin.domain.Web_management.HomepageContent;
import com.zik00.admin.dto.Web_management.HomepageContentRequest;
import com.zik00.admin.repository.Web_management.HomepageContentRepository;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class HomepageBannerCountryTest {
    @Test
    void countryIsSavedAndCanBeCleared() {
        HomepageContentRepository repository = mock(HomepageContentRepository.class);
        when(repository.save(any())).thenAnswer(call -> {
            HomepageContent item = call.getArgument(0);
            var field = HomepageContent.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(item, 1L);
            return item;
        });
        HomepageContentService service = new HomepageContentService(repository);
        assertEquals("JP", service.create("MAIN_BANNER", request("JP")).targetCountry());
        assertNull(service.create("MAIN_BANNER", request(null)).targetCountry());
        assertNull(service.create("OTHER_BANNER", request("JP")).targetCountry());
        assertEquals("KR", service.create("OTHER_BANNER", request("KR")).targetCountry());
        assertDoesNotThrow(() -> service.create("OTHER_BANNER", new HomepageContentRequest(
                "Text banner", null, null, null, "https://client.zikmarket.com/", null,
                null, 1, true, null, null, null)));
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            assertFalse(factory.getValidator().validate(request("INVALID")).isEmpty());
            assertTrue(factory.getValidator().validate(request(null)).isEmpty());
        }
    }

    private HomepageContentRequest request(String country) {
        return new HomepageContentRequest("Banner", null, null, "/image.png", "https://client.zikmarket.com/", null,
                null, 1, true, null, null, country);
    }
}
