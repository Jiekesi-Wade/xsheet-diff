import java.util.*;
import org.apache.poi.ss.usermodel.*;

final class ValidationText {
    private static final String[] TYPES={"任意值","整数","小数","下拉列表","日期","时间","文本长度","自定义公式"};
    private static final String[] OPS={"介于","不介于","等于","不等于","大于","小于","大于等于","小于等于"};
    private static String label(String[] labels,int i) {
        return i>=0 && i<labels.length ? labels[i] : "未知("+i+")";
    }
    static List<String> lines(Sheet sheet) {
        List<String> result=new ArrayList<>();
        for (DataValidation v:sheet.getDataValidations()) {
            var d=v.getValidationConstraint();
            int type=d.getValidationType();
            StringJoiner text=new StringJoiner(" | ");
            text.add(label(TYPES,type));
            String[] items=d.getExplicitListValues();
            if (items!=null) {
                var list=new StringJoiner(", ");
                for(String item:items) list.add("\""+ExcelDiff.clean(item).replace("\"","\"\"")+"\"");
                text.add(list.toString());
            } else if (type!=0) {
                String op=type==3?"来源":type==7?"公式":label(OPS,d.getOperator());
                text.add(op+" "+ExcelDiff.clean(d.getFormula1())+(d.getFormula2()==null?"":" 至 "+ExcelDiff.clean(d.getFormula2())));
            }
            text.add(v.getEmptyCellAllowed()?"允许空值":"不允许空值");
            if(type==3) text.add("隐藏箭头="+v.getSuppressDropDownArrow());
            text.add("提示("+(v.getShowPromptBox()?"开":"关")+")="+ExcelDiff.clean(v.getPromptBoxTitle())+" "+ExcelDiff.clean(v.getPromptBoxText()));
            text.add("错误("+(v.getShowErrorBox()?"开":"关")+","+label(new String[]{"停止","警告","信息"},v.getErrorStyle())+")="+ExcelDiff.clean(v.getErrorBoxTitle())+" "+ExcelDiff.clean(v.getErrorBoxText()));
            for(var range:v.getRegions().getCellRangeAddresses()) result.add(range.formatAsString()+" | "+text.toString().stripTrailing());
        }
        Collections.sort(result);
        return result;
    }
}
