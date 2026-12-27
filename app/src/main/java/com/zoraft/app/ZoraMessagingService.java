package com.zoraft.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public class ZoraMessagingService extends FirebaseMessagingService {
    private static final String CHANNEL = "zora_ft_updates";

    @Override public void onNewToken(String token) {
        com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic("zora_ft_all");
        if (com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() != null) {
            String uid = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getUid();
            com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(uid).update("fcmToken", token);
        }
    }

    @Override public void onMessageReceived(RemoteMessage message) {
        java.util.Map<String,String> data=message.getData();
        if(!"app_update".equals(data.get("type")))return;
        String version=data.getOrDefault("version","Terbaru");
        String notes=data.getOrDefault("notes","Pembaruan ZORA FT tersedia.");
        String url=data.getOrDefault("download_url","");
        int code=0;
        try{code=Integer.parseInt(data.getOrDefault("version_code","0"));}catch(Exception ignored){}
        if(url.isEmpty()||code<=BuildConfig.VERSION_CODE)return;
        showUpdateNotification(version,notes,url,code);
    }

    private void showUpdateNotification(String version,String notes,String url,int code) {
        NotificationManager manager=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26)
            manager.createNotificationChannel(new NotificationChannel(CHANNEL,"Pembaruan ZORA FT",NotificationManager.IMPORTANCE_HIGH));
        Intent intent=new Intent(this,MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("zora_app_update",true);
        intent.putExtra("update_version",version);
        intent.putExtra("update_notes",notes);
        intent.putExtra("update_url",url);
        intent.putExtra("update_code",code);
        PendingIntent pending=PendingIntent.getActivity(this,code,intent,
            PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0));
        NotificationCompat.Builder n=new NotificationCompat.Builder(this,CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("ZORA FT • Versi baru tersedia")
            .setContentText("Versi "+version+" sudah tersedia. Ketuk untuk melihat pembaruan.")
            .setStyle(new NotificationCompat.BigTextStyle().bigText(notes))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true).setContentIntent(pending);
        manager.notify(4200,n.build());
    }
}
