package dev.omatheusmesmo.demos.fourskies.contract;

import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A test of the contract that the emulator does not pass yet, although the cloud does. The build stays green while the
 * gap is there and fails when it closes, so the annotation cannot outlive the gap.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Repeatable(KnownGap.List.class)
public @interface KnownGap {

    String test();

    String reason();

    /**
     * @return the address of the report, empty while there is none
     */
    String issue() default "";

    /**
     * A race shows up in some runs only, so its test proves nothing about the pinned image and is skipped there. It runs
     * when the system property {@code floci.image} names another one.
     */
    boolean intermittent() default false;

    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @interface List {

        KnownGap[] value();
    }
}
