package dev.gtnh.aecategories.core.category;

/** Immutable-ish rule expression node. */
public interface RuleNode {

    boolean matches(ItemView item);
}
