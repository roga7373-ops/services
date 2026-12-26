package com.mda.lesson.tokenprovider.technical;

import com.mda.lesson.tokenprovider.dto.TechTokenRequest;
import com.mda.lesson.tokenprovider.dto.TokenResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(
        name = "tokenProviderFeignClient",
        contextId = "tokenProviderFeignClient",
        url = "${token.provider.url-token-service:${token.provider.urlTokenService}}",
        configuration = FeignTokenClientConfiguration.class
)
public interface FeignTokenClient {

    @PostMapping(consumes = "application/json")
    TokenResponse getToken(@RequestBody TechTokenRequest request);
}
