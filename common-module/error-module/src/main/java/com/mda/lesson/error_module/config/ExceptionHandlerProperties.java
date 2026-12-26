package com.mda.lesson.error_module.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Setter
@Getter
@ConfigurationProperties(prefix = "exception.handler")
public class ExceptionHandlerProperties {

    // Геттеры и сеттеры
    private boolean enabled = true;
    private String defaultMessage = "Произошла ошибка";

}
