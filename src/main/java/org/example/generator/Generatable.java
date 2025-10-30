package org.example.generator;

import java.lang.annotation.*;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Generatable {
    Class<?>[] implementations() default {};
    int maxDepth() default 0;
}
