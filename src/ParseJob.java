package local.excel;

import com.intellij.openapi.application.PathManager;
import java.io.*;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.security.MessageDigest;

final class ParseJob {
    static final class Failure extends IOException {
        Failure(String message){super(message);}
    }
    private static final Semaphore slots=new Semaphore(2,true);
    private final Set<Process> running=ConcurrentHashMap.newKeySet();
    private final Settings settings;
    final Settings.Options options;
    volatile boolean cancelled;
    ParseJob(Settings settings){
        this.settings=settings;
        options=settings.getState();
    }
    void cancel(){
        cancelled=true;
        running.forEach(Process::destroyForcibly);
    }
    void check() {
        if(cancelled||Thread.currentThread().isInterrupted())throw new CancellationException();
    }
    void checkSize(long length)throws Failure{
        if(length>options.mib*1048576L)throw new Failure("文件超过 "+options.mib+" MiB，请调整设置");
    }
    String parse(byte[] bytes,boolean refresh)throws Exception{
        check();
        checkSize(bytes.length);
        String key=options.cache?HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)):null;
        if(!refresh && key!=null){
            String hit=settings.find(options,key);
            if(hit!=null)return hit;
        }
        while(!slots.tryAcquire(100,TimeUnit.MILLISECONDS))check();
        try{
            check();
            String text=runWorker(bytes);
            check();
            if(key!=null)settings.remember(options,key,text);
            return text;
        }finally{slots.release();}
    }

    static Path launcher(Path home, boolean windows){
        return home.resolve("bin").resolve(windows?"java.exe":"java");
    }

    private String runWorker(byte[] bytes)throws Exception{
        Path dir=Path.of(PathManager.getJarPathForClass(ExcelTool.class)).getParent().getParent().resolve("worker");
        return runWorker(bytes,dir);
    }

    String runWorker(byte[] bytes,Path dir)throws Exception{
        Process p;
        try {
            p=new ProcessBuilder(launcher(Path.of(System.getProperty("java.home")),File.separatorChar == '\\').toString(),
                "-Dfile.encoding=UTF-8","-Xmx256m","-Dlog4j2.statusLoggerLevel=OFF","-Dexcel.cells="+options.cells,
                "-Dexcel.ignore="+options.flags(),"-cp",dir+File.separator+"*","ExcelDiff")
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        }catch(IOException e){throw new Failure("无法启动本地解析器，请检查 IDEA 运行环境");}
        running.add(p);
        AtomicBoolean timeout=new AtomicBoolean();
        var timer=Thread.ofVirtual().start(()->{
            try{
                if(!p.waitFor(options.seconds,TimeUnit.SECONDS)){
                    timeout.set(true);
                    p.destroyForcibly();
                }
            }catch(InterruptedException ignored){}
        });
        try {
            check();
            try(OutputStream in=p.getOutputStream()){in.write(bytes);}
            try(InputStream out=p.getInputStream()){
                int limit=16*1024*1024;
                byte[] result=out.readNBytes(limit+1);
                if(result.length>limit)throw new Failure("解析文本超过 16 MiB，请减少对比项");
                int code=p.waitFor();
                if(code!=0)throw new Failure(switch(code){
                    case 10 -> "无法解析加密工作簿";
                    case 11 -> "扫描格数超过 "+options.cells+"，请调整设置";
                    case 12 -> "文件损坏或格式不支持，请检查工作簿";
                    case 13 -> "解析器内存不足，请减少对比项或拆分文件";
                    default -> "解析器异常退出，代码 "+code;
                });
                return new String(result,StandardCharsets.UTF_8).replace("\r\n","\n");
            }
        }catch(IOException e){
            check();
            if(timeout.get())throw new Failure("解析超过 "+options.seconds+" 秒，请调整超时");
            throw e;
        }finally{
            timer.interrupt();
            running.remove(p);
            p.destroyForcibly();
        }
    }
}
