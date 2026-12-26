package com.mda.lesson.request_logging.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mda.lesson.request_logging.util.MaskRule;
import com.mda.lesson.request_logging.util.MaskType;
import jakarta.annotation.PostConstruct;
import lombok.Generated;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;


@ConfigurationProperties(prefix = "logging.action")
@Getter
@Setter
public class LoggingProperties {

    private Boolean enabled = true;
    private Mask mask = new Mask();
    private DynamicDescription dynamicDescription = new DynamicDescription();
    private Integer order = 100;
    private String requestPrefix = ">>";
    private String responsePrefix = "<<";
    private String rulesJson;

    @PostConstruct
    public void init() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        List<MaskRule> rules = mapper.readValue(rulesJson,
                new TypeReference<List<MaskRule>>() {});
        for (int i = 0; i < rules.size(); i++) {
            MaskRule rule = rules.get(i);
            if (this.mask.getRules() != null
                    &&!this.mask.getRules().isEmpty()
                    && this.mask.getRules().contains(rule) ) {
                rules.remove(rule);
            }
        }
        this.mask.setRules(rules);
    }

    @Setter
    @Getter
    public static class Mask {
        private Boolean maskEnabled = true;
        private List<MaskRule> rules = new ArrayList<>();
        private Boolean isLogBody = true;

        public MaskType getMaskType(String fieldName) {
            if (fieldName == null || rules == null) {
                return null;
            }
            return rules.stream()
                    .filter(r -> r.getField() != null && r.getField().equalsIgnoreCase(fieldName))
                    .map(MaskRule::getType)
                    .findFirst()
                    .orElse(null);
        }
    }

    @Getter
    @Setter
    public static class DynamicDescription {

        private List<ActionRule> rules = new ArrayList<>();


        @Getter
        @Setter
        public static class ActionRule {
            private String method;
            private String pathPattern;
            private String description;
        }

        @Generated
        public List<ActionRule> getRules() {
            return rules;
        }

        @Generated
        public void setRules(List<ActionRule> rules) {
            this.rules = rules;
        }
    }

}
