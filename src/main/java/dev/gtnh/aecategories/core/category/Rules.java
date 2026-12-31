package dev.gtnh.aecategories.core.category;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Factory and standard nodes for the category rule expression tree. */
public final class Rules {

    private Rules() {
    }

    public static RuleNode and(RuleNode... children) {
        return new All(Arrays.asList(children));
    }

    public static RuleNode or(RuleNode... children) {
        return new Any(Arrays.asList(children));
    }

    public static RuleNode not(RuleNode child) {
        return new Not(child);
    }

    public static RuleNode registryExact(String value) {
        return new Leaf(LeafType.REGISTRY_EXACT, value, 0, null);
    }

    public static RuleNode registryContains(String value) {
        return new Leaf(LeafType.REGISTRY_CONTAINS, value, 0, null);
    }

    public static RuleNode displayContains(String value) {
        return new Leaf(LeafType.DISPLAY_CONTAINS, value, 0, null);
    }

    public static RuleNode modId(String value) {
        return new Leaf(LeafType.MOD_ID, value, 0, null);
    }

    public static RuleNode metadata(int value) {
        return new Leaf(LeafType.METADATA, null, value, null);
    }

    public static RuleNode oreDictionary(String value) {
        return new Leaf(LeafType.ORE_DICTIONARY, value, 0, null);
    }

    public static RuleNode nbtExact(String fingerprint) {
        return new Leaf(LeafType.NBT_EXACT, fingerprint, 0, null);
    }

    public static RuleNode nbtField(String path, String value) {
        Map<String, String> fields = new LinkedHashMap<String, String>();
        fields.put(path, value);
        return new Leaf(LeafType.NBT_FIELD, null, 0, fields);
    }

    public enum LeafType {
        REGISTRY_EXACT,
        REGISTRY_CONTAINS,
        DISPLAY_CONTAINS,
        MOD_ID,
        METADATA,
        ORE_DICTIONARY,
        NBT_EXACT,
        NBT_FIELD
    }

    public static final class All implements RuleNode {
        private final List<RuleNode> children;

        public All(List<RuleNode> children) {
            this.children = Collections.unmodifiableList(new ArrayList<RuleNode>(children));
        }

        public List<RuleNode> getChildren() {
            return children;
        }

        @Override
        public boolean matches(ItemView item) {
            for (RuleNode child : children) {
                if (!child.matches(item)) {
                    return false;
                }
            }
            return true;
        }
    }

    public static final class Any implements RuleNode {
        private final List<RuleNode> children;

        public Any(List<RuleNode> children) {
            this.children = Collections.unmodifiableList(new ArrayList<RuleNode>(children));
        }

        public List<RuleNode> getChildren() {
            return children;
        }

        @Override
        public boolean matches(ItemView item) {
            for (RuleNode child : children) {
                if (child.matches(item)) {
                    return true;
                }
            }
            return false;
        }
    }

    public static final class Not implements RuleNode {
        private final RuleNode child;

        public Not(RuleNode child) {
            this.child = child;
        }

        public RuleNode getChild() {
            return child;
        }

        @Override
        public boolean matches(ItemView item) {
            return !child.matches(item);
        }
    }

    public static final class Leaf implements RuleNode {
        private final LeafType type;
        private final String text;
        private final int number;
        private final Map<String, String> fields;

        public Leaf(LeafType type, String text, int number, Map<String, String> fields) {
            if (type == null) {
                throw new IllegalArgumentException("type must not be null");
            }
            this.type = type;
            this.text = text == null ? "" : text;
            this.number = number;
            this.fields = fields == null
                    ? Collections.<String, String>emptyMap()
                    : Collections.unmodifiableMap(new LinkedHashMap<String, String>(fields));
        }

        public LeafType getType() {
            return type;
        }

        public String getText() {
            return text;
        }

        public int getNumber() {
            return number;
        }

        public Map<String, String> getFields() {
            return fields;
        }

        @Override
        public boolean matches(ItemView item) {
            switch (type) {
                case REGISTRY_EXACT:
                    return item.getRegistryName().equalsIgnoreCase(text);
                case REGISTRY_CONTAINS:
                    return containsIgnoreCase(item.getRegistryName(), text);
                case DISPLAY_CONTAINS:
                    return containsIgnoreCase(item.getDisplayName(), text);
                case MOD_ID:
                    return item.getModId().equalsIgnoreCase(text);
                case METADATA:
                    return item.getMetadata() == number;
                case ORE_DICTIONARY:
                    for (String ore : item.getOreDictionary()) {
                        if (ore.equalsIgnoreCase(text)) {
                            return true;
                        }
                    }
                    return false;
                case NBT_EXACT:
                    return item.getNbtFingerprint().equals(text);
                case NBT_FIELD:
                    for (Map.Entry<String, String> entry : fields.entrySet()) {
                        if (!textEquals(item.getNbtFields().get(entry.getKey()), entry.getValue())) {
                            return false;
                        }
                    }
                    return true;
                default:
                    return false;
            }
        }

        private static boolean containsIgnoreCase(String haystack, String needle) {
            if (needle.isEmpty()) {
                return true;
            }
            return haystack.toLowerCase(Locale.ROOT).contains(needle.toLowerCase(Locale.ROOT));
        }

        private static boolean textEquals(String left, String right) {
            return left != null && left.equals(right);
        }
    }
}
