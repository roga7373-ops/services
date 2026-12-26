package com.mda.lesson.interceptor;

import com.mda.lesson.service.TechTokenServiceFeignClientImpl;
import com.mda.lesson.util.AuthContext;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AuthFeignInterceptor implements RequestInterceptor {

    private final TechTokenServiceFeignClientImpl techTokenServiceFeignClient;

    @Override
    public void apply(RequestTemplate template) {

        String clientAlias = AuthContext.getClient();

        // 👉 если токен не нужен
        if (clientAlias == null) {
            return;
        }

        String token = techTokenServiceFeignClient.getToken(clientAlias);

        template.header("Authorization", "Bearer " + token);
    }
}
