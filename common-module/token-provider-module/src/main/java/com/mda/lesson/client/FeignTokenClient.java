package com.mda.lesson.client;

import com.mda.lesson.dto.TechTokenRequest;
import com.mda.lesson.dto.TokenResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;

@FeignClient(
        name="test-name",
        contextId="${token.provider.urlTokenService:${internalTimeSeries.name}}",
        url="${token.provider.urlTokenService:https://www.alphavantage.co}")
public interface FeignTokenClient {
    @PostMapping(
            value = "/v1/keycloak/tech/token",
            consumes = "application/json"
    )
    TokenResponse getToken(TechTokenRequest request);
}
