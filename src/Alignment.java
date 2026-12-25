package local.excel;

import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.regex.*;

final class Alignment {
    static final String SHEET="[工作表] ";
    private static final Pattern ADDRESS=Pattern.compile("([A-Z]{1,3})([1-9][0-9]{0,6})");
    private static final Pattern END=Pattern.compile("([A-Z]{0,3})([0-9]{0,7})");
    private record Point(int col,int row) {}
    private static final Point DUP=new Point(0,0);

    private static int number(String letters){
        int n=0;
        for(int i=0;i<letters.length();i++) n=n*26+letters.charAt(i)-64;
        return n;
    }
    private static String letters(int n){
        String s="";
        for(;n>0;n=(n-1)/26)s=(char)('A'+(n-1)%26)+s;
        return s;
    }

    // Each axis accepts one contiguous insertion or deletion. Conflicting anchors
    // or an unknown boundary leave that axis in strict mode.
    private static final class Axis {
        int delta,stable,first=Integer.MAX_VALUE,last;
        boolean conflict;
        final Set<Integer> positions=new HashSet<>();
        void accept(int a,int b){
            if(a==b){stable=Math.max(stable,a);return;}
            if(delta!=0 && b-a!=delta)conflict=true;
            delta=b-a;
            int small=Math.min(a,b);
            first=Math.min(first,small);
            last=Math.max(last,small);
            positions.add(small);
        }
        boolean valid(){return !conflict && delta!=0 && positions.size()>=3 && stable+1==first
            && (long)positions.size()*2>=last-first+1;}
        int map(int value,boolean left){
            if(!valid()||value<first||left!=(delta>0))return value;
            return value+Math.abs(delta);
        }
        int original(int aligned,boolean left){
            if(!valid()||aligned<first||left!=(delta>0))return aligned;
            if(aligned<first+Math.abs(delta))return -1;
            return aligned-Math.abs(delta);
        }
        String describe(boolean col){
            String start=col?letters(first):""+first;
            int end=first+Math.abs(delta)-1;
            return (delta>0?"插入":"删除")+(col?"列 ":"行 ")+start+
                (end==first?"":":"+ (col?letters(end):""+end));
        }
    }
    private static final class Plan {
        final Axis cols=new Axis(),rows=new Axis();
        boolean active(){return cols.valid()||rows.valid();}
        String address(String text,boolean left){
            String[] ends=text.split(":",-1);
            if(ends.length>2)return text;
            for(int i=0;i<ends.length;i++){
                Matcher m=END.matcher(ends[i]);
                if(!m.matches()||ends[i].isEmpty())return text;
                String col=m.group(1),row=m.group(2);
                ends[i]=letters(cols.map(number(col),left))+
                    (row.isEmpty()?"":Integer.toString(rows.map(Integer.parseInt(row),left)));
            }
            String aligned=String.join(":",ends);
            String before=original(ends,true),after=original(ends,false);
            if(before==null||after==null||before.equals(after))return aligned;
            return before+" → "+after;
        }
        String original(String[] ends,boolean left){
            StringJoiner result=new StringJoiner(":");
            for(String endpoint:ends){
                Matcher m=END.matcher(endpoint);
                if(!m.matches())return null;
                int c=cols.original(number(m.group(1)),left);
                int r=m.group(2).isEmpty()?0:rows.original(Integer.parseInt(m.group(2)),left);
                if(c<0||r<0)return null;
                result.add(letters(c)+(r==0?"":Integer.toString(r)));
            }
            return result.toString();
        }
    }

    private final Map<String,Plan> plans=new HashMap<>();
    private final BooleanSupplier cancelled;
    private void check(){
        if(cancelled.getAsBoolean()||Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
    }
    Alignment(String a,String b,BooleanSupplier stop){
        cancelled=stop;
        var old=anchors(a);
        var now=anchors(b);
        old.forEach((sheet,values)->{
            var other=now.get(sheet);
            if(other==null)return;
            Plan plan=new Plan();
            values.forEach((value,p)->{
                check();
                Point q=other.get(value);
                if(p==DUP||q==null||q==DUP)return;
                plan.cols.accept(p.col,q.col);
                plan.rows.accept(p.row,q.row);
            });
            if(plan.active())plans.put(sheet,plan);
        });
    }
    private Map<String,Map<String,Point>> anchors(String text){
        Map<String,Map<String,Point>> result=new HashMap<>();
        String sheet="";
        boolean cells=false;
        for(var it=text.lines().iterator();it.hasNext();){
            check();
            String line=it.next();
            if(line.startsWith(SHEET))sheet=line.substring(SHEET.length());
            if(line.startsWith("[")){cells=line.equals("[单元格]");continue;}
            if(!cells)continue;
            int sep=line.indexOf(" | ");
            if(sep<1)continue;
            Matcher m=ADDRESS.matcher(line.substring(0,sep));
            if(!m.matches())continue;
            String data=line.substring(sep+3);
            if(data.isBlank()||data.startsWith("="))continue;
            result.computeIfAbsent(sheet,k->new HashMap<>()).merge(data,
                new Point(number(m.group(1)),Integer.parseInt(m.group(2))),(u,v)->DUP);
        }
        return result;
    }

    // Map a side cell back to base coordinates. Insertions have no base cell.
    String baseAddress(String sheet,String address){
        Plan plan=plans.get(sheet);
        if(plan==null)return address;
        Matcher m=ADDRESS.matcher(address);
        if(!m.matches())return address;
        int col=plan.cols.original(plan.cols.map(number(m.group(1)),false),true);
        int row=plan.rows.original(plan.rows.map(Integer.parseInt(m.group(2)),false),true);
        return col<0||row<0?"+"+address:letters(col)+row;
    }
    String apply(String text,boolean left){
        if(plans.isEmpty())return text;
        StringBuilder out=new StringBuilder();
        Plan plan=null;
        String section="";
        List<String> sorted=new ArrayList<>();
        for(var it=text.lines().iterator();it.hasNext();){
            check();
            String line=it.next();
            if(line.startsWith("[")||line.isBlank()){
                flush(out,sorted);
                if(line.startsWith(SHEET)){
                    plan=plans.get(line.substring(SHEET.length()));
                    out.append(line).append('\n');
                    if(plan!=null){
                        out.append("[智能匹配 · 推断，旧坐标 → 新坐标]\n");
                        if(plan.cols.valid()&&left==(plan.cols.delta<0))out.append(plan.cols.describe(true)).append('\n');
                        if(plan.rows.valid()&&left==(plan.rows.delta<0))out.append(plan.rows.describe(false)).append('\n');
                    }
                    continue;
                }
                section=line;
            }else if(plan!=null){
                int sep=line.indexOf(" | ");
                int end=sep<0?line.length():sep;
                line=plan.address(line.substring(0,end),left)+line.substring(end);
                if(section.equals("[格式与隐藏区域]")||section.equals("[合并区域]")||section.equals("[数据验证]")){
                    sorted.add(line);
                    continue;
                }
            }
            out.append(line).append('\n');
        }
        flush(out,sorted);
        return out.toString();
    }
    private static void flush(StringBuilder out,List<String> lines){
        if(lines.isEmpty())return;
        Collections.sort(lines);
        for(String line:lines)out.append(line).append('\n');
        lines.clear();
    }
}
