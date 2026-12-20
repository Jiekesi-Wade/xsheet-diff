package local.excel;

import java.io.*;
import java.nio.file.*;
import java.util.*;

final class NativeSnapshots implements AutoCloseable {
    private final List<Path> files=new ArrayList<>();
    Path save(int side,String extension,byte[] bytes) throws IOException {
        if(!"xls".equalsIgnoreCase(extension)&&!"xlsx".equalsIgnoreCase(extension))
            throw new IOException("Unsupported workbook");
        Path path=Files.createTempFile(side==0?"ExcelDiff-left-":"ExcelDiff-right-","."+extension);
        files.add(path);
        Files.write(path,bytes);
        if(Files.getFileAttributeView(path,java.nio.file.attribute.PosixFileAttributeView.class)!=null)
            Files.setPosixFilePermissions(path,java.nio.file.attribute.PosixFilePermissions.fromString("r--------"));
        else if(!path.toFile().setReadOnly())throw new IOException("Cannot protect snapshot");
        return path;
    }
    public void close(){
        for(Path path:files){
            try{
                if(Files.isSymbolicLink(path))continue;
                if(File.separatorChar == '\\' && Files.exists(path,LinkOption.NOFOLLOW_LINKS))
                    Files.setAttribute(path,"dos:readonly",false,LinkOption.NOFOLLOW_LINKS);
                Files.deleteIfExists(path);
            }catch(IOException | UnsupportedOperationException ex){
                path.toFile().deleteOnExit();
            }
        }
        files.clear();
    }
}
