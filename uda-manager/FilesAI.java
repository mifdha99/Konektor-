package com.uda.filemanager;
import org.json.JSONObject;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

final class FilesAI {
    static String hex(byte[] bytes){
        StringBuilder s=new StringBuilder();
        for(byte b:bytes) s.append(String.format(Locale.US,"%02x",b&255));
        return s.toString();
    }
    static String hash(byte[] data) throws Exception {
        return hex(MessageDigest.getInstance("SHA-256").digest(data));
    }
    static String read(File f) throws Exception {
        if(!f.isFile() || f.length()>512000 || !f.getName().matches("(?i).+\\.(json|txt|xml|js|css|html|md|csv|yaml|yml|properties|ini|svg|kt|java|py|smali)"))
            throw new IOException("Pilih file teks sampai 512 KB");
        String s=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(java.nio.file.Files.readAllBytes(f.toPath()))).toString();
        if(s.indexOf(0)>=0) throw new IOException("Format biner");
        return s;
    }
    static void save(File f,byte[] data) throws Exception {
        if(data.length>512000) throw new IOException("Maksimum 512 KB");
        File tmp=File.createTempFile("uda", ".tmp",f.getParentFile());
        try{
            try(FileOutputStream out=new FileOutputStream(tmp)){out.write(data);out.getFD().sync();}
            java.nio.file.Files.move(tmp.toPath(),f.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        }finally{tmp.delete();}
    }
    static File backup(File f, File dir) throws Exception {
        return new File(dir,hash(f.getAbsolutePath().getBytes("UTF-8"))+".bak");
    }
    static synchronized String update(File f,File dir,String revision,String text) throws Exception {
        byte[] old=read(f).getBytes("UTF-8");
        if(!hash(old).equals(revision)) throw new IOException("Versi berubah, baca kembali");
        File bak=backup(f,dir);
        byte[] data;
        if(text==null){
            if(!bak.isFile()) throw new IOException("Belum ada cadangan");
            data=java.nio.file.Files.readAllBytes(bak.toPath());
        }else{
            if(text.indexOf(0)>=0) throw new IOException("Teks tidak valid");
            data=text.getBytes("UTF-8");
            if(data.length>512000) throw new IOException("Maksimum 512 KB");
            save(bak,old);
        }
        save(f,data);
        return hash(data);
    }
    final File file,dir;
    final Process process;
    volatile boolean active=true;
    final long expires=android.os.SystemClock.elapsedRealtime()+900000;
    interface Events { void report(FilesAI sender,String state,boolean ended); }
    FilesAI(File f,File backupDir,String exe,String id,String key,Events events) throws Exception {
        read(f);
        file=f;dir=backupDir;
        process=new ProcessBuilder(exe).redirectError(ProcessBuilder.Redirect.to(new File("/dev/null"))).start();
        new Thread(()->listen(id,key,events)).start();
    }
    synchronized JSONObject handle(JSONObject q) throws Exception {
        if(!active||android.os.SystemClock.elapsedRealtime()>=expires) throw new IOException("Sesi berakhir");
        String op=q.getString("op");
        JSONObject r=new JSONObject().put("name",file.getName());
        if(op.equals("read")){
            String s=read(file);
            return r.put("content",s).put("revision",hash(s.getBytes("UTF-8")));
        }
        if(!op.equals("write")&&!op.equals("restore")) throw new IOException("Operasi ditolak");
        String revision=update(file,dir,q.getString("revision"),op.equals("restore")?null:q.getString("text"));
        return r.put("revision",revision).put("saved",true);
    }
    void listen(String id,String key,Events events){
        String end="Tunnel berhenti. Periksa jaringan, Tunnel ID, izin dan kunci runtime.";
        try(BufferedReader in=new BufferedReader(new InputStreamReader(process.getInputStream(),"UTF-8"));
            PrintWriter out=new PrintWriter(new OutputStreamWriter(process.getOutputStream(),"UTF-8"),true)){
            out.println(new JSONObject().put("Tunnel",id).put("Key",key));
            key=null;
            String line;
            while(active&&(line=in.readLine())!=null){
                JSONObject q=new JSONObject(line);
                String op=q.getString("op");
                if(op.equals("ready")){events.report(this,"Tunnel siap • menunggu ChatGPT",false);continue;}
                try{
                    out.println(handle(q));
                    events.report(this,op.equals("read")?"File dibaca melalui MCP":"Perubahan disimpan melalui MCP",false);
                }catch(Exception e){out.println(new JSONObject().put("error",String.valueOf(e.getMessage())));}
            }
        }catch(Exception ignored){}finally{
            process.destroyForcibly();
            if(active)events.report(this,android.os.SystemClock.elapsedRealtime()>=expires?"Sesi selesai":end,true);
        }
    }
    synchronized void stop(){
        active=false;
        process.destroyForcibly();
    }
}