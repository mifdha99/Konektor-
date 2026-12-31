package com.uda.filemanager;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.zip.ZipOutputStream;

public class MainActivity extends Activity {
    File root,dir;
    LinearLayout layout;
    TextView path;
    ListView list;
    FilesAI session;
    AlertDialog dialog;
    boolean busy;
    int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
    void msg(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    TextView label(String s,int size,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setPadding(dp(8),dp(8),dp(8),dp(8));return t;
    }
    void button(String s,Runnable r){
        Button b=new Button(this); b.setText(s); b.setAllCaps(false);
        b.setTextColor(0xfff4ca71);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff222d3c));
        b.setOnClickListener(v->{if(!busy && session==null)r.run();});layout.addView(b);
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        root=new File(getFilesDir(),"Proyek");root.mkdirs();dir=root;
        layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(0xff101722);
        layout.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(dp(14),i.getSystemWindowInsetTop()+dp(6),dp(14),i.getSystemWindowInsetBottom());return i;
        });
        TextView title=label("UDA   /   File Manager",23,0xffffda8a);title.setTypeface(Typeface.DEFAULT_BOLD);layout.addView(title);
        button("Buka & ekstrak APK",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),1));
        button("Ekspor folder ini",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),2));
        button("Kemas ulang APK  •  unsigned",()->{
            if(!new File(dir,"AndroidManifest.xml").isFile()){msg("Buka folder utama hasil ekstraksi");return;}
            startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/vnd.android.package-archive").putExtra(Intent.EXTRA_TITLE,"UDA-unsigned.apk"),3);
        });
        path=label("",15,0xff83d7d3);layout.addView(path);
        path.setOnClickListener(v->{if(!busy && !dir.equals(root)){dir=dir.getParentFile();refresh();}});
        list=new ListView(this);layout.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(layout); refresh();
    }
    void refresh(){
        path.setText(dir.equals(root)?"Proyek   •   Pilih APK untuk mulai":"↑   "+dir.getPath().substring(root.getPath().length()+1));
        File[] files=dir.listFiles();if(files==null)return;
        Arrays.sort(files,(a,b)->a.isDirectory()==b.isDirectory()?a.getName().compareToIgnoreCase(b.getName()):a.isDirectory()?-1:1);
        ArrayList<String> labels=new ArrayList<>();
        for(File f:files)labels.add(f.isDirectory()?"▸   "+f.getName()+"/":f.getName()+"   ·   "+f.length()+" B");
        list.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,labels));
        list.setOnItemClickListener((p,v,pos,id)->{
            if(busy||session!=null)return;
            File f=files[pos];
            if(f.isDirectory()){dir=f;refresh();return;}
            new AlertDialog.Builder(this).setTitle(f.getName()).setItems(new String[]{"Edit teks","Buka sesi MCP","Pulihkan cadangan terakhir"},(d,i)->{
                try{
                    String s=FilesAI.read(f);
                    String rev=FilesAI.hash(s.getBytes("UTF-8"));
                    if(i==1){connect(f);return;}
                    EditText ed=new EditText(this);ed.setText(s);ed.setTypeface(Typeface.MONOSPACE);ed.setMaxLines(16);ed.setTextSize(14);
                    AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(f.getName());
                    if(i==0)b.setView(ed);else b.setMessage("Ganti isi saat ini dengan cadangan terakhir?");
                    b.setNegativeButton("Batal",null).setPositiveButton(i==0?"Simpan":"Pulihkan",(a,k)->{
                        try{FilesAI.update(f,getFilesDir(),rev,i==0?ed.getText().toString():null);refresh();msg("Tersimpan");}catch(Exception e){msg(e.toString());}
                    }).show();
                }catch(Exception e){msg(e.toString());}
            }).show();
        });
    }
    void connect(File f){
        if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},41);
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(20),dp(8),dp(20),dp(8));
        box.addView(label("Izinkan pengguna tunnel membaca dan mengubah "+f.getName()+" selama 15 menit, termasuk saat pindah aplikasi. Pakai tunnel pribadi. Kunci hanya untuk sesi ini.",15,Color.WHITE));
        EditText id=new EditText(this);id.setHint("Tunnel ID • tunnel_…");id.setSingleLine();box.addView(id);
        EditText key=new EditText(this);key.setHint("Runtime API key • Read + Use");key.setSingleLine();key.setInputType(129);key.setSaveEnabled(false);
        key.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);box.addView(key);
        ScrollView scroll=new ScrollView(this);scroll.addView(box);
        AlertDialog setup=new AlertDialog.Builder(this).setTitle("OpenAI Secure MCP Tunnel").setView(scroll)
            .setNegativeButton("Batal",null).setPositiveButton("Hubungkan",(d,i)->{
                String tunnel=id.getText().toString().trim(),secret=key.getText().toString().trim();key.setText("");
                if(!tunnel.startsWith("tunnel_")||secret.isEmpty()){msg("Isi Tunnel ID dan kunci runtime");return;}
                TextView t=label("Menghubungkan…",16,Color.WHITE);
                try{
                    String exe=getApplicationInfo().nativeLibraryDir+"/libuda.so";
                    session=new FilesAI(f,getFilesDir(),exe,tunnel,secret,(sender,state,ended)->runOnUiThread(()->{
                        if(session!=sender)return;
                        if(ended){disconnect();msg(state);}else t.setText(state);
                    }));
                    TunnelService.close=this::disconnect;
                    startForegroundService(new Intent(this,TunnelService.class));
                    dialog=new AlertDialog.Builder(this).setTitle("MCP • "+f.getName()).setView(t).setCancelable(false).setNegativeButton("Putuskan",(a,k)->disconnect()).create();
                    dialog.show();
                }catch(Exception e){disconnect();msg("Tidak dapat memulai tunnel: "+e.getClass().getSimpleName());}
            }).create();
        setup.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);setup.show();
    }
    void disconnect(){
        TunnelService.close=null;
        if(session!=null){session.stop();session=null;}
        stopService(new Intent(this,TunnelService.class));
        if(dialog!=null){dialog.dismiss();dialog=null;}
        refresh();
    }
    protected void onDestroy(){if(session!=null)disconnect();super.onDestroy();}
    public void onBackPressed(){
        if(busy)return;
        if(dir.equals(root))super.onBackPressed();else{dir=dir.getParentFile();refresh();}
    }
    static void clean(File f){File[] entries=f.listFiles();if(entries!=null)for(File c:entries)clean(c);f.delete();}
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null||busy)return;
        Uri uri=data.getData();ContentResolver cr=getContentResolver();
        busy=true;path.setText("Memproses…");File source=dir;
        new Thread(()->{
            String status;
            try{
                if(code==1){
                    File project=new File(root,"APK-"+System.currentTimeMillis());
                    if(!project.mkdir())throw new IOException("Gagal membuat folder");
                    try{Archive.unpack(cr.openInputStream(uri),project);}catch(Exception e){clean(project);throw e;}
                    dir=project;
                }else if(code==2){
                    Archive.export(cr,source,DocumentsContract.buildDocumentUriUsingTree(uri,DocumentsContract.getTreeDocumentId(uri)));
                }else if(code==3){
                    try(ZipOutputStream z=new ZipOutputStream(new BufferedOutputStream(cr.openOutputStream(uri)))){Archive.pack(source,source,z);}
                }
                status=code==3?"Arsip belum disejajarkan atau ditandatangani":"Selesai";
            }catch(Exception e){status=e.toString();}
            String notice=status;
            runOnUiThread(()->{busy=false;if(!isDestroyed()){refresh();msg(notice);}});
        }).start();
    }
}