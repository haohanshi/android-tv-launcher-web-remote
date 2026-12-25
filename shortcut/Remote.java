package local.qing.web;
import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.*;
public class Remote extends Activity {
 public void onCreate(Bundle b){
  super.onCreate(b);
  try {startActivity(new Intent().setClassName("local.qing.tvhome","local.qing.tvhome.Remote").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
  catch(ActivityNotFoundException e){Toast.makeText(this,"请先安装新版清简桌面",Toast.LENGTH_LONG).show();}
  finish();
 }
}
