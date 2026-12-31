package com.uda.filemanager;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.util.AtomicFile;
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
    final String token;
    final LocalServerSocket server;
    volatile LocalSocket client;
    volatile boolean active=true;
    FilesAI(File f,File backupDir) throws Exception {
        read(f);
        file=f; dir=backupDir;
        byte[] key=new byte[16];
        new SecureRandom().nextBytes(key);
        token=hex(key);
        server=new LocalServerSocket("uda_file_manager_mcp");
        new Thread(this::listen).start();
    }
    synchronized JSONObject handle(JSONObject q) throws Exception {
        if(!active || !MessageDigest.isEqual(token.getBytes("UTF-8"),q.getString("token").getBytes("UTF-8")))
            throw new IOException("Sesi tidak valid");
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
    void listen(){
        while(active){
            try(LocalSocket c=server.accept()){
                client=c;
                if(!active) break;
                c.setSoTimeout(12000);
                BufferedInputStream in=new BufferedInputStream(c.getInputStream());
                ByteArrayOutputStream buf=new ByteArrayOutputStream();
                int b;
                while((b=in.read())!=-1 && b!=10){
                    if(buf.size()>=3200000) throw new IOException();
                    buf.write(b);
                }
                JSONObject r;
                try {r=handle(new JSONObject(buf.toString("UTF-8")));}
                catch(Exception e){r=new JSONObject().put("error",String.valueOf(e.getMessage()));}
                c.getOutputStream().write((r.toString()+"\n").getBytes("UTF-8"));
            }catch(Exception ignored){}finally{client=null;}
        }
    }
    synchronized void stop(){
        active=false;
        try{if(client!=null)client.close();}catch(Exception ignored){}
        try{server.close();}catch(Exception ignored){}
    }
}