package local.qing.web;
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
 void begin(){startForegroundService(new Intent(this,Server.class));}
 public void onCreate(Bundle b){
  super.onCreate(b);LinearLayout p=new LinearLayout(this);p.setOrientation(1);p.setBackgroundColor(0xff0f202a);p.setGravity(Gravity.CENTER);setContentView(p);
  label(p,32,0xffabf4dc,72).setText("网页遥控器");
  title=label(p,20,0xffccdae5,54);
  where=label(p,34,0xffffffff,74);
  number=label(p,46,0xffabf4dc,96);
  label(p,18,0xffb0c4ce,56).setText("仅限可信局域网   ·   返回桌面后仍可使用");
  LinearLayout row=new LinearLayout(this);p.addView(row);
  Button back=new Button(this);back.setText("返回桌面");back.setOnClickListener(v->{startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME));finish();});row.addView(back,205,64);
  toggle=new Button(this);row.addView(toggle,205,64);toggle.setOnClickListener(v->{if(active)stopService(new Intent(this,Server.class));else begin();});
  back.requestFocus();begin();
 }
 Runnable tick=new Runnable(){public void run(){
 if(!title.getText().toString().equals(status))title.setText(status);if(!where.getText().toString().equals(address))where.setText(address);String code=pin.isEmpty()?"":"配对码   "+pin;if(!number.getText().toString().equals(code))number.setText(code);
 String btn=active?"关闭服务":"启动服务";if(!toggle.getText().toString().equals(btn))toggle.setText(btn);h.postDelayed(this,650);}};
 public void onResume(){super.onResume();visible=this;h.post(tick);}
 public void onPause(){visible=null;h.removeCallbacks(tick);super.onPause();}
 public static class Server extends Service {
  ServerSocket sock; SecureRandom random=new SecureRandom();
  ThreadPoolExecutor pool=new ThreadPoolExecutor(3,3,10,TimeUnit.SECONDS,new ArrayBlockingQueue<Runnable>(8));
  String host,token; AudioManager audio;byte[] html;int failures;long locked;long id;
  public IBinder onBind(Intent i){return null;}
  public void onCreate(){
   super.onCreate();id=++generation;active=true;
   NotificationManager n=getSystemService(NotificationManager.class);
   n.createNotificationChannel(new NotificationChannel("web","遥控服务",NotificationManager.IMPORTANCE_LOW));
   startForeground(19,new Notification.Builder(this,"web").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("网页遥控器正在运行").setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Remote.class),PendingIntent.FLAG_IMMUTABLE)).build());
   audio=getSystemService(AudioManager.class);new Thread(this::serve).start();
  }
  public int onStartCommand(Intent i,int f,int j){return START_NOT_STICKY;}
  public void onDestroy(){generation++;active=false;address="";pin="";status="服务已关闭";try{if(sock!=null)sock.close();}catch(Exception e){}pool.shutdownNow();super.onDestroy();}
  void serve(){
   try{
    InetAddress ip=null;
    for(String nic:new String[]{"eth0","wlan0"}){
     NetworkInterface net=NetworkInterface.getByName(nic);if(net==null)continue;
     for(InetAddress a:Collections.list(net.getInetAddresses()))if(a instanceof Inet4Address&&a.isSiteLocalAddress())ip=a;
     if(ip!=null)break;
    }
    if(ip==null)throw new IOException();
    try(InputStream stream=getAssets().open("index.html")){ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] buf=new byte[4096];int k;while((k=stream.read(buf))>0)o.write(buf,0,k);html=o.toByteArray();}
    host=ip.getHostAddress()+":8080";token=UUID.randomUUID().toString();
    sock=new ServerSocket();sock.setReuseAddress(true);sock.bind(new InetSocketAddress(ip,8080));
    if(generation!=id){sock.close();return;}
    pin=String.format(Locale.US,"%06d",random.nextInt(1000000));address="http://"+host;
    status="请在同一网络的手机或电脑浏览器中打开";
    while(!sock.isClosed()){
     Socket s=sock.accept();try{pool.execute(()->handle(s));}catch(RejectedExecutionException e){s.close();}
    }
   }catch(Exception e){if(id==generation){status="无法启动，请检查网络并重启服务";address="";pin="";}}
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
    if(req[1].equals("/pair")){
     synchronized(this){
      if(SystemClock.elapsedRealtime()<locked){send(s,429,"");return;}
      if(pin.isEmpty()||!pin.equals(auth)){if(++failures>=5){locked=SystemClock.elapsedRealtime()+30000;failures=0;}send(s,401,"");return;}
      failures=0;send(s,200,token);return;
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
     else if(f!=null&&k==23)f.performClick();
     else if(f!=null){View next=f.focusSearch(new int[]{View.FOCUS_UP,View.FOCUS_DOWN,View.FOCUS_LEFT,View.FOCUS_RIGHT}[k-19]);if(next!=null)next.requestFocus();}
     result[0]="已连接";done.countDown();return;
    }
    sendOrderedBroadcast(new Intent("local.qing.web.KEY").setPackage("local.qing.tvhome").putExtra("key",k),null,
     new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(getResultCode()==1)result[0]="已连接";done.countDown();}},null,0,null,null);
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
    case "/home":case "/air":case "/tv":
     Intent i=path.equals("/home")?new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME):getPackageManager().getLaunchIntentForPackage(path.equals("/air")?"app.airshow.tv":"com.hisilicon.tvui");
     if(i==null)return "无法打开应用";
     startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return "已发送打开请求";
    case "/state":break;
    default:return "未知命令";
   }
   return audio.getStreamVolume(music)+","+audio.getStreamMaxVolume(music)+","+audio.isStreamMute(music);
  }
 }
}
