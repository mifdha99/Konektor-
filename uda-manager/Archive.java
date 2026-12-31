package com.uda.filemanager;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.content.ContentResolver;

class Archive {
    static long copy(InputStream in,OutputStream out,long limit) throws IOException {
        byte[] buf=new byte[32768]; int n; long size=0;
        while((n=in.read(buf))!=-1){
            size+=n;
            if(size>limit) throw new IOException("Ukuran melebihi batas");
            out.write(buf,0,n);
        }
        return size;
    }
    static void unpack(InputStream source,File root) throws Exception {
        String prefix=root.getCanonicalPath()+"/";
        Set<String> seen=new HashSet<>();
        long left=1073741824L;
        try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(source))){
            ZipEntry e;
            while((e=zip.getNextEntry())!=null){
                File f=new File(root,e.getName()).getCanonicalFile();
                if(!f.getPath().startsWith(prefix)||!seen.add(f.getPath())||seen.size()>30000||e.getName().split("/").length>60)
                    throw new IOException("Struktur arsip tidak didukung");
                if(e.isDirectory()){f.mkdirs();continue;}
                f.getParentFile().mkdirs();
                try(OutputStream out=new FileOutputStream(f)){left-=copy(zip,out,left);}
            }
        }
        if(!new File(root,"AndroidManifest.xml").isFile()) throw new IOException("Manifest APK tidak ada");
    }
    static void pack(File root,File dir,ZipOutputStream zip) throws Exception {
        for(File f:Objects.requireNonNull(dir.listFiles())){
            if(f.isDirectory()){pack(root,f,zip);continue;}
            String name=f.getPath().substring(root.getPath().length()+1);
            if(name.matches("(?i)META-INF/([^/]+\\.(RSA|DSA|EC|SF)|MANIFEST\\.MF)"))continue;
            ZipEntry e=new ZipEntry(name);
            if(name.equals("resources.arsc")||name.endsWith(".so")){
                CRC32 crc=new CRC32();
                try(InputStream in=new FileInputStream(f)){
                    byte[] buf=new byte[32768]; int n;
                    while((n=in.read(buf))!=-1)crc.update(buf,0,n);
                }
                e.setMethod(ZipEntry.STORED);e.setSize(f.length());e.setCompressedSize(f.length());e.setCrc(crc.getValue());
            }
            zip.putNextEntry(e);
            try(InputStream in=new FileInputStream(f)){copy(in,zip,Long.MAX_VALUE);}
            zip.closeEntry();
        }
    }
    static void export(ContentResolver cr,File f,Uri parent) throws Exception {
        Uri target=Objects.requireNonNull(DocumentsContract.createDocument(cr,parent,
            f.isDirectory()?DocumentsContract.Document.MIME_TYPE_DIR:"application/octet-stream",f.getName()));
        if(f.isDirectory()){
            for(File child:Objects.requireNonNull(f.listFiles()))export(cr,child,target);
        }else try(InputStream in=new FileInputStream(f);OutputStream out=cr.openOutputStream(target)){
            copy(in,out,Long.MAX_VALUE);
        }
    }
}