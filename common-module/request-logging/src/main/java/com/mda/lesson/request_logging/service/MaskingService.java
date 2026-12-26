package com.mda.lesson.request_logging.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.mda.lesson.request_logging.config.LoggingProperties;
import com.mda.lesson.request_logging.util.MaskType;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MaskingService {

    private final LoggingProperties loggingProperties;
    private final ObjectMapper mapper;

    public String maskJson(String json) {
        if (json == null || json.isBlank() || !loggingProperties.getMask().getMaskEnabled()) {
            return json;
        }

        try {
            JsonNode root = mapper.readTree(json);
            maskNode(root);
            return mapper.writeValueAsString(root);
        } catch (Exception e) {
            return json;
        }
    }

    public String maskHeaders(String name, String value) {
        if (name == null || !loggingProperties.getMask().getMaskEnabled()) {
            return value;
        }
        MaskType type = loggingProperties.getMask().getMaskType(name);
        if (type == null) {
            return value;
        }

        return applyMask(value, type);
    }

    public String maskHeadersUsesCache(String name, String value) {
        if (name == null || !loggingProperties.getMask().getMaskEnabled()) {
            return value;
        }
        MaskType type = loggingProperties.getMask().getMaskType(name);
        if (type == null) {
            return value;
        }

        return applyMask(value, type);
    }

    private void maskNode(JsonNode node) {
        if (node.isObject()) {
            ObjectNode obj = (ObjectNode) node;
            obj.fieldNames().forEachRemaining(field -> {
                JsonNode value = obj.get(field);
                MaskType type = loggingProperties.getMask().getMaskType(field);

                if (type == MaskType.FULL) {
                    obj.put(field, "***");
                    return;
                }

                if (type != null && value != null && value.isTextual()) {
                    obj.put(field, applyMask(value.asText(), type));
                } else if (value != null) {
                    maskNode(value);
                }
            });
        } else if (node.isArray()) {
            node.forEach(this::maskNode);
        }
    }

    private String applyMask(String value, MaskType type) {
        if (value == null) {
            return null;
        }
        return switch (type) {
            case FULL -> "****";
            case PARTIAL -> partial(value);
            case NAME -> value.replaceAll("(\\S)\\S+", "$1***");
            case PHONE -> value.replaceAll("\\d(?=\\d{2})", "*");
            case TOKEN -> "Bearer ****";
        };
    }

    private String partial(String v) {
        if (v.length() <= 4) {
            return "****";
        }
        return v.substring(0, 2) + "****" + v.substring(v.length() - 2);
    }
}
