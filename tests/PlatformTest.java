package local.excel;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
class PlatformTest {
    static void check(boolean ok){if(!ok) throw new AssertionError();}
    static byte[] book(boolean changed)throws Exception{
        try(var wb=new XSSFWorkbook();var buf=new ByteArrayOutputStream()){
            var sheet=wb.createSheet("考勤表");
            var row=sheet.createRow(2);
            row.createCell(2).setCellValue("姓名");
            if(changed)row.createCell(3).setCellValue("插入一列");
            int offset=changed?4:3;
            row.createCell(offset).setCellValue("类别");
            for(int i=1;i<=31;i++)row.createCell(offset+i).setCellValue(i+"日"+(changed&&i==3?"*":""));
            if(!changed)sheet.createRow(12).createCell(2).setCellValue("审批：");
            else sheet.createRow(3).createCell(36).setCellFormula("SUM(F4:AJ4)");
            wb.write(buf);return buf.toByteArray();
        }
    }
    public static void main(String[] args)throws Exception{
        var job=new ParseJob(new Settings());
        Path dir=Path.of(args[0]),a,b;
        try(var temp=new NativeSnapshots()){
            a=temp.save(0,"xlsx",book(false));
            b=temp.save(1,"xlsx",book(true));
            for(var p:List.of(a,b)){
                if(File.separatorChar=='/')check(Files.getPosixFilePermissions(p).equals(
                    java.nio.file.attribute.PosixFilePermissions.fromString("r--------")));
                else check(!Files.isWritable(p));
            }
            String l=job.runWorker(Files.readAllBytes(a),dir),r=job.runWorker(Files.readAllBytes(b),dir);
            var smart=new Comparison(l,r).view(null,true,true);
            check(smart.right().contains("插入列 D")&&smart.right().contains("D3 | 插入一列"));
            check(smart.left().contains("C13 | 审批")&&smart.right().contains("AK4 | =SUM(F4:AJ4)"));
            check(smart.right().contains("G3 → H3 | 3日*"));
        }
        check(!Files.exists(a)&&!Files.exists(b));
        System.out.println(System.getProperty("os.name")+" snapshot, worker, UTF-8 and smart alignment passed");
    }
}
