package dev.gtnh.aecategories.client.filter;

import java.lang.reflect.Field;

/** Java 8 final-instance-field replacement proof used by the repo hook. */
public final class ReflectionFinalFieldSmokeTest {

    private static void check(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) throws Exception {
        Holder holder = new Holder("native");
        Field field = Holder.class.getDeclaredField("repo");
        field.setAccessible(true);
        check("native".equals(field.get(holder)), "initial final value");
        field.set(holder, "replacement");
        check("replacement".equals(field.get(holder)), "final field replacement");
        System.out.println("ReflectionFinalFieldSmokeTest: ALL CHECKS PASSED");
        System.out.println("private final instance field replacement on Java 8: OK");
    }

    private static final class Holder {
        private final Object repo;

        Holder(Object repo) {
            this.repo = repo;
        }
    }
}
