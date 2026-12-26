package com.mda.lesson.person_service.rest;

import com.mda.lesson.annotation.WithClient;
import com.mda.lesson.interceptor.AuthFeignInterceptor;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;


@FeignClient(
        name="token-provider-feign-client",
        contextId="tetwetwet",
        url="http://localhost:8093"

)
public interface ServiceFeignClient {


    @GetMapping("/v2/hello")
    String getHello();
}
