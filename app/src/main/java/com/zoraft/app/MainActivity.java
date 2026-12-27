package com.zoraft.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.app.DownloadManager;
import android.database.Cursor;
import android.os.Environment;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.auth.api.signin.*;
import com.google.android.gms.common.api.ApiException;
import com.google.firebase.auth.*;
import com.google.firebase.firestore.*;
import com.google.firebase.storage.*;
import com.google.firebase.messaging.FirebaseMessaging;
import java.util.*;
import java.text.*;

public class MainActivity extends AppCompatActivity {
    private static final int RC_SIGN_IN = 701;
    private static final int RC_INSTALL_PERMISSION = 702;
    private long pendingDownloadId = -1L;
    private Uri downloadedApkUri;
    private BroadcastReceiver downloadReceiver;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private GoogleSignInClient googleClient;
    private LinearLayout root, nav, body;
    private FrameLayout content;
    private boolean light;
    private boolean admin;
    private String page = "Beranda";
    private String uid = "";
    private String displayName = "Pengguna";
    private String photoUrl = "";
    private ListenerRegistration chatListener, scheduleListener, rankListener, groupListener;
    private int bg, panel, fg, muted, stroke;
    private final String[] pages = {"Beranda","Jadwal","Klasemen","Chat","Profil"};

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},900);
        root=findViewById(R.id.rootLayout); nav=findViewById(R.id.navigationBar); content=findViewById(R.id.contentFrame);
        light=getPreferences(0).getBoolean("light_theme",false);
        findViewById(R.id.themeButton).setOnClickListener(v->{light=!light;getPreferences(0).edit().putBoolean("light_theme",light).apply();render();});
        auth=FirebaseAuth.getInstance(); db=FirebaseFirestore.getInstance();
        int webClientId=getResources().getIdentifier("default_web_client_id","string",getPackageName());
        if(webClientId!=0){
            GoogleSignInOptions options=new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(webClientId)).requestEmail().build();
            googleClient=GoogleSignIn.getClient(this,options);
        }
        if(auth.getCurrentUser()!=null) loadAccount(); else render();
        registerDownloadReceiver();
        FirebaseMessaging.getInstance().subscribeToTopic("zora_ft_all");
        handleUpdatePush(getIntent());
    }

    private void loadAccount(){
        FirebaseUser u=auth.getCurrentUser(); if(u==null)return;
        uid=u.getUid(); displayName=u.getDisplayName()==null?"Pengguna":u.getDisplayName();
        photoUrl=u.getPhotoUrl()==null?"":u.getPhotoUrl().toString();
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token->{
            Map<String,Object> profile=new HashMap<>();profile.put("uid",uid);profile.put("name",displayName);
            profile.put("email",u.getEmail());profile.put("photoUrl",photoUrl);profile.put("fcmToken",token);
            db.collection("users").document(uid).set(profile,SetOptions.merge());
        });
        u.getIdToken(true).addOnSuccessListener(token->{admin=Boolean.TRUE.equals(token.getClaims().get("admin"));render();})
          .addOnFailureListener(e->{admin=false;render();});
    }

    private void setColors(){
        bg=light?Color.rgb(247,247,247):Color.rgb(8,8,8);
        panel=light?Color.WHITE:Color.rgb(25,25,25);
        fg=light?Color.rgb(12,12,12):Color.WHITE;
        muted=light?Color.rgb(105,105,105):Color.rgb(170,170,170);
        stroke=light?Color.rgb(225,225,225):Color.rgb(58,58,58);
    }

    private void render(){
        setColors(); root.setBackgroundColor(bg);
        TextView title=findViewById(R.id.appTitle); title.setTextColor(fg);
        TextView theme=findViewById(R.id.themeButton); theme.setTextColor(fg); theme.setBackground(round(panel,24,stroke));
        nav.removeAllViews();
        for(String p:pages){TextView t=new TextView(this);t.setText(p);t.setTextSize(13);t.setTypeface(null,1);t.setGravity(17);t.setPadding(16,13,16,13);
            t.setTextColor(page.equals(p)?(light?Color.WHITE:Color.BLACK):muted);t.setBackground(round(page.equals(p)?fg:panel,24,stroke));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.setMargins(0,10,8,0);nav.addView(t,lp);t.setOnClickListener(v->{page=p;render();});}
        content.removeAllViews();ScrollView sc=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);body.setPadding(0,0,0,24);sc.addView(body);content.addView(sc);
        if(page.equals("Beranda"))home();else if(page.equals("Jadwal"))schedule();else if(page.equals("Klasemen"))leaderboard();else if(page.equals("Chat"))chat();else profile();
    }

    private void home(){
        text("TURNAMEN FREE FIRE",12,muted,true);text("ZORA FT",32,fg,true);
        text("Tempat bertanding dan berkembang bersama.",14,muted,false);
        card("FORMAT TURNAMEN","Clash Squad • BO1 • 4 tim • Sistem gugur");
        listenHomeSchedule(); listenHomeWinner();
        card("KOMUNITAS","Bergabunglah dalam Chat Global dan grup khusus.");
        card("PENGEMBANG","Zora Dev");
        TextView info=button("INFO APK (i)");body.addView(info);info.setOnClickListener(v->infoDialog());
        TextView update=button("CEK PEMBARUAN");body.addView(update);update.setOnClickListener(v->checkUpdate());
        if(auth.getCurrentUser()==null){TextView login=button("MASUK DENGAN GOOGLE");body.addView(login);login.setOnClickListener(v->signIn());}
    }

    private void schedule(){
        text("JADWAL FT",27,fg,true);text("Pertandingan Clash Squad • BO1",14,muted,false);
        if(admin){TextView add=button("TAMBAH JADWAL");body.addView(add);add.setOnClickListener(v->addScheduleDialog());}
        if(scheduleListener!=null)scheduleListener.remove();
        scheduleListener=db.collection("tournaments").orderBy("dateTime",Query.Direction.ASCENDING).addSnapshotListener((snap,e)->{
            if(e!=null||snap==null)return; if(!page.equals("Jadwal"))return;
            body.removeAllViews();text("JADWAL FT",27,fg,true);text("Pertandingan Clash Squad • BO1",14,muted,false);
            if(admin){Button a=button("TAMBAH JADWAL");body.addView(a);a.setOnClickListener(v->addScheduleDialog());}
            if(snap.isEmpty())card("BELUM ADA JADWAL","Jadwal akan ditampilkan setelah admin menerbitkannya.");
            for(DocumentSnapshot d:snap.getDocuments()){
                String date=d.getString("dateTime"),teams=d.getString("teams"),status=d.getString("status");
                card(d.getString("title")==null?"Pertandingan":d.getString("title"),(date==null?"Waktu belum ditentukan":date)+"\n"+(teams==null?"Empat tim":teams)+"\n"+(status==null?"Terjadwal":status));
                if(d.getString("roomId")!=null && (admin || Boolean.TRUE.equals(d.getBoolean("roomVisible"))))
                    card("INFORMASI ROOM","ID: "+d.getString("roomId")+"\nKata sandi: "+(d.getString("roomPassword")==null?"—":d.getString("roomPassword")));
                if(admin){TextView visibility=button(Boolean.TRUE.equals(d.getBoolean("roomVisible"))?"SEMBUNYIKAN ROOM":"TAMPILKAN ROOM");
                    body.addView(visibility);visibility.setOnClickListener(v->d.getReference().update("roomVisible",!Boolean.TRUE.equals(d.getBoolean("roomVisible"))));}
            }
        });
    }

    private void leaderboard(){
        text("KLASEMEN",27,fg,true);text("Peringkat berdasarkan jumlah kemenangan.",14,muted,false);
        if(rankListener!=null)rankListener.remove();
        rankListener=db.collection("leaderboard").orderBy("wins",Query.Direction.DESCENDING).addSnapshotListener((snap,e)->{
            if(e!=null||snap==null||!page.equals("Klasemen"))return;
            body.removeAllViews();text("KLASEMEN",27,fg,true);text("Peringkat berdasarkan jumlah kemenangan.",14,muted,false);
            if(snap.isEmpty())card("BELUM ADA DATA","Klasemen akan terisi setelah hasil pertandingan dicatat admin.");
            int n=1;for(DocumentSnapshot d:snap.getDocuments()){card("#"+(n++)+"  "+d.getString("teamName"),"Jumlah kemenangan: "+d.getLong("wins"));}
        });
    }

    private void chat(){
        text("CHAT GLOBAL",27,fg,true);
        if(auth.getCurrentUser()==null){card("MASUK DIPERLUKAN","Masuk dengan Google untuk membaca dan mengirim pesan.");TextView l=button("MASUK DENGAN GOOGLE");body.addView(l);l.setOnClickListener(v->signIn());return;}
        LinearLayout messages=new LinearLayout(this);messages.setOrientation(1);body.addView(messages);
        EditText input=edit("Tulis pesan...");
        Button send=button("KIRIM PESAN");body.addView(input);body.addView(send);
        send.setOnClickListener(v->{String s=input.getText().toString().trim();if(s.isEmpty())return;
            Map<String,Object> m=new HashMap<>();m.put("uid",uid);m.put("name",displayName);m.put("text",s);m.put("createdAt",FieldValue.serverTimestamp());
            db.collection("global_chat").add(m).addOnSuccessListener(x->input.setText("")).addOnFailureListener(x->toast("Pesan gagal dikirim. Periksa aturan Firebase."));});
        if(chatListener!=null)chatListener.remove();
        chatListener=db.collection("global_chat").orderBy("createdAt",Query.Direction.ASCENDING).limit(100).addSnapshotListener((snap,e)->{
            if(e!=null||snap==null)return;messages.removeAllViews();
            for(DocumentSnapshot d:snap.getDocuments()){String name=d.getString("name"),msg=d.getString("text");TextView t=new TextView(this);
                t.setText((name==null?"Pengguna":name)+"\n"+(msg==null?"":msg));t.setTextColor(fg);t.setTextSize(14);t.setPadding(14,12,14,12);t.setBackground(round(panel,18,stroke));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,5,0,5);messages.addView(t,lp);
                if(admin){t.setOnLongClickListener(v->{new AlertDialog.Builder(this).setMessage("Hapus pesan ini?").setPositiveButton("Hapus",(a,b)->d.getReference().delete()).setNegativeButton("Batal",null).show();return true;});}}
        });
        card("GRUP PRIVAT","Grup hanya terlihat oleh anggota yang ditambahkan admin.");
        LinearLayout groupList=new LinearLayout(this);groupList.setOrientation(1);body.addView(groupList);
        if(groupListener!=null)groupListener.remove();
        Query groupsQuery=admin?db.collection("private_groups"):db.collection("private_groups").whereArrayContains("memberUids",uid);
        groupListener=groupsQuery.addSnapshotListener((gs,ge)->{
            if(gs==null)return;groupList.removeAllViews();
            for(DocumentSnapshot gd:gs.getDocuments()){TextView item=button(gd.getString("name")==null?"Grup privat":gd.getString("name"));groupList.addView(item);item.setOnClickListener(v->openGroupChat(gd.getId(),gd.getString("name")));}});
        card("PESAN ADMIN","Untuk menghubungi admin secara pribadi, buka Profil lalu pilih Hubungi Admin.");
    }

    private void profile(){
        text("PROFIL",27,fg,true);
        if(auth.getCurrentUser()==null){card("BELUM MASUK","Masuk menggunakan akun Google untuk memakai fitur komunitas.");Button l=button("MASUK DENGAN GOOGLE");body.addView(l);l.setOnClickListener(v->signIn());}
        else{card("AKUN",displayName+"\n"+auth.getCurrentUser().getEmail());TextView out=button("KELUAR");body.addView(out);out.setOnClickListener(v->{auth.signOut();googleClient.signOut();admin=false;render();});}
        card("TAMPILAN","Mode hitam atau putih dapat diganti kapan saja melalui tombol GANTI TEMA.");
        TextView help=button("HUBUNGI ADMIN");body.addView(help);help.setOnClickListener(v->adminChatDialog());
        Button info=button("INFO APK (i)");body.addView(info);info.setOnClickListener(v->infoDialog());
        TextView upd=button("CEK PEMBARUAN");body.addView(upd);upd.setOnClickListener(v->checkUpdate());
        if(admin){TextView panel=button("PANEL ADMIN");body.addView(panel);panel.setOnClickListener(v->adminPanel());}
    }

    private void adminPanel(){
        new AlertDialog.Builder(this).setTitle("Panel Admin").setItems(new String[]{"Buat jadwal FT","Atur pemenang / klasemen","Kelola grup privat","Kotak pesan pengguna"},(d,w)->{if(w==0)addScheduleDialog();if(w==1)winnerDialog();if(w==2)groupDialog();if(w==3)adminInbox();}).show();
    }

    private void addScheduleDialog(){
        LinearLayout box=new LinearLayout(this);box.setPadding(20,8,20,8);box.setOrientation(1);
        EditText title=edit("Nama pertandingan");EditText when=edit("Tanggal dan waktu");EditText teams=edit("Nama empat tim");EditText room=edit("ID room (opsional)");EditText pass=edit("Kata sandi room (opsional)");
        box.addView(title);box.addView(when);box.addView(teams);box.addView(room);box.addView(pass);
        new AlertDialog.Builder(this).setTitle("Jadwal baru").setView(box).setPositiveButton("SIMPAN",(d,w)->{
            Map<String,Object> m=new HashMap<>();m.put("title",title.getText().toString());m.put("dateTime",when.getText().toString());m.put("teams",teams.getText().toString());m.put("roomId",room.getText().toString());m.put("roomPassword",pass.getText().toString());m.put("roomVisible",false);m.put("status","Terjadwal");m.put("createdAt",FieldValue.serverTimestamp());
            db.collection("tournaments").add(m).addOnFailureListener(e->toast("Gagal menyimpan jadwal."));
        }).setNegativeButton("BATAL",null).show();
    }

    private void winnerDialog(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(20,8,20,8);
        EditText team=edit("Nama tim pemenang");EditText wins=edit("Jumlah kemenangan");box.addView(team);box.addView(wins);
        new AlertDialog.Builder(this).setTitle("Catat pemenang").setView(box).setPositiveButton("SIMPAN",(d,w)->{
            String name=team.getText().toString().trim();long count=1;try{count=Long.parseLong(wins.getText().toString());}catch(Exception ignored){}
            Map<String,Object> data=new HashMap<>();data.put("teamName",name);data.put("wins",count);
            db.collection("leaderboard").document(name.toLowerCase(Locale.ROOT).replace(" ","_")).set(data).addOnFailureListener(e->toast("Gagal menyimpan klasemen."));
            Map<String,Object> champ=new HashMap<>();champ.put("teamName",name);champ.put("declaredAt",FieldValue.serverTimestamp());
            db.collection("winners").add(champ);
        }).setNegativeButton("BATAL",null).show();
    }

    private void openGroupChat(String groupId,String groupName){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(16,8,16,8);
        LinearLayout messages=new LinearLayout(this);messages.setOrientation(1);ScrollView sc=new ScrollView(this);sc.addView(messages);box.addView(sc,new LinearLayout.LayoutParams(-1,280));
        EditText input=edit("Tulis pesan grup");box.addView(input);
        ListenerRegistration listener=db.collection("private_groups").document(groupId).collection("messages").orderBy("createdAt").limit(100).addSnapshotListener((s,e)->{
            if(s==null)return;messages.removeAllViews();for(DocumentSnapshot m:s.getDocuments()){TextView t=new TextView(this);t.setText(m.getString("senderName")+": "+m.getString("text"));t.setTextColor(fg);t.setPadding(12,10,12,10);messages.addView(t);}});
        new AlertDialog.Builder(this).setTitle(groupName==null?"Grup privat":groupName).setView(box)
            .setPositiveButton("KIRIM",(d,w)->{String value=input.getText().toString().trim();if(value.isEmpty())return;
                Map<String,Object> m=new HashMap<>();m.put("senderUid",uid);m.put("senderName",displayName);m.put("text",value);m.put("createdAt",FieldValue.serverTimestamp());
                db.collection("private_groups").document(groupId).collection("messages").add(m).addOnFailureListener(e->toast("Pesan gagal dikirim."));})
            .setNegativeButton("TUTUP",(d,w)->listener.remove()).setOnCancelListener(d->listener.remove()).show();
    }

    private void adminInbox(){
        if(!admin){toast("Akses khusus admin.");return;}
        db.collection("admin_conversations").get().addOnSuccessListener(s->{
            List<String> ids=new ArrayList<>();List<String> labels=new ArrayList<>();
            for(DocumentSnapshot d:s.getDocuments()){ids.add(d.getId());labels.add(d.getString("userUid")==null?d.getId():d.getString("userUid"));}
            if(ids.isEmpty()){toast("Belum ada pesan masuk.");return;}
            new AlertDialog.Builder(this).setTitle("Pesan pengguna").setItems(labels.toArray(new String[0]),(d,w)->adminReply(ids.get(w))).show();
        }).addOnFailureListener(e->toast("Tidak dapat memuat pesan."));
    }

    private void adminReply(String conversationId){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(16,8,16,8);
        TextView history=new TextView(this);history.setTextColor(fg);ScrollView sc=new ScrollView(this);sc.addView(history);box.addView(sc,new LinearLayout.LayoutParams(-1,250));
        EditText input=edit("Balas pesan pengguna");box.addView(input);
        ListenerRegistration listener=db.collection("admin_conversations").document(conversationId).collection("messages").orderBy("createdAt").limit(100).addSnapshotListener((s,e)->{
            if(s==null)return;StringBuilder b=new StringBuilder();for(DocumentSnapshot m:s.getDocuments())b.append(m.getString("senderName")).append(": ").append(m.getString("text")).append("\\n\\n");history.setText(b.toString());});
        new AlertDialog.Builder(this).setTitle("Percakapan pengguna").setView(box).setPositiveButton("KIRIM BALASAN",(d,w)->{
            String value=input.getText().toString().trim();if(value.isEmpty())return;
            Map<String,Object> m=new HashMap<>();m.put("senderUid",uid);m.put("senderName","Admin");m.put("text",value);m.put("createdAt",FieldValue.serverTimestamp());
            db.collection("admin_conversations").document(conversationId).collection("messages").add(m).addOnFailureListener(e->toast("Balasan gagal dikirim."));
        }).setNegativeButton("TUTUP",(d,w)->listener.remove()).setOnCancelListener(d->listener.remove()).show();
    }

    private void groupDialog(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(20,8,20,8);
        EditText name=edit("Nama grup");EditText members=edit("UID anggota, pisahkan dengan koma");box.addView(name);box.addView(members);
        new AlertDialog.Builder(this).setTitle("Buat grup privat").setView(box).setPositiveButton("BUAT",(d,w)->{
            List<String> ids=new ArrayList<>();for(String id:members.getText().toString().split(",")){if(!id.trim().isEmpty())ids.add(id.trim());}
            Map<String,Object> g=new HashMap<>();g.put("name",name.getText().toString());g.put("memberUids",ids);g.put("createdBy",uid);g.put("createdAt",FieldValue.serverTimestamp());
            db.collection("private_groups").add(g).addOnFailureListener(e->toast("Gagal membuat grup. Pastikan akun admin."));
        }).setNegativeButton("BATAL",null).show();
    }

    private void adminChatDialog(){
        if(auth.getCurrentUser()==null){toast("Masuk terlebih dahulu.");return;}
        String conversation=uid;
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(18,8,18,8);
        TextView history=new TextView(this);history.setTextColor(fg);ScrollView sc=new ScrollView(this);sc.addView(history);box.addView(sc,new LinearLayout.LayoutParams(-1,260));
        EditText msg=edit("Tulis pesan untuk admin");box.addView(msg);
        db.collection("admin_conversations").document(conversation).collection("messages").orderBy("createdAt").limit(100).addSnapshotListener((s,e)->{
            if(s==null)return;StringBuilder b=new StringBuilder();for(DocumentSnapshot x:s.getDocuments())b.append(x.getString("senderName")).append(": ").append(x.getString("text")).append("\n\n");history.setText(b.toString());});
        new AlertDialog.Builder(this).setTitle("Hubungi Admin").setView(box).setPositiveButton("KIRIM",(d,w)->{
            Map<String,Object> m=new HashMap<>();m.put("senderUid",uid);m.put("senderName",displayName);m.put("text",msg.getText().toString());m.put("createdAt",FieldValue.serverTimestamp());
            db.collection("admin_conversations").document(conversation).set(Collections.singletonMap("userUid",uid),SetOptions.merge());
            db.collection("admin_conversations").document(conversation).collection("messages").add(m).addOnFailureListener(e->toast("Pesan gagal dikirim."));
        }).setNegativeButton("TUTUP",null).show();
    }

    private void listenHomeSchedule(){
        db.collection("tournaments").orderBy("dateTime").limit(1).get().addOnSuccessListener(s->{if(s.isEmpty())return;DocumentSnapshot d=s.getDocuments().get(0);card("JADWAL BERIKUTNYA",(d.getString("title")==null?"Pertandingan":d.getString("title"))+"\n"+d.getString("dateTime"));});
    }
    private void listenHomeWinner(){
        db.collection("winners").orderBy("declaredAt",Query.Direction.DESCENDING).limit(1).get().addOnSuccessListener(s->{if(s.isEmpty())card("JUARA TERBARU","Belum ada pemenang yang diumumkan.");else card("JUARA 1",s.getDocuments().get(0).getString("teamName"));});
    }

    private void signIn(){if(googleClient==null){toast("Konfigurasi Firebase Google belum dipasang.");return;}startActivityForResult(googleClient.getSignInIntent(),RC_SIGN_IN);}
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);if(requestCode==RC_INSTALL_PERMISSION){installDownloadedApk();return;}if(requestCode!=RC_SIGN_IN)return;
        try{GoogleSignInAccount a=GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException.class);
            AuthCredential c=GoogleAuthProvider.getCredential(a.getIdToken(),null);
            auth.signInWithCredential(c).addOnSuccessListener(x->{loadAccount();toast("Berhasil masuk.");}).addOnFailureListener(e->toast("Login gagal: "+e.getMessage()));
        }catch(Exception e){toast("Login dibatalkan atau gagal.");}
    }

    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        setIntent(intent);
        handleUpdatePush(intent);
    }

    private void handleUpdatePush(Intent intent){
        if(intent==null || !intent.getBooleanExtra("zora_app_update",false))return;
        String version=intent.getStringExtra("update_version");
        String notes=intent.getStringExtra("update_notes");
        String url=intent.getStringExtra("update_url");
        int code=intent.getIntExtra("update_code",0);
        if(code<=BuildConfig.VERSION_CODE || url==null || url.trim().isEmpty())return;
        new AlertDialog.Builder(this)
            .setTitle("APA YANG BARU? • ZORA FT "+(version==null?"":version))
            .setMessage("Versi baru sudah tersedia.\\n\\nCatatan pembaruan:\\n"+(notes==null?"Peningkatan aplikasi.":notes))
            .setCancelable(false)
            .setPositiveButton("UPDATE SEKARANG",(d,w)->downloadUpdate(url,version==null?"Terbaru":version))
            .setNegativeButton("NANTI",(d,w)->getIntent().removeExtra("zora_app_update"))
            .show();
        intent.removeExtra("zora_app_update");
    }

    private void checkUpdate(){ checkUpdate(false); }

    private void checkUpdate(boolean silent){
        if(!silent)toast("Memeriksa pembaruan...");
        new Thread(()->{try{
            java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL("https://raw.githubusercontent.com/zora34831-kink/zora-ft/main/update.json").openConnection();
            c.setConnectTimeout(10000);c.setReadTimeout(10000);
            int status=c.getResponseCode();if(status!=200)throw new Exception("HTTP "+status);
            java.io.BufferedReader r=new java.io.BufferedReader(new java.io.InputStreamReader(c.getInputStream(),"UTF-8"));
            StringBuilder b=new StringBuilder();String line;while((line=r.readLine())!=null)b.append(line);r.close();c.disconnect();
            org.json.JSONObject j=new org.json.JSONObject(b.toString());
            String v=j.optString("version","1.0.0"),notes=j.optString("notes","Tidak ada catatan."),url=j.optString("download_url","");
            int latestCode=j.optInt("version_code",0);boolean available=latestCode>BuildConfig.VERSION_CODE;
            runOnUiThread(()->{
                String message=available?"Pembaruan tersedia.\nVersi terbaru: "+v:"ZORA FT sudah menggunakan versi terbaru.\nVersi terpasang: "+BuildConfig.VERSION_NAME;
                message+="\n\nCatatan pembaruan:\n"+notes;
                AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle(available?"Pembaruan tersedia":"Tidak ada pembaruan").setMessage(message);
                if(available&&!url.isEmpty())dialog.setPositiveButton("UPDATE SEKARANG",(d,w)->downloadUpdate(url,v));
                if(available&&url.isEmpty())message+="\\n\\nFile APK belum tersedia di server pembaruan.";
                dialog.setNegativeButton(available?"NANTI":"TUTUP",null);
                if(!silent || available)dialog.show();
            });
        }catch(Exception e){runOnUiThread(()->toast("Tidak dapat memeriksa pembaruan. Coba lagi nanti."));}}).start();
    }

    private void registerDownloadReceiver(){
        downloadReceiver=new BroadcastReceiver(){
            @Override public void onReceive(Context context,Intent intent){
                long id=intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID,-1L);
                if(id!=pendingDownloadId)return;
                DownloadManager dm=(DownloadManager)getSystemService(DOWNLOAD_SERVICE);
                DownloadManager.Query q=new DownloadManager.Query().setFilterById(id);
                try(Cursor cursor=dm.query(q)){
                    if(cursor!=null&&cursor.moveToFirst()){
                        int status=cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                        if(status==DownloadManager.STATUS_SUCCESSFUL){
                            downloadedApkUri=dm.getUriForDownloadedFile(id);
                            if(downloadedApkUri!=null)installDownloadedApk();
                            else toast("APK selesai diunduh, tetapi file tidak dapat dibuka.");
                        }else{
                            int reason=cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                            toast("Unduhan pembaruan gagal. Kode: "+reason);
                        }
                    }
                }catch(Exception e){toast("Tidak dapat memproses hasil unduhan.");}
            }
        };
        IntentFilter filter=new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(downloadReceiver,filter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(downloadReceiver,filter);
    }

    private void downloadUpdate(String url,String version){
        try{
            DownloadManager dm=(DownloadManager)getSystemService(DOWNLOAD_SERVICE);
            DownloadManager.Request request=new DownloadManager.Request(Uri.parse(url));
            request.setTitle("ZORA FT "+version);
            request.setDescription("Mengunduh pembaruan aplikasi...");
            request.setMimeType("application/vnd.android.package-archive");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,"ZORA-FT-update.apk");
            pendingDownloadId=dm.enqueue(request);
            toast("Unduhan pembaruan dimulai. Lihat notifikasi untuk progresnya.");
        }catch(Exception e){toast("Tidak dapat memulai unduhan. Periksa tautan pembaruan.");}
    }

    private void installDownloadedApk(){
        if(downloadedApkUri==null)return;
        if(Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){
            new AlertDialog.Builder(this).setTitle("Izinkan pemasangan")
                .setMessage("Izinkan ZORA FT memasang pembaruan dari sumber ini. Android tetap akan meminta konfirmasi sebelum memasang APK.")
                .setPositiveButton("BUKA PENGATURAN",(d,w)->{
                    Intent i=new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:"+getPackageName()));
                    startActivityForResult(i,RC_INSTALL_PERMISSION);
                }).setNegativeButton("NANTI",null).show();
            return;
        }
        try{
            Intent install=new Intent(Intent.ACTION_VIEW);
            install.setDataAndType(downloadedApkUri,"application/vnd.android.package-archive");
            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(install);
        }catch(Exception e){toast("Pemasang Android tidak dapat dibuka. APK tersimpan di folder Download.");}
    }

    private void infoDialog(){new AlertDialog.Builder(this).setTitle("Tentang ZORA FT").setMessage("ZORA FT\nAplikasi turnamen Free Fire Clash Squad.\nPengembang: Zora Dev\nVersi: 1.0.0\n\nChat, jadwal, dan klasemen menggunakan layanan daring.").setPositiveButton("TUTUP",null).show();}
    private TextView button(String s){TextView b=new TextView(this);b.setText(s);b.setTextColor(light?Color.WHITE:Color.BLACK);b.setTextSize(13);b.setTypeface(null,1);b.setGravity(17);b.setPadding(18,14,18,14);b.setBackground(round(fg,18,stroke));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,12,0,0);b.setLayoutParams(lp);return b;}
    private EditText edit(String hint){EditText e=new EditText(this);e.setSingleLine(false);e.setHint(hint);e.setTextColor(fg);e.setHintTextColor(muted);e.setPadding(12,10,12,10);return e;}
    private void card(String h,String d){LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(17,16,17,16);box.setBackground(round(panel,22,stroke));
        TextView a=new TextView(this);a.setText(h==null?"":h);a.setTextColor(fg);a.setTextSize(12);a.setTypeface(null,1);
        TextView b=new TextView(this);b.setText(d==null?"":d);b.setTextColor(muted);b.setTextSize(14);b.setPadding(0,8,0,0);box.addView(a);box.addView(b);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,12,0,0);body.addView(box,lp);}
    private void text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,1);t.setPadding(0,8,0,5);body.addView(t);}
    private GradientDrawable round(int color,int radius,int border){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);d.setStroke(1,border);return d;}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    @Override protected void onDestroy(){super.onDestroy();if(downloadReceiver!=null){try{unregisterReceiver(downloadReceiver);}catch(Exception ignored){}}if(chatListener!=null)chatListener.remove();if(scheduleListener!=null)scheduleListener.remove();if(rankListener!=null)rankListener.remove();if(groupListener!=null)groupListener.remove();}
}
