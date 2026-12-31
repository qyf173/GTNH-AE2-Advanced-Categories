package dev.gtnh.aecategories.core.attribute;

import java.util.*;
import dev.gtnh.aecategories.core.category.ItemView;

/** Three-valued, snapshot-only query; UNKNOWN is never promoted by negation. */
public final class AttributeQuery {
    public enum Truth { YES, NO, UNKNOWN;
        public Truth not() { return this == YES ? NO : this == NO ? YES : UNKNOWN; }
    }
    public interface Node { Truth evaluate(Record record); }
    public static final class Record {
        public final ItemView view;
        public final Map<String,String> values;
        public Record(ItemView view, Map<String,String> values) {
            this.view = view; this.values = Collections.unmodifiableMap(new LinkedHashMap<String,String>(values));
        }
    }
    public static Node condition(final String key, final String op, final String value, final boolean inverse) {
        return r -> {
            Truth t = test(r,key,op,value); return inverse ? t.not() : t;
        };
    }
    private static Truth test(Record r,String key,String op,String value) {
        String actual = r.values.get(key);
        if (key.equals("ore")) return r.view.getOreDictionary().contains(value) ? Truth.YES : Truth.NO;
        if (key.startsWith("nbt:")) actual = r.view.getNbtFields().get(key.substring(4));
        if (actual == null) return Truth.UNKNOWN;
        boolean yes;
        if (op.equals("contains")) yes = normalizeText(actual).contains(normalizeText(value));
        else if (op.equals("=")) yes = normalizeText(actual).equals(normalizeText(value));
        else {
            try {
                long a = Long.parseLong(actual), b = Long.parseLong(value);
                switch(op) { case ">": yes=a>b; break; case "<": yes=a<b; break; case ">=": yes=a>=b; break; case "<=": yes=a<=b; break;
                    default: return Truth.UNKNOWN; }
            } catch (NumberFormatException e) { return Truth.UNKNOWN; }
        }
        return yes ? Truth.YES : Truth.NO;
    }
    /**
     * Equality remains equality (not substring matching), but ignores colour
     * codes, surrounding whitespace, repeated spaces and ASCII case. This keeps
     * "=" distinct from "contains" while making display names practical.
     */
    private static String normalizeText(String value) {
        if (value == null) {
            return "";
        }
        String stripped = value.replaceAll("(?i)\u00a7[0-9a-fk-or]", "");
        stripped = stripped.trim().replaceAll("\\s+", " ");
        return stripped.toLowerCase(Locale.ROOT);
    }
    public static Node group(final boolean all, final boolean inverse, List<Node> nodes) {
        final List<Node> copy = new ArrayList<Node>(nodes);
        return r -> {
            if(copy.isEmpty()) return Truth.UNKNOWN;
            boolean unknown=false;
            for(Node n:copy) { Truth t=n.evaluate(r); if(t==Truth.UNKNOWN) unknown=true;
                else if(all && t==Truth.NO) return inverse ? Truth.YES : Truth.NO;
                else if(!all && t==Truth.YES) return inverse ? Truth.NO : Truth.YES;
            }
            Truth t=unknown?Truth.UNKNOWN:all?Truth.YES:Truth.NO; return inverse?t.not():t;
        };
    }
    /** Cached truth masks for reusable conditions; query results are detached from membership. */
    public static final class Index {
        private final List<Record> records;
        private final Map<String,BitSet[]> cache = new LinkedHashMap<String,BitSet[]>(32,0.75f,true) {
            protected boolean removeEldestEntry(Map.Entry<String,BitSet[]> e) {return size()>128;}
        };
        public Index(List<Record> records){this.records=Collections.unmodifiableList(new ArrayList<Record>(records));}
        public List<Record> records(){return records;}
        public BitSet[] masks(String key,String op,String value) {
            String id=key.length()+":"+key+op.length()+":"+op+value;
            BitSet[] m=cache.get(id);
            if(m==null){m=new BitSet[]{new BitSet(),new BitSet()}; for(int i=0;i<records.size();i++){Truth t=test(records.get(i),key,op,value); if(t==Truth.YES)m[0].set(i);else if(t==Truth.NO)m[1].set(i);}cache.put(id,m);}
            return new BitSet[]{(BitSet)m[0].clone(),(BitSet)m[1].clone()};
        }
        public BitSet[] combine(List<BitSet[]> masks,boolean all,boolean inverse){
            BitSet y=new BitSet(), n=new BitSet(); if(masks.isEmpty())return new BitSet[]{y,n};
            if(all)y.set(0,records.size());else n.set(0,records.size());
            for(BitSet[] m:masks){if(all){y.and(m[0]);n.or(m[1]);}else{y.or(m[0]);n.and(m[1]);}}
            return inverse?new BitSet[]{n,y}:new BitSet[]{y,n};
        }
    }
}
