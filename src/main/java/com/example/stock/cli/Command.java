package com.example.stock.cli;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Command {

    /** One or two words, for example "stock in". */
    String name();

    /** Shown in help, for example "--product <id> --qty <n>". */
    String usage() default "";

    String description();
}