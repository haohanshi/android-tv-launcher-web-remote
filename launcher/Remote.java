package local.qing.tvhome;
import android.app.*;
import android.content.*;
import android.media.AudioManager;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import java.security.SecureRandom;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class Remote extends Activity {
 static volatile String address="",pin="",status="正在连接…";
 static volatile boolean active;
 static volatile long generation;
 static volatile Remote visible;
 Handler h=new Handler(Looper.getMainLooper());
 TextView title,where,number; Button toggle;
 TextView label(LinearLayout p,int size,int color,int height){
  TextView t=new TextView(this);t.setGravity(Gravity.CENTER);t.setTextSize(size);t.setTextColor(color);p.addView(t,-1,height);return t;}
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("remote",0);}
 static void auto(Context c){if(prefs(c).getBoolean("enabled",true)&&!active)c.startForegroundService(new Intent(c,Server.class));}
 public static class Start extends BroadcastReceiver{
  public void onReceive(Context c,Intent i){auto(c);}
 }
 void begin(){prefs(this).edit().putBoolean("enabled",true).apply();auto(this);}
 void stopRemote(){prefs(this).edit().clear().putBoolean("enabled",false).commit();stopService(new Intent(this,Server.class));}
 public void onCreate(Bundle b){
  super.onCreate(b);LinearLayout p=new LinearLayout(this);p.setOrientation(1);p.setBackgroundColor(0xff0f202a);p.setGravity(Gravity.CENTER);setContentView(p);
  label(p,32,0xffabf4dc,72).setText("网页遥控器");
  title=label(p,20,0xffccdae5,54);
  where=label(p,34,0xffffffff,74);
  number=label(p,46,0xffabf4dc,96);
  label(p,18,0xffb0c4ce,56).setText("仅限可信局域网   ·   关闭服务将清除配对");
  LinearLayout row=new LinearLayout(this);p.addView(row);
  Button back=new Button(this);back.setText("返回桌面");back.setOnClickListener(v->{startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME));finish();});row.addView(back,205,64);
  toggle=new Button(this);row.addView(toggle,205,64);toggle.setOnClickListener(v->{if(active)stopRemote();else begin();});
  back.requestFocus();auto(this);if(!prefs(this).getBoolean("enabled",true))status="服务已关闭";
 }
 Runnable tick=new Runnable(){public void run(){
 if(!title.getText().toString().equals(status))title.setText(status);if(!where.getText().toString().equals(address))where.setText(address);String code=pin.isEmpty()?"":"配对码   "+pin;if(!number.getText().toString().equals(code))number.setText(code);
 String btn=active?"关闭并清除配对":"启动服务";if(!toggle.getText().toString().equals(btn))toggle.setText(btn);h.postDelayed(this,650);}};
 public void onResume(){super.onResume();visible=this;h.post(tick);}
 public void onPause(){visible=null;h.removeCallbacks(tick);super.onPause();}
 public static class Server extends Service {
  ServerSocket sock; SecureRandom random=new SecureRandom();
  ThreadPoolExecutor pool=new ThreadPoolExecutor(3,3,10,TimeUnit.SECONDS,new ArrayBlockingQueue<Runnable>(8));
  String host,token; AudioManager audio;byte[] html;int failures;long locked;long id;
  volatile String temporary="";volatile long expires;long nextPrompt;
  Handler main=new Handler(Looper.getMainLooper());
  void prompt(String code){
   if(id!=generation||!code.equals(temporary)||SystemClock.elapsedRealtime()>=expires)return;
   Toast.makeText(this,"网页遥控器配对码  "+code.substring(0,3)+" "+code.substring(3),Toast.LENGTH_LONG).show();
  }
  public IBinder onBind(Intent i){return null;}
  public void onCreate(){
   super.onCreate();id=++generation;active=true;
   NotificationManager n=getSystemService(NotificationManager.class);
   n.createNotificationChannel(new NotificationChannel("web","遥控服务",NotificationManager.IMPORTANCE_LOW));
   startForeground(19,new Notification.Builder(this,"web").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("网页遥控器正在运行").setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Remote.class),PendingIntent.FLAG_IMMUTABLE)).build());
   audio=getSystemService(AudioManager.class);new Thread(this::serve).start();
  }
  public int onStartCommand(Intent i,int f,int j){return START_STICKY;}
  public void onDestroy(){generation++;active=false;address="";pin="";status="服务已关闭";try{if(sock!=null)sock.close();}catch(Exception e){}pool.shutdownNow();super.onDestroy();}
  void serve(){
   while(id==generation){
   try{
    InetAddress ip=null;
    for(String nic:new String[]{"eth0","wlan0"}){
     NetworkInterface net=NetworkInterface.getByName(nic);if(net==null)continue;
     for(InetAddress a:Collections.list(net.getInetAddresses()))if(a instanceof Inet4Address&&a.isSiteLocalAddress())ip=a;
     if(ip!=null)break;
    }
    if(ip==null)throw new IOException();
    try(InputStream stream=getAssets().open("index.html")){ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] buf=new byte[4096];int k;while((k=stream.read(buf))>0)o.write(buf,0,k);html=o.toByteArray();}
    host=ip.getHostAddress()+":8080";
    token=prefs(this).getString("browser",null);
    if(token==null){token=UUID.randomUUID().toString();if(id==generation)prefs(this).edit().putString("browser",token).commit();}
    sock=new ServerSocket();sock.setReuseAddress(true);sock.bind(new InetSocketAddress(ip,8080));
    if(generation!=id){sock.close();return;}
    pin=String.format(Locale.US,"%06d",random.nextInt(1000000));address="http://"+host;
    status="请在同一网络的手机或电脑浏览器中打开";
    sock.setSoTimeout(10000);
    while(id==generation&&!sock.isClosed()){
     Socket s;
     try{s=sock.accept();}catch(SocketTimeoutException e){
      if(NetworkInterface.getByInetAddress(ip)==null)throw new IOException();
      continue;
     }try{pool.execute(()->handle(s));}catch(RejectedExecutionException e){s.close();}
    }
   }catch(Exception e){
    if(id!=generation)return;
    status="正在等待局域网连接…";address="";pin="";
    try{if(sock!=null)sock.close();Thread.sleep(4000);}catch(Exception ignored){}
   }
   }
  }
  void reply(Socket s,int code,String type,byte[] data)throws IOException{
   OutputStream out=s.getOutputStream();
   out.write(("HTTP/1.1 "+code+(code==200?" OK":" Error")+"\r\nContent-Type: "+type+"; charset=utf-8\r\nCache-Control: no-store\r\nX-Frame-Options: DENY\r\nX-Content-Type-Options: nosniff\r\nContent-Security-Policy: default-src 'self'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; frame-ancestors 'none'\r\nConnection: close\r\nContent-Length: "+data.length+"\r\n\r\n").getBytes("US-ASCII"));out.write(data);out.flush();
  }
  void send(Socket s,int code,String text)throws IOException{reply(s,code,"text/plain",text.getBytes(StandardCharsets.UTF_8));}
  void handle(Socket client){
   try(Socket s=client){
    if(!s.getInetAddress().isSiteLocalAddress())return;
    s.setSoTimeout(2500);InputStream in=new BufferedInputStream(s.getInputStream());
    StringBuilder b=new StringBuilder();while(b.length()<8192){int c=in.read();if(c<0)return;b.append((char)c);if(c==10&&b.length()>=4&&b.substring(b.length()-4).equals("\r\n\r\n"))break;}
    if(b.length()>=8192)return;
    String[] lines=b.toString().split("\r\n");String[] req=lines[0].split(" ");Map<String,String> m=new HashMap<>();
    for(String line:lines){int i=line.indexOf(':');if(i>0)m.put(line.substring(0,i).toLowerCase(Locale.US),line.substring(i+1).trim());}
    if(!host.equals(m.get("host"))||id!=generation){send(s,403,"");return;}
    if(req[0].equals("GET")&&req[1].equals("/")){reply(s,200,"text/html",html);return;}
    if(!req[0].equals("POST")||!("http://"+host).equals(m.get("origin"))){send(s,403,"");return;}
    String auth=m.get("x-remote");
    if(req[1].equals("/show-code")&&"display".equals(auth)){
     synchronized(this){
      long now=SystemClock.elapsedRealtime();
      if(now<nextPrompt||now<locked){send(s,429,"请稍后再试");return;}
      if(temporary.isEmpty()||expires-now<20000){
       do{temporary=String.format(Locale.US,"%06d",random.nextInt(1000000));}while(temporary.equals(pin));
       expires=now+90000;
      }
      String code=temporary;nextPrompt=now+15000;
      main.post(()->prompt(code));main.postDelayed(()->prompt(code),3700);
      send(s,200,String.valueOf((expires-now)/1000));return;
     }
    }
    if(req[1].equals("/pair")){
     synchronized(this){
      if(SystemClock.elapsedRealtime()<locked){send(s,429,"");return;}
      boolean oneTime=!temporary.isEmpty()&&temporary.equals(auth)&&SystemClock.elapsedRealtime()<expires;
      if(!oneTime&&(pin.isEmpty()||!pin.equals(auth))){if(++failures>=5){locked=SystemClock.elapsedRealtime()+30000;failures=0;}send(s,401,"");return;}
      if(oneTime){temporary="";expires=0;}failures=0;send(s,200,token);return;
     }
    }
    if(!token.equals(auth)||generation!=id){send(s,401,"");return;}
    send(s,200,action(req[1]));
   }catch(Exception ignored){}
  }
  String navigate(int k)throws Exception{
   CountDownLatch done=new CountDownLatch(1);String[] result={"请先返回桌面"};
   new Handler(Looper.getMainLooper()).post(()->{
    Remote r=visible;
    if(r!=null&&r.hasWindowFocus()){
     View f=r.getCurrentFocus();
     if(k==4)r.finish();
     else if(f!=null&&k==23){if(f==r.toggle){result[0]="请使用电视遥控器关闭服务";done.countDown();return;}f.performClick();}
     else if(f!=null){View next=f.focusSearch(new int[]{View.FOCUS_UP,View.FOCUS_DOWN,View.FOCUS_LEFT,View.FOCUS_RIGHT}[k-19]);if(next!=null)next.requestFocus();}
     result[0]="已连接";done.countDown();return;
    }
    Home h=Home.visible;
    if(h!=null){h.move(k);result[0]="已连接";}
    else try{result[0]=FocusNav.navigate(k);}catch(RuntimeException unavailable){result[0]="请稍后重试";}
    done.countDown();
   });
   done.await(1500,TimeUnit.MILLISECONDS);return result[0];
  }
  synchronized String action(String path)throws Exception{
   int music=AudioManager.STREAM_MUSIC;
   switch(path){
    case "/nav-up":return navigate(19);
    case "/nav-down":return navigate(20);
    case "/nav-left":return navigate(21);
    case "/nav-right":return navigate(22);
    case "/ok":return navigate(23);
    case "/back":return navigate(4);
    case "/up":case "/down":case "/mute":
     audio.adjustStreamVolume(music,path.equals("/up")?1:path.equals("/down")?-1:AudioManager.ADJUST_TOGGLE_MUTE,AudioManager.FLAG_SHOW_UI);Thread.sleep(150);break;
    case "/tv":startActivity(new Intent(this,Home.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("picker",true));return "请用上下键选择信号源";
    case "/source0":case "/source1":case "/source2":case "/source3":case "/source4":
     int idx=path.charAt(7)-48;
     try{startActivity(Home.source(idx));return "已发送切换请求 · "+Home.inputs[idx];}catch(Exception ex){return "无法切换信号源";}
    case "/home":case "/air":
     Intent i=path.equals("/home")?new Intent(this,Home.class):getPackageManager().getLaunchIntentForPackage(path.equals("/air")?"app.airshow.tv":"com.hisilicon.tvui");
     if(i==null)return "无法打开应用";
     startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return "已发送打开请求";
    case "/state":break;
    default:return "未知命令";
   }
   return audio.getStreamVolume(music)+","+audio.getStreamMaxVolume(music)+","+audio.isStreamMute(music);
  }
 }
}
