package com.mda.lesson.person_service.service;

import com.mda.lesson.annotation.WithClient;
import com.mda.lesson.error_module.exception.ApiException;
import com.mda.lesson.error_module.exception.ForbiddenException;
import com.mda.lesson.error_module.exception.UnauthorizedException;
import com.mda.lesson.person_service.rest.ServiceFeignClient;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ExternalApiService {

    private final ServiceFeignClient serviceFeignClient;

    @WithClient("${token.provider.clients.service-b.clientId}")
    public String res() {

        try {
            return serviceFeignClient.getHello();

        } catch (FeignException e) {
            e.printStackTrace();
            if (e.status() == 401) {
                throw new UnauthorizedException(e.getMessage());
            }
            if (e.status() == 403) {
                throw new ForbiddenException(e.getMessage());
            }
            throw new ApiException("");
        }
    }
}
