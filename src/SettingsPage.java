package local.excel;

import com.intellij.openapi.options.*;
import javax.swing.*;
import java.awt.*;
import java.util.*;

public final class SettingsPage implements Configurable {
    private final JCheckBox enabled=box("启用 XSheet Diff"),xls=box(".xls"),xlsx=box(".xlsx"),
        locate=box("显示定位源文件按钮"),auto=box("打开对比时自动定位源文件"),smart=box("默认智能行列匹配"),only=box("默认仅看变化"),stats=box("显示差异统计"),cache=box("内存缓存（最多 16 条，关闭后清空）");
    private final JSpinner mib=spinner(16,64),cells=spinner(150000,500000),seconds=spinner(30,120);
    private final Map<String,JCheckBox> features=new LinkedHashMap<>();
    private static JCheckBox box(String name){return new JCheckBox(name);}
    private static JSpinner spinner(int initial,int max){return new JSpinner(new SpinnerNumberModel(initial,1,max,1));}
    public String getDisplayName(){return "XSheet Diff";}
    public JComponent createComponent(){
        JPanel p=new JPanel();
        p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));
        row(p,enabled,xls,xlsx);
        row(p,new JLabel("对比内容"));
        String[] ids={"values","formula","comments","validation","merges","hidden","format","font","fill","names"};
        String[] labels={"单元格值","公式","批注","数据验证","合并区域","隐藏状态","日期与数字格式","字体颜色","填充颜色","名称定义"};
        for(int i=0;i<ids.length;i+=2){
            var a=box(labels[i]);var b=box(labels[i+1]);
            features.put(ids[i],a);features.put(ids[i+1],b);row(p,a,b);
        }
        row(p,only,smart,stats);
        row(p,locate,auto);
        row(p,new JLabel("单侧文件上限 (MiB)"),mib,new JLabel("扫描格数"),cells,new JLabel("超时 (秒)"),seconds);
        row(p,cache);
        var defaults=new JButton("恢复默认");
        defaults.addActionListener(e->update(new Settings.Options()));
        row(p,defaults,new JLabel("默认显示选项在新打开的对比中生效。"));
        reset();
        return p;
    }
    private static void row(JPanel p,JComponent... items){
        JPanel line=new JPanel(new FlowLayout(FlowLayout.LEADING));
        for(var item:items)line.add(item);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE,line.getPreferredSize().height));
        p.add(line);
    }
    private void update(Settings.Options o){
        enabled.setSelected(o.enabled);xls.setSelected(o.xls);xlsx.setSelected(o.xlsx);
        locate.setSelected(o.showLocate);auto.setSelected(o.autoLocate);
        only.setSelected(o.changesOnly);smart.setSelected(o.smartDefault);stats.setSelected(o.stats);cache.setSelected(o.cache);
        mib.setValue(o.mib);cells.setValue(o.cells);seconds.setValue(o.seconds);
        var ignored=Arrays.asList(o.ignored.split(","));
        features.forEach((id,b)->b.setSelected(!ignored.contains(id)));
    }
    public void reset(){update(Settings.instance().getState());}
    private Settings.Options read(){
        var o=new Settings.Options();
        o.enabled=enabled.isSelected();o.xls=xls.isSelected();o.xlsx=xlsx.isSelected();
        o.showLocate=locate.isSelected();o.autoLocate=auto.isSelected();
        o.changesOnly=only.isSelected();o.smartDefault=smart.isSelected();o.cache=cache.isSelected();o.stats=stats.isSelected();
        o.mib=(int)mib.getValue();o.cells=(int)cells.getValue();o.seconds=(int)seconds.getValue();
        var ignored=new StringJoiner(",");
        features.forEach((id,b)->{if(!b.isSelected())ignored.add(id);});
        o.ignored=ignored.toString();
        return o;
    }
    public boolean isModified(){
        var a=read();var b=Settings.instance().getState();
        return a.enabled!=b.enabled||a.xls!=b.xls||a.xlsx!=b.xlsx||a.cache!=b.cache||a.stats!=b.stats
            ||a.showLocate!=b.showLocate||a.autoLocate!=b.autoLocate||a.smartDefault!=b.smartDefault||a.changesOnly!=b.changesOnly||a.mib!=b.mib||a.cells!=b.cells||a.seconds!=b.seconds||!a.ignored.equals(b.ignored);
    }
    public void apply() throws ConfigurationException {
        try{mib.commitEdit();cells.commitEdit();seconds.commitEdit();}
        catch(java.text.ParseException e){throw new ConfigurationException("请检查文件大小、格数或超时范围");}
        var o=read();
        if(o.enabled&&!o.xls&&!o.xlsx)throw new ConfigurationException("请至少选择一种文件格式");
        Settings.instance().loadState(o);
    }
}
