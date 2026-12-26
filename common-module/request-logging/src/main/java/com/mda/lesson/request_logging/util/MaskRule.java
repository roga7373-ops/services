package com.mda.lesson.request_logging.util;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MaskRule {
    private String field;
    private MaskType type;
}
