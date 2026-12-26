package com.mda.lesson.request_logging.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.experimental.UtilityClass;

@UtilityClass
public class Helpers {
    public static String cuteString(String str) {
        if (str != null && !str.isBlank() && str.length() > 500) {
            str = str.substring(0, 500) + "... was cut, big size response";
        }
        return str;
    }

    public static String prettyJson(String json, ObjectMapper objectMapper) {
        try {
            Object jsonObject = objectMapper.readValue(json, Object.class);
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(jsonObject);
        } catch (Exception e) {
            return json;
        }
    }
}
