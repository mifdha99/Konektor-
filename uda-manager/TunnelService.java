package com.uda.filemanager;
import android.app.*;
import android.content.*;
import android.os.IBinder;

public class TunnelService extends Service {
    static volatile Runnable close;
    public IBinder onBind(Intent i){return null;}
    public int onStartCommand(Intent intent,int flags,int id){
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("mcp","Sesi MCP",NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop=PendingIntent.getService(this,0,new Intent(this,TunnelService.class).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE);
        startForeground(72,new Notification.Builder(this,"mcp")
            .setSmallIcon(android.R.drawable.stat_notify_sync).setContentTitle("UDA • Sesi MCP")
            .setContentText("Akses satu file • maksimum 15 menit").setOngoing(true)
            .addAction(new Notification.Action.Builder(android.R.drawable.ic_delete,"Putuskan",stop).build()).build());
        if(close==null || "STOP".equals(intent.getAction()))finishSession();
        return START_NOT_STICKY;
    }
    void finishSession(){Runnable r=close;close=null;if(r!=null)r.run();stopSelf();}
    public void onTimeout(int startId,int type){finishSession();}
    public void onDestroy(){Runnable r=close;close=null;if(r!=null)r.run();super.onDestroy();}
}