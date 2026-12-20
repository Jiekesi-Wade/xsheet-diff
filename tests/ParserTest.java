import java.io.*;
import java.util.*;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.*;

class ParserTest {
    static String read(byte[] input) throws Exception {
        var text=new StringWriter();
        ExcelDiff.parse(new ByteArrayInputStream(input),new PrintWriter(text));
        return text.toString();
    }
    static void check(Workbook w) throws Exception {
        try(w) {
            Sheet sheet=w.createSheet("项目");
            w.createSheet("字典").createRow(0).createCell(0).setCellValue("合作");
            w.setSheetVisibility(1,SheetVisibility.VERY_HIDDEN);
            Name name=w.createName();
            name.setNameName("MyOptions");
            name.setRefersToFormula("'字典'!$A$1");
            Row r=sheet.createRow(0);
            r.createCell(0).setCellValue("00001");
            Cell date=r.createCell(1);
            date.setCellValue(46023);
            CellStyle ds=w.createCellStyle();
            ds.setDataFormat(w.createDataFormat().getFormat("yyyy-mm-dd"));
            date.setCellStyle(ds);
            Cell amount=r.createCell(2);
            amount.setCellValue(1234.567);
            CellStyle money=w.createCellStyle();
            money.setDataFormat(w.createDataFormat().getFormat("#,##0.00"));
            amount.setCellStyle(money);
            r.createCell(3).setCellFormula("SUM(C1:C2)");
            r.createCell(4).setCellValue(true);
            r.createCell(5).setCellErrorValue(FormulaError.DIV0.getCode());
            sheet.setColumnHidden(7,true);
            sheet.setColumnHidden(8,true);
            sheet.addMergedRegion(new CellRangeAddress(0,0,9,10));
            var red=w.createFont();
            red.setColor(IndexedColors.RED.getIndex());
            CellStyle style=w.createCellStyle();
            style.setFont(red);
            style.setFillForegroundColor(IndexedColors.YELLOW.getIndex());
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            for(int i=1;i<=4;i++)sheet.createRow(i).createCell(0).setCellStyle(style);
            sheet.getRow(4).setZeroHeight(true);
            var helper=sheet.getDataValidationHelper();
            var rule=helper.createValidation(helper.createFormulaListConstraint("MyOptions"),new CellRangeAddressList(1,4,0,0));
            rule.setEmptyCellAllowed(false);
            rule.createErrorBox("选项","请选择");
            rule.setShowErrorBox(true);
            sheet.addValidationData(rule);
            var bytes=new ByteArrayOutputStream();
            w.write(bytes);
            String result=read(bytes.toByteArray());
            if(!result.equals(read(bytes.toByteArray())))throw new AssertionError("unstable");
            for(String expected:List.of("00001","2026-01-01","1,234.57","原值=1234.567","=SUM(C1:C2)","TRUE","#DIV/0!","H:I | 隐藏列","深度隐藏","J1:K1","A2:A5 | 字体=#FF0000","填充=#FFFF00","5 | 隐藏行","来源 MyOptions","不允许空值","请选择"))
                if(!result.contains(expected))throw new AssertionError(expected+"\n"+result);
            System.out.println(w.getClass().getSimpleName()+" passed");
        }
    }
    public static void main(String[] args)throws Exception {
        check(new HSSFWorkbook());
        check(new XSSFWorkbook());
    }
}
