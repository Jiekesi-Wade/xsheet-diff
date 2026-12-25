package local.excel;

import com.intellij.diff.merge.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.nio.file.*;
import java.util.List;
import java.util.concurrent.*;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;

public final class ExcelMergeTool implements MergeTool {
    @Override public boolean canShow(MergeContext context,MergeRequest request){
        if(!(request instanceof BinaryMergeRequest binary))return false;
        var options=Settings.instance().getState();
        String ext=binary.getOutputContent().getFile().getExtension();
        return options.enabled && ((options.xls&&"xls".equalsIgnoreCase(ext))
            ||(options.xlsx&&"xlsx".equalsIgnoreCase(ext))) && binary.getByteContents().size()==3;
    }
    @Override public MergeViewer createComponent(MergeContext context,MergeRequest request){
        var binary=(BinaryMergeRequest)request;
        return new Viewer(context,binary.getByteContents(),binary.getContentTitles(),
            binary.getOutputContent().getFile().getExtension(),new ParseJob(Settings.instance()));
    }

    static Path export(Path parent,List<byte[]> versions,String ext)throws java.io.IOException{
        if(!"xls".equalsIgnoreCase(ext)&&!"xlsx".equalsIgnoreCase(ext))throw new java.io.IOException();
        Path dir=Files.createTempDirectory(parent,"XSheet-");
        String[] names={"Left","Base","Right"};
        for(int i=0;i<3;i++)Files.write(dir.resolve(names[i]+"."+ext),versions.get(i),StandardOpenOption.CREATE_NEW);
        return dir;
    }

    static final class Viewer implements MergeViewer {
        private final MergeContext context;
        private final List<byte[]> versions;
        private final String[] titles;
        private final String ext;
        private final ParseJob job;
        private final JPanel root=new JPanel(new BorderLayout(0,6));
        final JTable table=new JTable();
        final JComboBox<String> sheets=new JComboBox<>();
        final JCheckBox only=new JCheckBox("仅看变化"),smart=new JCheckBox("智能行列匹配");
        private final JLabel status=new JLabel("正在解析三个版本…");
        private final JTextArea details=new JTextArea(4,60);
        private final JButton save=new JButton("导出三个版本…");
        private volatile int generation;
        private volatile boolean closed;
        private String[] text;
        private boolean finished;

        Viewer(MergeContext context,List<byte[]> versions,List<String> titles,String ext,ParseJob job){
            this.context=context;
            this.versions=List.copyOf(versions);
            this.ext=ext;
            this.job=job;
            this.titles=new String[]{title("左侧",titles.get(0)),"基准（只读）",title("右侧",titles.get(2))};
            only.setSelected(job.options.changesOnly);
            smart.setSelected(job.options.smartDefault);
            smart.setToolTipText("按基准推断行列移位，保留实际坐标。请用严格坐标模式复核。");
            var tools=new JPanel(new FlowLayout(FlowLayout.LEFT));
            sheets.addItem("全部工作表");
            sheets.setPrototypeDisplayValue("全部工作表              ");
            tools.add(new JLabel("XSheet Diff  ·  三方对比"));
            tools.add(sheets);tools.add(only);tools.add(smart);tools.add(save);
            var top=new JPanel(new BorderLayout());
            top.add(tools,BorderLayout.NORTH);top.add(status,BorderLayout.SOUTH);
            root.setBorder(BorderFactory.createEmptyBorder(6,10,8,10));
            root.add(top,BorderLayout.NORTH);
            table.setDefaultRenderer(Object.class,new Renderer());
            table.setRowHeight(table.getFontMetrics(table.getFont()).getHeight()+10);
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            table.getTableHeader().setReorderingAllowed(false);
            table.setShowGrid(false);
            table.setFillsViewportHeight(true);
            table.getSelectionModel().addListSelectionListener(e->{
                if(e.getValueIsAdjusting())return;
                int i=table.getSelectedRow();
                if(i<0||i>=table.getRowCount()){details.setText("");return;}
                StringBuilder description=new StringBuilder(table.getValueAt(i,1).toString());
                for(int c=2;c<5;c++)description.append('\n').append(table.getColumnName(c)).append("    ")
                    .append(java.util.Objects.toString(table.getValueAt(i,c),"—"));
                details.setText(description.toString());details.setCaretPosition(0);
            });
            var scroll=new JScrollPane(table);
            scroll.setColumnHeaderView(table.getTableHeader());
            root.add(scroll,BorderLayout.CENTER);
            details.setEditable(false);
            details.setLineWrap(true);
            var bottom=new JPanel(new BorderLayout(0,4));
            bottom.add(new JScrollPane(details),BorderLayout.CENTER);
            bottom.add(new JLabel("只读预览  ·  — 表示该项不存在。接受一侧会使用整份原文件，筛选不影响结果。"),BorderLayout.SOUTH);
            root.add(bottom,BorderLayout.SOUTH);
            sheets.addActionListener(e->refresh());
            only.addActionListener(e->refresh());smart.addActionListener(e->refresh());
            save.addActionListener(e->saveCopies());
        }
        private static String title(String side,String label){
            return label==null||label.isBlank()?side:side+" · "+label;
        }
        public JComponent getComponent(){return root;}
        public JComponent getPreferredFocusedComponent(){return table;}
        public ToolbarComponents init(){
            CompletableFuture.supplyAsync(()->{
                try{
                    String[] parsed=new String[3];
                    for(int i=0;i<3;i++)parsed[i]=job.parse(versions.get(i),false);
                    return parsed;
                }catch(Exception e){throw new CompletionException(e);}
            },Thread::startVirtualThread).whenComplete((result,error)->SwingUtilities.invokeLater(()->{
                if(closed)return;
                if(error!=null){
                    Throwable cause=error instanceof CompletionException?error.getCause():error;
                    status.setText((cause instanceof ParseJob.Failure?cause.getMessage():"解析失败")+"，可导出三个版本后检查。");
                    return;
                }
                text=result;refresh();
            }));
            return new ToolbarComponents();
        }
        private void refresh(){
            if(closed||text==null)return;
            int ticket=++generation;
            String selected=sheets.getSelectedIndex()<=0?null:(String)sheets.getSelectedItem();
            boolean filter=only.isSelected(),align=smart.isSelected();
            status.setText("正在对比…");
            CompletableFuture.supplyAsync(()->new MergeRows(text,titles,selected,filter,align,
                ()->closed||ticket!=generation),Thread::startVirtualThread)
                .whenComplete((model,error)->SwingUtilities.invokeLater(()->{
                    if(closed||ticket!=generation)return;
                    if(error!=null){table.setModel(new javax.swing.table.DefaultTableModel());status.setText("对比失败，请导出后检查。");return;}
                    if(sheets.getItemCount()==1)model.sheets.forEach(sheets::addItem);
                    table.setModel(model);
                    int[] widths={88,175,325,325,325};
                    for(int i=0;i<5;i++)table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
                    status.setText("  "+model.summary()+(align?"     智能匹配为推断，保留实际坐标":"     严格坐标"));
                    if(model.getRowCount()>0){table.setRowSelectionInterval(0,0);table.scrollRectToVisible(table.getCellRect(0,0,true));}
                }));
        }
        private void saveCopies(){
            var chooser=new JFileChooser();
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if(chooser.showSaveDialog(root)!=JFileChooser.APPROVE_OPTION||closed)return;
            Path parent=chooser.getSelectedFile().toPath();
            save.setEnabled(false);
            Thread.startVirtualThread(()->{
                String message;
                try{message="已导出至 "+export(parent,versions,ext);}
                catch(Exception e){message="导出失败，请检查目录权限和可用空间。";}
                String result=message;
                SwingUtilities.invokeLater(()->{if(!closed){save.setEnabled(true);status.setText(result);}});
            });
        }
        public Action getResolveAction(MergeResult result){
            if(result==MergeResult.RESOLVED)return null;
            String label=result==MergeResult.LEFT?"接受左侧整份文件":result==MergeResult.RIGHT?"接受右侧整份文件":"取消";
            return new AbstractAction(label){
                public void actionPerformed(ActionEvent e){
                    if(closed||finished)return;
                    if(result!=MergeResult.CANCEL && JOptionPane.showConfirmDialog(root,
                        label+"？另一侧的改动不会自动合并。","确认解决 Excel 冲突",
                        JOptionPane.OK_CANCEL_OPTION,JOptionPane.WARNING_MESSAGE)!=JOptionPane.OK_OPTION)return;
                    finish(result);
                }
            };
        }
        void finish(MergeResult result){
            if(closed||finished||result==MergeResult.RESOLVED)return;
            finished=true;
            context.finishMerge(result);
        }
        public void dispose(){closed=true;generation++;job.cancel();}
    }

    private static final class Renderer extends DefaultTableCellRenderer {
        Renderer(){putClientProperty("html.disable",Boolean.TRUE);}
        @Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,
                boolean focus,int row,int col){
            super.getTableCellRendererComponent(table,value==null?"—":value,selected,focus,row,col);
            if(!selected){
                var kind=((MergeRows)table.getModel()).rows.get(row).kind();
                Color color=switch(kind){
                    case LEFT -> new Color(56,139,253);
                    case RIGHT -> new Color(39,174,96);
                    case BOTH -> new Color(147,112,219);
                    case DIFFERENT -> new Color(242,100,75);
                    default -> null;
                };
                Color bg=table.getBackground();
                if(color!=null && (col==0||col==2&&kind!=MergeRows.Kind.RIGHT||col==4&&kind!=MergeRows.Kind.LEFT)){
                    bg=new Color((bg.getRed()*3+color.getRed())/4,(bg.getGreen()*3+color.getGreen())/4,
                        (bg.getBlue()*3+color.getBlue())/4);
                }
                setBackground(bg);setForeground(table.getForeground());
            }
            setBorder(BorderFactory.createEmptyBorder(0,6,0,6));
            return this;
        }
    }
}
