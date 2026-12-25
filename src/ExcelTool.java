package local.excel;

import com.intellij.diff.*;
import com.intellij.diff.contents.*;
import com.intellij.diff.requests.*;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.vfs.VirtualFile;
import javax.swing.*;
import java.awt.BorderLayout;
import java.util.concurrent.*;

public final class ExcelTool implements FrameDiffTool {
    public String getName() { return "XSheet Diff"; }

    public boolean canShow(DiffContext ctx, DiffRequest request) {
        if (!(request instanceof ContentDiffRequest r) || r.getContents().size()!=2) return false;
        var options=Settings.instance().getState();
        if(!options.enabled)return false;
        boolean found=false;
        for (DiffContent side:r.getContents()) {
            if (side instanceof EmptyContent) continue;
            if (!(side instanceof FileContent fc) || side instanceof DocumentContent) return false;
            if (fc.getFile().getName().startsWith("~$")) return false;
            String ext=fc.getFile().getExtension();
            if (!(options.xlsx && "xlsx".equalsIgnoreCase(ext)) && !(options.xls && "xls".equalsIgnoreCase(ext))) return false;
            found=true;
        }
        return found;
    }

    public DiffViewer createComponent(DiffContext ctx, DiffRequest request) {
        return new Viewer(ctx,(ContentDiffRequest)request);
    }

    private static final class Viewer implements DiffViewer {
        private final JPanel root=new JPanel(new BorderLayout());
        private final DiffContext context;
        private final ContentDiffRequest request;
        private volatile boolean closed;
        private ParseJob active;
        private DiffRequestPanel panel;
        private DiffViewer nativeViewer;
        Viewer(DiffContext context,ContentDiffRequest request) {
            this.context=context;
            this.request=request;
            root.add(new JLabel("XSheet Diff  ·  正在解析两个版本…",SwingConstants.CENTER));
        }
        public JComponent getComponent(){ return root; }
        public JComponent getPreferredFocusedComponent(){return nativeViewer!=null?nativeViewer.getPreferredFocusedComponent():panel==null?root:panel.getPreferredFocusedComponent();}
        public ToolbarComponents init(){
            load(false);
            if(active.options.autoLocate)SwingUtilities.invokeLater(()->locate(false));
            return new ToolbarComponents();
        }

        private void addLocator(JPanel toolbar){
            if(!active.options.showLocate)return;
            var button=new JButton("定位源文件");
            button.setToolTipText("在 Project 项目树中选中工作区文件");
            button.addActionListener(e->locate(true));
            toolbar.add(button);
        }

        // Always resolve the original request, never the nested text or native snapshots.
        private VirtualFile source(){
            var change=request.getUserData(
                com.intellij.openapi.vcs.changes.actions.diff.ChangeDiffRequestProducer.CHANGE_KEY);
            if(change!=null){
                var revision=change.getAfterRevision();
                return revision==null?null:revision.getFile().getVirtualFile();
            }
            if(!(request.getContents().get(1) instanceof FileContent right))return null;
            var file=right.getFile();
            if(file.isInLocalFileSystem())return file;
            if(file instanceof com.intellij.openapi.vcs.vfs.AbstractVcsVirtualFile)
                return com.intellij.openapi.vfs.LocalFileSystem.getInstance().findFileByPath(file.getPath());
            return null;
        }

        private void locate(boolean manual){
            var project=context.getProject();
            if(closed||project==null||project.isDisposed())return;
            // Swing callbacks may run on the EDT without platform read access.
            VirtualFile file=com.intellij.openapi.application.ReadAction.compute(()->{
                if(project.isDisposed())return null;
                var candidate=source();
                if(candidate==null||!candidate.isValid()||candidate.isDirectory()
                    ||!candidate.isInLocalFileSystem())return null;
                return com.intellij.openapi.roots.ProjectFileIndex.getInstance(project)
                    .isInContent(candidate)?candidate:null;
            });
            if(closed||project.isDisposed())return;
            var tree=com.intellij.openapi.wm.ToolWindowManager.getInstance(project)
                .getToolWindow(com.intellij.openapi.wm.ToolWindowId.PROJECT_VIEW);
            if(tree==null||file==null||!file.isValid()){
                if(manual)com.intellij.openapi.ui.Messages.showInfoMessage(project,
                    "源文件已删除、已移动或不在当前项目中。","定位源文件");
                return;
            }
            Runnable reveal=()->{
                if(closed||project.isDisposed()||!file.isValid())return;
                var view=com.intellij.ide.projectView.ProjectView.getInstance(project);
                view.changeView("ProjectPane");
                view.selectCB(null,file,manual).doWhenRejected(()->{
                    if(manual&&!closed&&!project.isDisposed())
                        com.intellij.openapi.ui.Messages.showInfoMessage(project,
                            "项目树中无法选中该文件，请检查项目视图的过滤设置。","定位源文件");
                });
            };
            if(manual)tree.activate(reveal);else tree.show(reveal);
        }
        private JButton settingsButton(){
            JButton button=new JButton("设置");
            button.addActionListener(e->com.intellij.openapi.options.ShowSettingsUtil.getInstance()
                .showSettingsDialog(context.getProject(),SettingsPage.class));
            return button;
        }
        private void load(boolean refresh){
            if(closed)return;
            generation++;nativeTicket++;
            if(active!=null)active.cancel();
            if(rendering!=null)rendering.cancel(true);
            if(panel!=null){Disposer.dispose(panel);panel=null;}
            releaseNative();
            root.removeAll();
            var job=new ParseJob(Settings.instance());
            active=job;
            var progress=new JPanel();
            progress.add(new JLabel("XSheet Diff · 正在解析两个版本…"));
            var cancel=new JButton("取消");
            cancel.addActionListener(e->{
                job.cancel();
                if(job==active)show(null,"已取消解析");
            });
            progress.add(cancel);
            root.add(progress,BorderLayout.NORTH);
            root.revalidate();root.repaint();
            var sides=request.getContents();
            var a=parse(job,sides.get(0),refresh);
            var b=parse(job,sides.get(1),refresh);
            a.thenCombineAsync(b,(left,right)->{
                job.check();
                return new Comparison(left,right,()->job.cancelled);
            }, runnable->ApplicationManager.getApplication().executeOnPooledThread(runnable))
            .whenComplete((result,problem)->SwingUtilities.invokeLater(()->{
                if(closed||active!=job||job.cancelled)return;
                if(problem==null){show(result,null);return;}
                Throwable cause=problem;
                while(cause instanceof CompletionException && cause.getCause()!=null)cause=cause.getCause();
                String msg=cause instanceof ParseJob.Failure?cause.getMessage():"读取或对比失败";
                String detail=msg+" ("+cause.getClass().getSimpleName()+")";
                com.intellij.openapi.diagnostic.Logger.getInstance(ExcelTool.class).warn(detail);
                show(null,detail);
            }));
        }
        private CompletableFuture<String> parse(ParseJob job,DiffContent side,boolean refresh){
            if(side instanceof EmptyContent)return CompletableFuture.completedFuture("");
            return CompletableFuture.supplyAsync(()->{
                try{
                    job.check();
                    VirtualFile file=((FileContent)side).getFile();
                    job.checkSize(file.getLength());
                    return job.parse(file.contentsToByteArray(),refresh);
                } catch(Exception e){throw new CompletionException(e);}
            }, runnable->ApplicationManager.getApplication().executeOnPooledThread(runnable));
        }
        private NativeSnapshots snapshots;
        private void releaseNative(){
            if(nativeViewer!=null){Disposer.dispose(nativeViewer);nativeViewer=null;}
            if(snapshots!=null){snapshots.close();snapshots=null;}
        }

        // Native Excel readers can reopen a revision by its working-tree path.
        private void openNative(JPanel tools,JButton button){
            int ticket=++nativeTicket;
            var temp=new NativeSnapshots();
            var sides=request.getContents();
            var limit=new ParseJob(Settings.instance());
            CompletableFuture.supplyAsync(()->{
                var files=new VirtualFile[2];
                try{
                    for(int i=0;i<2;i++){
                        if(sides.get(i) instanceof EmptyContent)continue;
                        var source=((FileContent)sides.get(i)).getFile();
                        limit.checkSize(source.getLength());
                        var bytes=source.contentsToByteArray();
                        limit.checkSize(bytes.length);
                        var path=temp.save(i,source.getExtension(),bytes);
                        files[i]=java.util.Objects.requireNonNull(
                            com.intellij.openapi.vfs.LocalFileSystem.getInstance().refreshAndFindFileByNioFile(path));
                    }
                    return files;
                }catch(Exception ex){throw new CompletionException(ex);}
            },r->ApplicationManager.getApplication().executeOnPooledThread(r))
            .whenComplete((files,error)->SwingUtilities.invokeLater(()->{
                if(closed||ticket!=nativeTicket){temp.close();return;}
                snapshots=temp;
                try{
                    if(error!=null)throw new CompletionException(error);
                    var factory=DiffContentFactory.getInstance();
                    var contents=new java.util.ArrayList<DiffContent>();
                    for(var file:files)contents.add(file==null?factory.createEmpty():factory.create(context.getProject(),file));
                    var copy=new SimpleDiffRequest(request.getTitle(),contents,request.getContentTitles());
                    var binary=com.intellij.diff.tools.binary.BinaryDiffTool.INSTANCE;
                    if(!binary.canShow(context,copy))throw new IllegalStateException();
                    nativeViewer=binary.createComponent(context,copy);
                    Disposer.register(this,nativeViewer);
                    root.removeAll();
                    root.add(tools,BorderLayout.NORTH);
                    root.add(nativeViewer.getComponent(),BorderLayout.CENTER);
                    nativeViewer.init();
                }catch(RuntimeException ex){
                    releaseNative();
                    root.removeAll();
                    root.add(tools,BorderLayout.NORTH);
                    button.setEnabled(true);
                    root.add(new JLabel("无法打开独立版本，请检查文件大小上限和临时目录后重试",SwingConstants.CENTER));
                    com.intellij.openapi.diagnostic.Logger.getInstance(ExcelTool.class).warn("Native comparison failed",ex);
                }
                root.revalidate();root.repaint();
            }));
        }

        private int generation,nativeTicket;
        private Future<?> rendering;
        private String retainedSheet;
        private Boolean retainedOnly,retainedSmart;

        private void show(Comparison comparison,String error){
            if(closed)return;
            root.removeAll();
            if(error!=null){
                var tools=new JPanel();
                var retry=new JButton("重新解析");
                retry.addActionListener(e->load(true));
                var copy=new JButton("复制诊断");
                copy.addActionListener(e->com.intellij.openapi.ide.CopyPasteManager.getInstance().setContents(
                    new java.awt.datatransfer.StringSelection("XSheet Diff V1.1.0 · "+error)));
                tools.add(retry);addLocator(tools);tools.add(settingsButton());tools.add(copy);
                var binary=com.intellij.diff.tools.binary.BinaryDiffTool.INSTANCE;
                if(binary.canShow(context,request)){
                    var fallback=new JButton("原生查看器");
                    fallback.addActionListener(e->{
                        fallback.setEnabled(false);
                        openNative(tools,fallback);
                    });
                    tools.add(fallback);
                }
                root.add(tools,BorderLayout.NORTH);
                root.add(new JLabel(error+" · 请调整设置后重试",SwingConstants.CENTER));
            }
            else {
                panel=DiffManager.getInstance().createRequestPanel(context.getProject(),this,SwingUtilities.getWindowAncestor(root));
                root.add(panel.getComponent(),BorderLayout.CENTER);
                var bar=new JPanel(new BorderLayout(8,0));
                var filters=new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT,6,2));
                var names=comparison.sheets();
                var sheets=new JComboBox<String>();
                sheets.addItem("全部工作表");
                for(String name:names)sheets.addItem(name);
                sheets.setPrototypeDisplayValue("工作表名称示例文字");
                var only=new JCheckBox("仅看变化",active.options.changesOnly);
                var smart=new JCheckBox("智能行列匹配",active.options.smartDefault);
                if(retainedSheet!=null)sheets.setSelectedIndex(names.indexOf(retainedSheet)+1);
                if(retainedOnly!=null)only.setSelected(retainedOnly);
                if(retainedSmart!=null)smart.setSelected(retainedSmart);
                smart.setToolTipText("推断连续插入或删除。按插入后、删除前的坐标显示，公式保持原文。取消勾选恢复原始坐标。");
                var refresh=new JButton("刷新");
                var status=new JLabel();
                status.setToolTipText("按单元格内容、批注、格式区域、工作表和其他结构项分别统计。全局名称仅在全部工作表中显示。");
                filters.add(sheets);
                filters.add(only);filters.add(smart);
                addLocator(filters);
                if(com.intellij.diff.tools.binary.BinaryDiffTool.INSTANCE.canShow(context,request)){
                    var original=new JButton("原生查看器");
                    original.setToolTipText("用独立只读临时文件查看两个版本，返回时清理。原生表格不应用当前筛选。");
                    original.addActionListener(e->{
                        var controls=new JPanel();
                        var back=new JButton("返回 XSheet Diff");
                        var pending=new JButton("原生查看器");
                        controls.add(back);addLocator(controls);
                        back.addActionListener(event->{
                            nativeTicket++;
                            releaseNative();
                            root.removeAll();
                            root.add(bar,BorderLayout.NORTH);
                            root.add(panel.getComponent(),BorderLayout.CENTER);
                            root.revalidate();root.repaint();
                        });
                        pending.addActionListener(event->{
                            pending.setEnabled(false);
                            openNative(controls,pending);
                        });
                        controls.add(pending);
                        root.removeAll();
                        root.add(controls,BorderLayout.NORTH);
                        root.add(new JLabel("正在打开两个版本…",SwingConstants.CENTER));
                        root.revalidate();root.repaint();
                        pending.doClick(0);
                    });
                    filters.add(original);
                }
                filters.add(refresh);filters.add(settingsButton());
                status.setVisible(active.options.stats);
                bar.add(filters,BorderLayout.WEST);
                bar.add(status,BorderLayout.SOUTH);
                root.add(bar,BorderLayout.NORTH);
                Runnable update=()->{
                    int index=sheets.getSelectedIndex();
                    String selected=index<=0?null:names.get(index-1);
                    boolean changes=only.isSelected();
                    boolean align=smart.isSelected();
                    int version=++generation;
                    status.setText("正在比较…");
                    if(rendering!=null)rendering.cancel(true);
                    rendering=ApplicationManager.getApplication().executeOnPooledThread(()->{
                        var view=comparison.view(selected,changes,align);
                        SwingUtilities.invokeLater(()->{
                            if(closed||generation!=version)return;
                            var factory=DiffContentFactory.getInstance();
                            var titles=request.getContentTitles();
                            panel.setRequest(new SimpleDiffRequest(request.getTitle(),factory.create(view.left()),
                                factory.create(view.right()),titles.get(0),titles.get(1)));
                            status.setText(view.summary());
                        });
                    });
                };
                sheets.addActionListener(e->update.run());
                smart.addActionListener(e->update.run());
                only.addActionListener(e->update.run());
                refresh.addActionListener(e->{
                    int i=sheets.getSelectedIndex();
                    retainedSheet=i>0?names.get(i-1):null;
                    retainedOnly=only.isSelected();
                    retainedSmart=smart.isSelected();
                    load(true);
                });
                update.run();
            }
            root.revalidate();
            root.repaint();
        }

        public void dispose(){
            closed=true; if(snapshots!=null)snapshots.close(); if(rendering!=null)rendering.cancel(true);
            if(active!=null)active.cancel();
        }
    }
}
