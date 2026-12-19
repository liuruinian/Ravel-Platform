package com.ravel.system.application.rbac.query;

import java.lang.annotation.*;

@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Repeatable(FieldMaskRules.class)
public @interface FieldMaskRule {
    String permission();

    String strategy();

    int prefix() default 0;

    int suffix() default 0;

    String replacement() default "*";
}
