package dev.gtnh.aecategories.core.attribute;
import java.util.*;
import dev.gtnh.aecategories.core.category.*;
public final class AttributeQuerySmokeTest {
 static void check(boolean x,String s){if(!x)throw new AssertionError(s);}
 static AttributeQuery.Record r(int id,String stack,String flag){Map<String,String> m=new HashMap<>();m.put("stack",stack);if(flag!=null)m.put("crush",flag);return new AttributeQuery.Record(new ItemView(new ItemKey("test:item",id,""),"motor","test",null,Collections.singleton("motor")),m);}
 public static void main(String[] args){
  List<AttributeQuery.Record> rs=Arrays.asList(r(1,"64","true"),r(2,"1","false"),r(3,"64",null),r(4,"16","false"));
  AttributeQuery.Index i=new AttributeQuery.Index(rs);BitSet[] f=i.masks("crush","=","true"),n=i.masks("stack",">=","16");
  check(f[0].cardinality()==1&&f[1].cardinality()==2,"known flags");check(!f[0].get(2)&&!f[1].get(2),"unknown stays unknown");
  BitSet[] not=i.combine(Collections.singletonList(f),true,true);check(not[0].cardinality()==2&&!not[0].get(2),"inverse unknown");
  BitSet[] both=i.combine(Arrays.asList(not,n),true,false);check(both[0].cardinality()==1&&both[0].get(3),"AND");
  BitSet[] either=i.combine(Arrays.asList(f,n),false,false);check(either[0].cardinality()==3,"OR");
  check(i.combine(Arrays.asList(f,n),false,true)[0].get(1),"group NOT");
  f[0].clear();check(i.masks("crush","=","true")[0].cardinality()==1,"cache isolation");
  check(i.masks("ore","=","motor")[0].cardinality()==4,"ore");
  check(i.combine(Collections.emptyList(),true,true)[0].isEmpty(),"empty inverted group");
  Map<String,String> nameValues=new HashMap<>();nameValues.put("name","电动马达 (LV)");
  AttributeQuery.Record named=new AttributeQuery.Record(new ItemView(new ItemKey("test:motor",1,""),"电动马达 (LV)","test",null,Collections.<String>emptySet()),nameValues);
  check(AttributeQuery.condition("name","=","马达",false).evaluate(named)!=AttributeQuery.Truth.YES,"equals stays exact");
  check(AttributeQuery.condition("name","contains","马达",false).evaluate(named)==AttributeQuery.Truth.YES,"contains remains substring");
  check(AttributeQuery.condition("name","=","  电动马达 (LV) ",false).evaluate(named)==AttributeQuery.Truth.YES,"equals normalizes whitespace");
  System.out.println("AttributeQuerySmokeTest PASS");
 }
}
