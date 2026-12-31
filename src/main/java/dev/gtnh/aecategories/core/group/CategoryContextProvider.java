package dev.gtnh.aecategories.core.group;

/** Immutable session view; source is explicit and never inferred from a Grid. */
public final class CategoryContextProvider {

    public enum Source { PHYSICAL, WIRELESS, UNKNOWN }

    private final String saveContext;
    private final Source source;
    private final TerminalKey terminalKey;
    private final String groupId;

    public CategoryContextProvider(String saveContext, Source source, TerminalKey terminalKey,
            String groupId) {
        this.saveContext = saveContext == null ? "" : saveContext;
        this.source = source == null ? Source.UNKNOWN : source;
        this.terminalKey = terminalKey;
        this.groupId = groupId;
    }

    public String getSaveContext() { return saveContext; }
    public Source getSource() { return source; }
    public TerminalKey getTerminalKey() { return terminalKey; }
    public String getGroupId() { return groupId; }
}
