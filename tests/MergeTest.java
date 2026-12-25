package local.excel;

import java.nio.file.*;
import java.util.*;
import com.intellij.diff.merge.*;
import javax.swing.*;

public class MergeTest {
    static void check(boolean condition){if(!condition)throw new AssertionError();}
    static final String[] titles={"Left","Base","Right"};
    static final String head="[工作表] Test\n[单元格]\n";
    static void models(){
        String base=head+"A1 | a\nB1 | b\nC1 | c\nD1 | d\nE1 | e\n";
        String left=head+"A1 | a\nB1 | new\nC1 | b\nD1 | c\nE1 | d\nF1 | e\n";
        String right=base.replace("B1 | b","B1 | edit");
        var m=new MergeRows(new String[]{left,base,right},titles,"Test",true,true,()->false);
        check(m.rows.stream().anyMatch(r->"C1 | b".equals(r.left())&&"B1 | b".equals(r.base())
            &&"B1 | edit".equals(r.right())&&r.kind()==MergeRows.Kind.DIFFERENT));
        check(m.rows.stream().anyMatch(r->r.base()==null&&r.left().contains("new")));
        var deleted=new MergeRows(new String[]{base,left,base},titles,null,false,true,()->false);
        check(deleted.rows.stream().anyMatch(r->r.left()==null&&r.base().contains("new")&&r.kind()==MergeRows.Kind.BOTH));
        check(deleted.rows.stream().anyMatch(r->"B1 | b".equals(r.left())&&"C1 | b".equals(r.base())));
        var strict=new MergeRows(new String[]{base,base,right},titles,null,true,false,()->false);
        check(strict.rows.size()==1&&strict.rows.getFirst().kind()==MergeRows.Kind.RIGHT&&!strict.isCellEditable(0,2));
        check(new MergeRows(new String[]{base,base,right},titles,"Other",true,false,()->false).rows.isEmpty());
    }
    static class Context extends MergeContext {
        MergeResult result;
        public com.intellij.openapi.project.Project getProject(){return null;}
        public boolean isFocusedInWindow(){return false;}
        public void requestFocusInWindow(){}
        public void finishMerge(MergeResult r){check(result==null);result=r;}
    }
    static void actions()throws Exception{
        SwingUtilities.invokeAndWait(()->{
            for(var result:List.of(MergeResult.LEFT,MergeResult.RIGHT,MergeResult.CANCEL)){
                var context=new Context();
                var viewer=new ExcelMergeTool.Viewer(context,List.of(new byte[]{1},new byte[]{2},new byte[]{3}),
                    List.of(titles),"xlsx",new ParseJob(new Settings()));
                check(viewer.getResolveAction(MergeResult.RESOLVED)==null);
                check(viewer.getResolveAction(result)!=null);
                if(result==MergeResult.CANCEL)viewer.getResolveAction(result).actionPerformed(null);
                else viewer.finish(result);
                viewer.finish(MergeResult.CANCEL);
                check(context.result==result);
                viewer.dispose();
            }
        });
    }
    public static void main(String[] args)throws Exception{
        models();actions();
        System.out.println("Merge models, alignment, filter, left/right/cancel callbacks passed");
    }
}
