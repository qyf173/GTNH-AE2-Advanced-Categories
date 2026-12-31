package dev.gtnh.aecategories.core.attribute;

import dev.gtnh.aecategories.core.category.CategoryKey;
import dev.gtnh.aecategories.core.category.CategoryView;

/** One immutable, one-time property condition. */
public final class PropertyMatcher<K extends CategoryKey> {

    public enum Truth { YES, NO, UNKNOWN;
        public Truth negate() { return this == YES ? NO : this == NO ? YES : UNKNOWN; }
    }

    private final String property;
    private final Operator operator;
    private final String expected;
    private final boolean negated;

    public PropertyMatcher(String property, Operator operator, String expected, boolean negated) {
        this.property = property;
        this.operator = operator == null ? Operator.EQUALS : operator;
        this.expected = expected == null ? "" : expected;
        this.negated = negated;
    }

    public Truth test(PropertyProvider<K> provider, CategoryView<K> view) {
        String actual = provider == null || view == null ? null : provider.value(view, property);
        if (actual == null) return Truth.UNKNOWN;
        Truth result = matches(actual) ? Truth.YES : Truth.NO;
        return negated ? result.negate() : result;
    }

    private boolean matches(String actual) {
        String left = actual.toLowerCase(java.util.Locale.ROOT);
        String right = expected.toLowerCase(java.util.Locale.ROOT);
        switch (operator) {
            case CONTAINS: return left.contains(right);
            case GREATER:
            case LESS:
            case GREATER_OR_EQUAL:
            case LESS_OR_EQUAL:
                try {
                    long a = Long.parseLong(actual.trim());
                    long b = Long.parseLong(expected.trim());
                    if (operator == Operator.GREATER) return a > b;
                    if (operator == Operator.LESS) return a < b;
                    if (operator == Operator.GREATER_OR_EQUAL) return a >= b;
                    return a <= b;
                } catch (NumberFormatException ignored) {
                    return false;
                }
            case EQUALS:
            default: return left.trim().equals(right.trim());
        }
    }
}
