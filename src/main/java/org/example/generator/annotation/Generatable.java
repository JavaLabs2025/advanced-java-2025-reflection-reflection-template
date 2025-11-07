package org.example.generator.annotation;

import java.lang.annotation.*;

@Target(value = ElementType.TYPE)
@Retention(value = RetentionPolicy.RUNTIME)
public @interface Generatable {
    Class<?>[] implementsFor() default {};
}
