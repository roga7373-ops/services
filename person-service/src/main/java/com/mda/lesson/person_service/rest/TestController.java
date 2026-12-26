package com.mda.lesson.person_service.rest;

import com.mda.lesson.annotation.WithClient;
import com.mda.lesson.person_service.service.ExternalApiService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class TestController {

    private final ExternalApiService externalApiService;

    @GetMapping("/v2/person/hello")
    public String hello() {
        return "Hello World";
    }

    @GetMapping("/v2/hello")
    public String hello2() {
        String res;
        res = externalApiService.res();
        return res;
    }

}
