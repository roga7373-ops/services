package com.mda.lesson.request_logging.util;

public enum MaskType {
    FULL,       // → ****
    PARTIAL,    // → 12****34
    NAME,       // И*** И*** И***
    PHONE,      // +*******123
    TOKEN       // Bearer ****
}
