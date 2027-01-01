package org.suisuinian.birthday;

import android.content.*;
import android.util.AtomicFile;
import java.io.*;
import java.nio.charset.StandardCharsets;

final class Storage {
    static AtomicFile file(Context c){return new AtomicFile(new File(c.getFilesDir(),"family.json"));}
    static SharedPreferences settings(Context c){return c.getSharedPreferences("device",Context.MODE_PRIVATE);}
    static synchronized Book load(Context c)throws Exception {
        AtomicFile f=file(c);
        try {return Book.parse(new String(f.readFully(),StandardCharsets.UTF_8));}
        catch(FileNotFoundException empty){if(f.getBaseFile().exists())throw empty;return new Book();}
    }
    static synchronized void save(Context c,Book b)throws IOException{
        byte[] bytes=b.encode().getBytes(StandardCharsets.UTF_8);
        if(bytes.length>Book.MAX_BYTES)throw new IOException("资料超过 16 MB");
        AtomicFile f=file(c);
        FileOutputStream out=f.startWrite();
        try {out.write(bytes); f.finishWrite(out);}
        catch(IOException ex){f.failWrite(out);throw ex;}
    }
}
