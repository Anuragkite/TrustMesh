package com.trustmesh.common.idgen;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import org.hibernate.annotations.ValueGenerationType;

@ValueGenerationType(generatedBy = TmCodeGenerator.class)
@Retention(RUNTIME)
@Target({FIELD, METHOD})
public @interface TmCode {
    String prefix() default TmCodeFormat.PREFIX;
    int digits() default TmCodeFormat.DIGITS;
    int maxAttempts() default 10;
}