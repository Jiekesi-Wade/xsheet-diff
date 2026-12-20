import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.*;
import org.apache.poi.xssf.usermodel.*;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.hssf.util.HSSFColor;

public final class ExcelDiff {
    private final Workbook book;
    private final PrintWriter out;
    private final DataFormatter formatter = new DataFormatter(Locale.CHINA);
    private final boolean epoch1904;
    private final Map<Short,String> styles = new HashMap<>();
    private int scanned;
    private static final int MAX=Integer.getInteger("excel.cells",150000);
    private static final List<String> IGNORE=Arrays.asList(System.getProperty("excel.ignore","").split(","));
    private static boolean use(String id){return !IGNORE.contains(id);}
    private static final class TooMany extends IOException {}

    public static void main(String[] args) throws Exception {
        var writer = new PrintWriter(System.out, false, StandardCharsets.UTF_8);
        try { parse(System.in, writer); }
        catch (org.apache.poi.EncryptedDocumentException ex){System.exit(10);}
        catch (TooMany ex){System.exit(11);}
        catch (OutOfMemoryError ex){System.exit(13);}
        catch (Exception ex){System.exit(12);}
        writer.flush();
    }

    static void parse(InputStream input, PrintWriter writer) throws IOException {
        try (Workbook book = WorkbookFactory.create(new BufferedInputStream(input))) {
            if (book instanceof XSSFWorkbook x && x.getCTWorkbook().getSheets().sizeOfSheetArray()!=book.getNumberOfSheets()) throw new IOException("Missing worksheet");
            new ExcelDiff(book, writer).render();
        }
    }

    private ExcelDiff(Workbook book, PrintWriter out) {
        this.book = book;
        this.out = out;
        epoch1904 = book instanceof Date1904Support d ? d.isDate1904()
            : book instanceof HSSFWorkbook h && h.getWorkbook().isUsing1904DateWindowing();
    }

    static String clean(String s) {
        return s == null ? "" : s.replace("\\","\\\\").replace("\r","\\r")
            .replace("\n","\\n").replace("\t","\\t").replace("|","\\|");
    }

    private void render() throws IOException {
        out.println("[工作表列表]");
        for (Sheet s : book) {
            int i = book.getSheetIndex(s);
            out.println((i+1)+" | "+clean(s.getSheetName())+" | "+switch(use("hidden")?book.getSheetVisibility(i):SheetVisibility.VISIBLE) {
                case VISIBLE -> "可见"; case HIDDEN -> "隐藏"; case VERY_HIDDEN -> "深度隐藏";
            });
        }
        var names = new TreeSet<String>();
        if(use("names")) for (Name n : book.getAllNames()) {
            String scope = n.getSheetIndex()<0 ? "全局" : clean(book.getSheetName(n.getSheetIndex()));
            names.add(scope+" | "+clean(n.getNameName())+" = "+(n.isFunctionName() ? "[函数]" : clean(n.getRefersToFormula())));
        }
        section("名称定义", names);
        for (Sheet s : book) sheet(s);
    }

    private void section(String name, Collection<String> lines) {
        if (!lines.isEmpty()) {
            out.println("["+name+"]");
            lines.forEach(out::println);
        }
    }

    private void sheet(Sheet s) throws IOException {
        out.println("\n[工作表] "+clean(s.getSheetName()));
        out.println("[单元格]");
        var ranges = new Ranges();
        for (Row row : s) {
            if (use("hidden") && row.getZeroHeight()) ranges.add(-1,row.getRowNum(),"隐藏行");
            for (Cell cell : row) {
                if (++scanned>MAX) throw new TooMany();
                CellStyle style = cell.getCellStyle();
                String info = styles.computeIfAbsent(style.getIndex(), k -> styleText(style));
                if (!info.isEmpty()) ranges.add(cell.getColumnIndex(),row.getRowNum(),info);
                if (use(cell.getCellType()==CellType.FORMULA?"formula":"values") && cell.getCellType()!=CellType.BLANK && !(cell.getCellType()==CellType.STRING && cell.getStringCellValue().isEmpty())) {
                    out.println(cell.getAddress().formatAsString()+" | "+value(cell,style));
                }
            }
        }
        int start=-1, max=book.getSpreadsheetVersion().getMaxColumns();
        if(use("hidden")) for (int col=0;col<=max;col++) {
            if (col<max && s.isColumnHidden(col)) {
                if (start<0) start=col;
            } else if (start>=0) {
                ranges.lines.add(CellReference.convertNumToColString(start)+":"+CellReference.convertNumToColString(col-1)+" | 隐藏列");
                start=-1;
            }
        }
        section("格式与隐藏区域",ranges.finish());
        if(use("merges")) section("合并区域",s.getMergedRegions().stream().map(CellRangeAddress::formatAsString).sorted().toList());
        var comments = new ArrayList<String>();
        if(use("comments")) new TreeMap<>(s.getCellComments()).forEach((address,comment) ->
            comments.add(address+" | "+clean(comment.getString().getString())));
        section("批注",comments);
        if(use("validation")) section("数据验证",ValidationText.lines(s));
    }

    private String value(Cell c, CellStyle style) {
        return switch(c.getCellType()) {
            case FORMULA -> "="+clean(c.getCellFormula())+" | 公式";
            case STRING -> clean(c.getStringCellValue());
            case BOOLEAN -> (c.getBooleanCellValue()?"TRUE":"FALSE")+" | 布尔";
            case ERROR -> FormulaError.forInt(c.getErrorCellValue()).getString()+" | 错误";
            case NUMERIC -> {
                double v=c.getNumericCellValue();
                String fmt=style.getDataFormatString();
                String raw=c instanceof XSSFCell x && x.getRawValue()!=null ? x.getRawValue() : Double.toString(v);
                if(!use("format")) yield raw+" | 数值";
                String display=fmt==null ? raw : formatter.formatRawCellContents(v,style.getDataFormat(),fmt,epoch1904);
                boolean date=fmt!=null && DateUtil.isADateFormat(style.getDataFormat(),fmt);
                yield clean(display)+(date?" | 日期":" | 数值")+(display.equals(raw)?"":" | 原值="+clean(raw));
            }
            default -> "";
        };
    }

    private String color(Color c) {
        if (c instanceof XSSFColor x && !x.isAuto()) {
            // Normalize rounding differences between spreadsheet writers before converting to RGB.
            double tint=Math.round(x.getTint()*10000.0)/10000.0;
            byte[] rgb=x.getRGB();
            if (rgb!=null && tint!=0) {
                rgb=rgb.clone();
                for(int i=0;i<rgb.length;i++) {
                    int v=rgb[i]&255;
                    rgb[i]=(byte)Math.round(tint<0 ? v*(1+tint) : v+(255-v)*tint);
                }
            }
            if (rgb!=null && rgb.length>=3) return "#"+HexFormat.of().withUpperCase().formatHex(rgb,rgb.length-3,rgb.length);
            if (x.isThemed()) return "主题"+x.getTheme()+"@"+tint;
            if (x.isIndexed()) return "索引"+x.getIndex();
        }
        if (c instanceof HSSFColor h) {
            short[] rgb=h.getTriplet();
            return String.format("#%02X%02X%02X",rgb[0],rgb[1],rgb[2]);
        }
        return "自动";
    }

    private String styleText(CellStyle s) {
        var parts=new StringJoiner(" | ");
        Font font=book.getFontAt(s.getFontIndex());
        String fg=font instanceof XSSFFont x ? color(x.getXSSFColor())
            : color(((HSSFWorkbook)book).getCustomPalette().getColor(font.getColor()));
        if (use("font") && !fg.equals("自动") && !fg.equals("#000000")) parts.add("字体="+fg);
        FillPatternType fill=s.getFillPattern();
        if (use("fill") && fill!=FillPatternType.NO_FILL) {
            parts.add("填充="+color(s.getFillForegroundColorColor()));
            if (fill!=FillPatternType.SOLID_FOREGROUND) parts.add("图案="+fill+" 背景="+color(s.getFillBackgroundColorColor()));
        }
        String fmt=s.getDataFormatString();
        if (use("format") && fmt!=null && !"General".equalsIgnoreCase(fmt)) parts.add("格式="+clean(fmt));
        return parts.toString();
    }

    // Only collapse adjacent rows with the same attributes in the same column.
    private static final class Ranges {
        record Run(int first,int last,String info) {}
        final Map<Integer,Run> active=new TreeMap<>();
        final List<String> lines=new ArrayList<>();
        void add(int col,int row,String info) {
            Run r=active.get(col);
            if (r!=null && r.last+1==row && r.info.equals(info)) active.put(col,new Run(r.first,row,info));
            else {
                if (r!=null) emit(col,r);
                active.put(col,new Run(row,row,info));
            }
        }
        void emit(int col,Run r) {
            String label=col<0?"":CellReference.convertNumToColString(col);
            lines.add(label+(r.first+1)+(r.first==r.last?"":":"+label+(r.last+1))+" | "+r.info);
        }
        List<String> finish() {
            active.forEach(this::emit);
            Collections.sort(lines);
            return lines;
        }
    }
}
