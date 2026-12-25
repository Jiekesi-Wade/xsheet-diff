package local.excel;

import java.util.*;
import java.util.function.BooleanSupplier;
import javax.swing.table.AbstractTableModel;

// All matching is relative to the immutable base. Never compare two independently shifted grids.
final class MergeRows extends AbstractTableModel {
    enum Kind {
        SAME("未变"), LEFT("仅左侧"), RIGHT("仅右侧"), BOTH("双方相同"), DIFFERENT("双方不同");
        final String label;
        Kind(String label){this.label=label;}
    }
    record Row(Comparison.Key key,String left,String base,String right,Kind kind) {
        String item(){return (key.sheet().isEmpty()?"全局":key.sheet())+"  "+key.section();}
    }
    final List<Row> rows=new ArrayList<>();
    final Set<String> sheets=new LinkedHashSet<>();
    private final int[] counts=new int[Kind.values().length];
    private final String[] titles;
    MergeRows(String[] text,String[] titles,String sheet,boolean only,boolean smart,BooleanSupplier stop){
        this.titles=titles;
        var base=Comparison.read(text[1],sheets,stop);
        var left=side(text[1],text[0],smart,stop);
        var right=side(text[1],text[2],smart,stop);
        var keys=new LinkedHashSet<>(base.keySet());
        keys.addAll(left.keySet());
        keys.addAll(right.keySet());
        // Keep added cells beside neighbouring base cells, even when only the right side has them.
        Map<String,Map<String,List<Comparison.Key>>> groups=new LinkedHashMap<>();
        for(var key:keys){
            if(stop.getAsBoolean())throw new java.util.concurrent.CancellationException();
            groups.computeIfAbsent(key.sheet(),k->new LinkedHashMap<>())
                .computeIfAbsent(key.section(),k->new ArrayList<>()).add(key);
        }
        keys.clear();
        for(var sections:groups.values())sections.forEach((section,items)->{
            if(section.equals("[单元格]"))items.sort(Comparator.comparingLong(k->position(k.address())));
            keys.addAll(items);
        });
        for(var key:keys){
            if(stop.getAsBoolean())throw new java.util.concurrent.CancellationException();
            if(sheet!=null&&!sheet.equals(key.sheet()))continue;
            var l=left.get(key);
            var b=base.get(key);
            var r=right.get(key);
            boolean lc=!Objects.equals(l,b),rc=!Objects.equals(r,b);
            Kind kind=!lc&&!rc?Kind.SAME:!lc?Kind.RIGHT:!rc?Kind.LEFT:
                Objects.equals(l,r)?Kind.BOTH:Kind.DIFFERENT;
            counts[kind.ordinal()]++;
            if(!only||kind!=Kind.SAME)rows.add(new Row(key,l,b,r,kind));
        }
    }
    private static long position(String address){
        int i=address.startsWith("+")?1:0;
        long col=0,row=0;
        while(i<address.length()&&Character.isLetter(address.charAt(i)))col=col*26+address.charAt(i++)-64;
        while(i<address.length())row=row*10+address.charAt(i++)-48;
        return row*32768+col;
    }
    private Map<Comparison.Key,String> side(String base,String side,boolean smart,BooleanSupplier stop){
        var map=Comparison.read(side,sheets,stop);
        if(!smart)return map;
        var plan=new Alignment(base,side,stop);
        var result=new LinkedHashMap<Comparison.Key,String>();
        for(var e:map.entrySet()){
            if(stop.getAsBoolean())throw new java.util.concurrent.CancellationException();
            var k=e.getKey();
            if(k.section().equals("[单元格]")){
                String addr=plan.baseAddress(k.sheet(),k.address());
                k=new Comparison.Key(k.sheet(),k.section(),addr,k.occurrence());
            }
            if(result.put(k,e.getValue())!=null)return map;
        }
        return result;
    }
    String summary(){
        var result=new StringJoiner("     ");
        for(Kind k:Kind.values())if(k!=Kind.SAME)result.add(k.label+" "+counts[k.ordinal()]);
        return result.toString();
    }
    public int getRowCount(){return rows.size();}
    public int getColumnCount(){return 5;}
    public String getColumnName(int i){return i==0?"变化":i==1?"工作表 / 项目":titles[i-2];}
    public String getValueAt(int i,int c){
        Row row=rows.get(i);
        return switch(c){
            case 0->row.kind.label;
            case 1->row.item();
            case 2->row.left;
            case 3->row.base;
            case 4->row.right;
            default->throw new IndexOutOfBoundsException();
        };
    }
}
