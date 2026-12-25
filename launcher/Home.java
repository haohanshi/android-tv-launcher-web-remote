package local.qing.tvhome;
import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.content.*;
import android.content.pm.*;
import java.util.*;

public class Home extends Activity {
 FrameLayout root;float scale;View first;
 String[] names={"信号源","苹果投屏","文件管理","系统设置","网页遥控器","网络媒体","应用商店","全部应用"};
 String[] packages={"com.hisilicon.tvui","app.airshow.tv","com.hisilicon.explorer","com.android.tv.settings","local.qing.web","com.hisilicon.dlna.dmp","com.dangbei.mimir.lightos.appstore",""};
 int[] colors={0xff235e68,0xff305284,0xff725433,0xff4a5069,0xff24605b,0xff393e60,0xff493e59,0xff293e4b};
 int dp(float n){return Math.round(n*scale);}
 void put(View v,int x,int y,int w,int h){
 FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(dp(w),dp(h));p.leftMargin=dp(x);p.topMargin=dp(y);root.addView(v,p);}
 void text(TextView v,int size,int color){v.setTextSize(0,dp(size));v.setTextColor(color);v.setGravity(Gravity.CENTER_VERTICAL);}
 void label(String t,int x,int y,int w,int h,int size,int color){TextView v=new TextView(this);text(v,size,color);v.setText(t);put(v,x,y,w,h);}
 public void onCreate(Bundle b){
 super.onCreate(b);scale=getResources().getDisplayMetrics().widthPixels/1280f;
 root=new FrameLayout(this);root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff152f3a,0xff101926,0xff0c121c}));setContentView(root);
 label("我的电视",82,65,350,62,41,Color.WHITE);
 TextClock clock=new TextClock(this);text(clock,32,Color.WHITE);clock.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);clock.setFormat12Hour("HH:mm");clock.setFormat24Hour("HH:mm");put(clock,1020,64,178,62);
 TextClock date=new TextClock(this);text(date,19,0xffacc6cc);date.setFormat12Hour("M月d日  EEEE");date.setFormat24Hour("M月d日  EEEE");date.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);put(date,720,68,354,56);
 for(int i:new int[]{0,1,4,2,3,7}){final int n=i;View tile=new Tile(i);tile.setFocusable(true);tile.setOnClickListener(v->{if(n==0)sources();else if(n==7)apps();else if(n==4)startActivity(new Intent(this,Remote.class));else launch(packages[n]);});tile.setContentDescription(names[i]);if(i<2)put(tile,82+i*568,169,548,196);else put(tile,82+(i==4?0:i==7?3:i-1)*284,386,264,176);if(i==0)first=tile;}
 label("方向键选择     ·     确认键打开",82,600,700,50,18,0xffabc1ca);
 first.requestFocus();
 checkPicker(getIntent());
 }
 void checkPicker(Intent i){if(i.getBooleanExtra("picker",false)){i.removeExtra("picker");root.post(this::sources);}}
 protected void onNewIntent(Intent i){super.onNewIntent(i);checkPicker(i);}
 static final String[] inputs={"HDMI 1（高清 1）","HDMI 2（高清 2）","AV 1（视频 1）","AV 2（视频 2）","多媒体"};
 static Intent source(int index){
  int id=new int[]{9,10,3,4,13}[index];
  Intent i=new Intent().setFlags(0x10030000).putExtra("SourceName",id);
  if(id==13)return i.setClassName("com.hisilicon.explorer","com.hisilicon.explorer.activity.TabBarExample");
  return i.setClassName("com.hisilicon.tvui","com.hisilicon.tvui.MainActivity");
 }
 void sources(){
  if(dialog!=null&&dialog.isShowing())dialog.dismiss();
  dialog=new AlertDialog.Builder(this).setTitle("选择信号源").setItems(inputs,(d,k)->{
   try{startActivity(source(k));}catch(Exception e){Toast.makeText(this,"无法切换信号源",Toast.LENGTH_SHORT).show();}
  }).show();
 }
 AlertDialog dialog;
 static Home visible;
 void move(int k){
  if(k!=4&&(k<19||k>23))return;
  if(dialog!=null&&dialog.isShowing()){
   if(k==4)dialog.dismiss();
   else {
    ListView l=dialog.getListView();int pos=Math.max(0,l.getSelectedItemPosition());
    if(k==23)l.performItemClick(l.getSelectedView(),pos,l.getItemIdAtPosition(pos));
    else if(k==19||k==20)l.setSelection(Math.max(0,Math.min(l.getCount()-1,pos+(k==19?-1:1))));
   }
   return;
  }
  if(!hasWindowFocus())return;
  View f=getCurrentFocus();
  if(k==4||f==null)first.requestFocus();
  else if(k==23)f.performClick();
  else {View next=f.focusSearch(new int[]{View.FOCUS_UP,View.FOCUS_DOWN,View.FOCUS_LEFT,View.FOCUS_RIGHT}[k-19]);if(next!=null)next.requestFocus();}
  
 }
 public void onResume(){super.onResume();visible=this;Remote.auto(this);}
 public void onPause(){visible=null;super.onPause();}
 public void onBackPressed(){first.requestFocus();}
 void launch(String pkg){
 try{Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i==null)i=getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
 if(i==null)throw new ActivityNotFoundException();startActivity(i);}
 catch(Exception e){Toast.makeText(this,"暂时无法打开此应用",Toast.LENGTH_SHORT).show();}}
 void apps(){
 Map<String,String> list=new TreeMap<>();
 for(String cat:new String[]{Intent.CATEGORY_LAUNCHER,Intent.CATEGORY_LEANBACK_LAUNCHER})
 for(ResolveInfo r:getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(cat),0)){
 String id=r.activityInfo.packageName;if(id.equals("com.android.traceur"))continue;
 list.put(id.equals("local.qing.web")?"网页遥控器":id.equals("com.dangbei.mimir.lightos.launcher")?"原版桌面":r.loadLabel(getPackageManager()).toString(),id);}
 String[] a=list.keySet().toArray(new String[0]);dialog=new AlertDialog.Builder(this).setTitle("全部应用").setItems(a,(d,k)->launch(list.get(a[k]))).show();}
 class Tile extends View{
 int n;Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 Tile(int i){super(Home.this);n=i;p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
 void box(Canvas c,float x,float y,float w,float h,float r){c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
 void line(Canvas c,float a,float b,float x,float y){c.drawLine(a,b,x,y,p);}
 protected void onFocusChanged(boolean f,int d,Rect r){super.onFocusChanged(f,d,r);invalidate();}
 protected void onDraw(Canvas c){
 c.scale(scale,scale);boolean f=isFocused();p.setStyle(Paint.Style.FILL);p.setColor(f?0xffd3f7ed:colors[n]);box(c,1,1,getWidth()/scale-2,getHeight()/scale-2,18);
 p.setColor(f?0xff102e32:0xffffffff);p.setTextSize(n<2?30:25);c.drawText(names[n],26,n<2?154:140,p);if(n<2){p.setTextSize(18);p.setTextAlign(Paint.Align.RIGHT);c.drawText(n==0?"HDMI / AV":"AirShow",517,152,p);p.setTextAlign(Paint.Align.LEFT);}
 p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.5f);c.translate(28,30);
 switch(n){
 case 0:box(c,0,2,49,33,5);line(c,15,43,34,43);break;
 case 1:box(c,0,0,48,32,4);p.setStyle(Paint.Style.FILL);Path path=new Path();path.moveTo(24,22);path.lineTo(7,44);path.lineTo(41,44);path.close();c.drawPath(path,p);break;
 case 2:box(c,0,9,48,32,5);line(c,2,9,2,2);line(c,2,2,18,2);line(c,18,2,25,9);break;
 case 3:for(int j=0;j<3;j++){int x=j==1?31:14,y=6+j*16;line(c,1,y,x-6,y);line(c,x+6,y,46,y);c.drawCircle(x,y,5,p);}break;
 case 4:box(c,4,0,27,46,6);c.drawCircle(17.5f,15,7,p);line(c,14,36,21,36);break;
 case 5:c.drawCircle(22,22,21,p);c.drawOval(13,1,31,43,p);line(c,1,22,43,22);break;
 case 6:box(c,2,12,40,31,4);c.drawArc(12,0,32,24,180,180,false,p);break;
 case 7:for(int i=0;i<4;i++)box(c,i%2*25,i/2*25,16,16,3);break;
 }
 }
 }
}
