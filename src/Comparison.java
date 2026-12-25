package local.excel;

import java.util.*;

final class Comparison {
    record Key(String sheet,String section,String address,int occurrence) {}

    record View(String left,String right,int added,int removed,int modified,int affected,int total) {
        String summary(){
            if(added+removed+modified==0) return "当前范围未发现差异（未比较所有样式）";
            return "新增 "+added+"   删除 "+removed+"   修改 "+modified+"   工作表 "+affected+"/"+total;
        }
    }
    private static final String INDEX="[工作表列表]", NAMES="[名称定义]", SHEET="[工作表] ";
    private final String before,after;
    private volatile Comparison aligned;
    private final Set<String> sheets=new LinkedHashSet<>();
    private final Map<Key,String> leftRows,rightRows;
    private final Map<Key,Integer> delta=new LinkedHashMap<>();

    Comparison(String a,String b) {this(a,b,()->false);}
    private final java.util.function.BooleanSupplier cancelled;
    private void check(){
        if(cancelled.getAsBoolean()||Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
    }
    Comparison(String a,String b,java.util.function.BooleanSupplier cancelled) {
        this.cancelled=cancelled;
        this.before=a;this.after=b;
        leftRows=read(a,sheets,cancelled);
        rightRows=read(b,sheets,cancelled);
        leftRows.forEach((key,value)->{
            check(); String after=rightRows.get(key);
            if(!value.equals(after))delta.put(key,after==null?-1:0);
        });
        rightRows.keySet().forEach(key->{check(); if(!leftRows.containsKey(key))delta.put(key,1);});
    }

    List<String> sheets(){return List.copyOf(sheets);}

    static Map<Key,String> read(String text,Set<String> sheets,java.util.function.BooleanSupplier cancelled){
        Map<Key,String> map=new LinkedHashMap<>();
        String sheet="", section="";
        for(Iterator<String> it=text.lines().iterator();it.hasNext();){
            if(cancelled.getAsBoolean()||Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
            String line=it.next();
            if(line.isBlank())continue;
            if(line.startsWith(SHEET)){
                sheet=line.substring(SHEET.length());
                sheets.add(sheet);
                continue;
            }
            if(line.startsWith("[") && line.endsWith("]") && !line.contains(" | ")){
                section=line;
                continue;
            }
            String owner=sheet;
            int split=line.indexOf(" | ");
            String addr=split<0?line:line.substring(0,split);
            if(section.equals(INDEX)){
                owner=line.substring(split+3,line.lastIndexOf(" | "));
                addr=owner;
                sheets.add(owner);
            }else if(section.equals(NAMES)){
                int end=line.indexOf(" = ");
                if(end>=0)addr=line.substring(0,end);
                if(!line.startsWith("全局 | "))owner=line.substring(0,split);
            }else if(section.equals("[格式与隐藏区域]") && line.endsWith(" | 隐藏列"))addr+=":hidden";
            int n=0;
            while(map.putIfAbsent(new Key(owner,section,addr,n),line)!=null)n++;
        }
        return map;
    }

    // Group each side independently while keeping Excel's original row and section order.
    private static final class Output {
        final Map<String,Map<String,StringBuilder>> blocks=new LinkedHashMap<>();
        void append(Key key,String line){
            if(line==null)return;
            String group=key.section.equals(INDEX)||key.section.equals(NAMES)?"":key.sheet;
            blocks.computeIfAbsent(group,k->new LinkedHashMap<>())
                .computeIfAbsent(key.section,k->new StringBuilder()).append(line).append('\n');
        }
        public String toString(){
            StringBuilder s=new StringBuilder();
            blocks.forEach((sheet,sections)->{
                if(!sheet.isEmpty())s.append('\n').append(SHEET).append(sheet).append('\n');
                sections.forEach((section,lines)->s.append(section).append('\n').append(lines));
            });
            return s.toString();
        }
    }

    View view(String selected,boolean changesOnly,boolean smart){
        if(!smart)return view(selected,changesOnly);
        Comparison result=aligned;
        if(result==null){
            Alignment plan=new Alignment(before,after,cancelled);
            String a=plan.apply(before,true),b=plan.apply(after,false);
            result=a==before && b==after?this:new Comparison(a,b,cancelled);
            aligned=result;
        }
        return result.view(selected,changesOnly);
    }

    View view(String selected,boolean changesOnly){
        var left=new Output();
        var right=new Output();
        Set<String> affected=new HashSet<>();
        int add=0,del=0,mod=0;
        for(var e:delta.entrySet()){
            check(); String owner=e.getKey().sheet;
            if(selected!=null && !selected.equals(owner))continue;
            if(!owner.isEmpty())affected.add(owner);
            if(e.getValue()==1)add++;
            else if(e.getValue()==-1)del++;
            else mod++;
        }
        java.util.function.Predicate<Key> include=k->(selected==null||selected.equals(k.sheet))
            && (!changesOnly||delta.containsKey(k));
        leftRows.forEach((k,v)->{check(); if(include.test(k))left.append(k,v);});
        rightRows.forEach((k,v)->{check(); if(include.test(k))right.append(k,v);});
        return new View(left.toString(),right.toString(),add,del,mod,affected.size(),selected==null?sheets.size():1);
    }
}
