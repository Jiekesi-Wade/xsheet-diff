package local.excel;

import java.nio.file.*;
class AlignmentTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    static String book(String lines){return "[工作表] Test\n[单元格]\n"+lines;}
    public static void main(String[] args)throws Exception{
        String a=book("A1 | head\nA2 | one\nA3 | two\nA4 | three\nB3 | old\n");
        String b=book("A1 | head\nA2 | new\nA3 | one\nA4 | two\nA5 | three\nB4 | edited\n");
        var comparison=new Comparison(a,b);
        var row=comparison.view(null,true,true);
        check(row.modified()==1 && row.right().contains("插入行 2") && row.left().contains("B3 → B4 | old"));
        check(new Comparison(b,a).view(null,true,true).left().contains("删除行 2"));
        check(comparison.view(null,true,false).left().contains("B3 | old"));
        String dup=book("A1 | x\nA2 | x\nA3 | x\nA4 | x\n");
        check(!new Comparison(dup,dup.replace("A1","A5")).view(null,true,true).left().contains("智能"));
        String col=book("A1 | head\nB1 | one\nC1 | two\nD1 | three\n");
        String less=book("A1 | head\nC1 | one\nD1 | two\nE1 | three\n");
        check(new Comparison(less,col).view(null,true,true).left().contains("删除列 B"));
        check(!new Comparison(col,less.replace("E1","F1")).view(null,true,true).right().contains("智能"));
        if(args.length<2)return;
        String path=args[1];
        var p=new ProcessBuilder("git","-C",args[0],"show","HEAD:"+path).start();
        byte[] data=p.getInputStream().readAllBytes();
        check(p.waitFor()==0);
        var job=new ParseJob(new Settings());
        var current=Files.readAllBytes(Path.of(args[0],path));
        Path left,right;
        Comparison real;
        try(var temp=new NativeSnapshots()){
            left=temp.save(0,"xlsx",data);
            right=temp.save(1,"xlsx",current);
            check(!Files.isSameFile(left,right));
            check(java.util.Arrays.equals(data,Files.readAllBytes(left)));
            check(java.util.Arrays.equals(current,Files.readAllBytes(right)));
            check(!Files.isWritable(left)&&!Files.isWritable(right));
            var oldText=job.parse(Files.readAllBytes(left),false);
            var newText=job.parse(Files.readAllBytes(right),false);
            check(oldText.contains("D3 | 类别")&&!oldText.contains("D3 | 插入一列"));
            check(newText.contains("D3 | 插入一列")&&!newText.contains("C13 | 审批"));
            real=new Comparison(oldText,newText);
        }
        check(!Files.exists(left)&&!Files.exists(right));
        System.out.println("PASS: independent snapshots, bytes, read-only, D3/C13, cleanup");
        var smart=real.view(null,true,true);
        System.out.println("strict "+real.view(null,true).summary());
        System.out.println("smart "+smart.summary());
        System.out.println(smart.left()+"\n---\n"+smart.right());
        check(smart.right().contains("插入列 D") && smart.right().contains("D3 | 插入一列"));
        check(smart.left().contains("C13 | 审批") && smart.right().contains("AK4 | =SUM(F4:AJ4)"));
        check(smart.left().contains("G3 → H3 | 3日") && smart.right().contains("G3 → H3 | 3日*"));
        check(!smart.left().contains("1日") && smart.affected()==1 && smart.total()==3);
        check(smart.equals(real.view(null,true,true)));
    }
}
