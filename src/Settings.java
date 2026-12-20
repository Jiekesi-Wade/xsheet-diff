package local.excel;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.*;
import java.util.*;

@State(name="LocalExcelDiff",storages=@Storage(value="ExcelDiffViewer.xml",roamingType=RoamingType.DISABLED))
public final class Settings implements PersistentStateComponent<Settings.Options> {
    public static final class Options {
        public boolean enabled=true, xls=true, xlsx=true, showLocate=true, autoLocate=false, smartDefault=false, changesOnly=false, stats=true, cache=false;
        public int mib=16, cells=150000, seconds=30;
        public String ignored="";
        void clamp(){
            mib=Math.clamp(mib,1,64);
            cells=Math.clamp(cells,1,500000);
            seconds=Math.clamp(seconds,1,120);
            if(ignored==null)ignored="";
        }
        String flags(){return ignored;}
    }
    static Settings instance(){return ApplicationManager.getApplication().getService(Settings.class);}
    private volatile Options current=new Options();
    public Options getState(){return current;}
    public synchronized void loadState(Options value){
        value.clamp();
        current=value;
        memory.clear();
        size=0;
    }

    // Application-only LRU. Ignore late results after settings change.
    private final LinkedHashMap<String,String> memory=new LinkedHashMap<>(16,.75f,true);
    private int size;
    synchronized String find(Options o,String key){
        return current==o && o.cache?memory.get(key):null;
    }
    synchronized void remember(Options o,String key,String text){
        if(current!=o||!o.cache||text.length()>4000000)return;
        String old=memory.put(key,text);
        size+=text.length()-(old==null?0:old.length());
        while(size>8000000||memory.size()>16)size-=memory.pollFirstEntry().getValue().length();
    }
}
