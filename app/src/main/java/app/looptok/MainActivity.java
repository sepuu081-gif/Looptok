package app.looptok;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.media.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;

public class MainActivity extends Activity {
    final int bg=0xff101118, card=0xff202231, accent=0xffa8f5d6, muted=0xffa0a3b1;
    JSONArray songs=new JSONArray(); boolean favorites=false; String pending=""; LinearLayout root,list; TextView now; Button toggle,repeat; SeekBar seek; Handler handler=new Handler(); boolean dragging=false;
    int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    public void onCreate(Bundle b){super.onCreate(b);try{songs=new JSONArray(getPreferences(0).getString("songs","[]"));}catch(Exception ignored){}getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);draw();receive(getIntent());handler.post(tick);}
    protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);receive(i);}
    void persist(){getPreferences(0).edit().putString("songs",songs.toString()).apply();}
    GradientDrawable shape(int c){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(16));return d;}
    TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(accent);b.setBackground(shape(card));b.setOnClickListener(v->r.run());return b;}
    LinearLayout stack(){LinearLayout a=new LinearLayout(this);a.setOrientation(1);return a;}
    MusicUi ui;
    void draw(){if(ui==null)ui=new MusicUi(this);ui.draw();}
    void render(){if(ui!=null)ui.render();}
    void menu(int index,JSONObject s){new AlertDialog.Builder(this).setItems(new String[]{"Rename","Delete"},(d,w)->{if(w==0){EditText e=new EditText(this);e.setText(s.optString("title"));new AlertDialog.Builder(this).setTitle("Song name").setView(e).setPositiveButton("Save",(a,b)->{try{s.put("title",e.getText().toString());persist();render();}catch(Exception ignored){}}).setNegativeButton("Cancel",null).show();}else new AlertDialog.Builder(this).setMessage("Delete this saved song?").setPositiveButton("Delete",(a,b)->{String p=s.optString("path");if(!p.isEmpty()){if(p.equals(PlayerService.path))stopService(new Intent(this,PlayerService.class));new File(p).delete();}songs.remove(index);persist();render();}).setNegativeButton("Cancel",null).show();}).show();}
    void play(JSONObject s){Intent i=new Intent(this,PlayerService.class).setAction("play").putExtra("path",s.optString("path")).putExtra("title",s.optString("title"));startForegroundService(i);}
    void command(String a){startService(new Intent(this,PlayerService.class).setAction(a));}
    final Runnable tick=new Runnable(){public void run(){refresh();handler.postDelayed(this,350);}};
    void refresh(){if(ui!=null)ui.refresh();}
    void addSource(){new AlertDialog.Builder(this).setTitle("Add audio").setItems(new String[]{"Import audio or video file","Paste downloadable media URL"},(d,w)->{if(w==0){pending="";pick();}else{EditText e=new EditText(this);e.setSingleLine(true);e.setHint("https://...");new AlertDialog.Builder(this).setTitle("Media link").setView(e).setPositiveButton("Extract",(x,y)->openLink(e.getText().toString().trim())).setNegativeButton("Cancel",null).show();}}).show();}
    void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"audio/*","video/*"});startActivityForResult(i,12);}
    protected void onActivityResult(int r,int c,Intent data){super.onActivityResult(r,c,data);if(r==12&&c==RESULT_OK&&data!=null)importFile(data.getData());}
    void receive(Intent i){if(i==null||!Intent.ACTION_SEND.equals(i.getAction()))return;setIntent(new Intent(this,MainActivity.class));Uri u=i.getParcelableExtra(Intent.EXTRA_STREAM);if(u!=null){pending="";importFile(u);return;}String txt=i.getStringExtra(Intent.EXTRA_TEXT);if(txt==null)return;java.util.regex.Matcher m=java.util.regex.Pattern.compile("https?://[^\\s]+",java.util.regex.Pattern.CASE_INSENSITIVE).matcher(txt);if(!m.find())return;String link=m.group();if(!MediaDownload.isTikTok(link)){downloadLink(link);return;}try{JSONObject s=new JSONObject();s.put("title","TikTok song "+(songs.length()+1));s.put("url",link);s.put("path","");s.put("favorite",false);songs.put(s);persist();render();openLink(link);}catch(Exception ignored){}}
    void openLink(String url){if(!MediaDownload.isTikTok(url)){downloadLink(url);return;}new AlertDialog.Builder(this).setTitle("Audio only").setMessage("TikTok shares a post link, not a downloadable audio file. Use TikTok's Save video option when available, then attach the saved video to extract only its audio.").setPositiveButton("Attach saved video",(d,w)->{pending=url;pick();}).setNegativeButton("Later",null).show();}
    void downloadLink(String url){
        if(!url.startsWith("https://")){Toast.makeText(this,"Use a public HTTPS media link",Toast.LENGTH_LONG).show();return;}
        ProgressDialog dialog=new ProgressDialog(this);dialog.setMessage("Downloading audio or video...");dialog.setCancelable(false);dialog.show();
        new Thread(()->{File temp=null,out=null;try{temp=File.createTempFile("looptok-", ".media",getCacheDir());String name=MediaDownload.download(url,temp);boolean audio=MediaDownload.audioOnly(temp);out=new File(getFilesDir(),UUID.randomUUID()+(audio?".audio":".m4a"));if(audio){try(InputStream in=new FileInputStream(temp);OutputStream os=new FileOutputStream(out)){byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1)os.write(buf,0,n);}}else extract(Uri.fromFile(temp),out);String path=out.getAbsolutePath();runOnUiThread(()->{if(!isFinishing())dialog.dismiss();try{JSONObject song=new JSONObject();song.put("title",name.replaceFirst("\\.[^.]+$",""));song.put("path",path);song.put("favorite",false);songs.put(song);persist();if(!isFinishing()){play(song);ui.nav(2);Toast.makeText(this,"Audio saved offline",Toast.LENGTH_SHORT).show();}}catch(Exception ignored){}});}catch(Exception e){if(out!=null)out.delete();String error=e.getMessage();runOnUiThread(()->{if(!isFinishing()){dialog.dismiss();new AlertDialog.Builder(this).setTitle("Unable to extract audio").setMessage(error==null?"Try a downloadable audio or video file.":error).setPositiveButton("OK",null).show();}});}finally{if(temp!=null)temp.delete();}}).start();
    }
    String fileName(Uri u){try(Cursor c=getContentResolver().query(u,null,null,null,null)){if(c!=null&&c.moveToFirst()){int col=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(col>=0)return c.getString(col);}}catch(Exception ignored){}return "New song";}
    void importFile(Uri u){if(u==null)return;String link=pending;pending="";String name=fileName(u);String mime=getContentResolver().getType(u);Toast.makeText(this,"Preparing preview…",Toast.LENGTH_SHORT).show();new Thread(()->{File out=null;try{if(mime!=null&&mime.startsWith("audio/")){out=new File(getFilesDir(),UUID.randomUUID()+".audio");try(InputStream in=getContentResolver().openInputStream(u);OutputStream os=new FileOutputStream(out)){byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1)os.write(buf,0,n);}}else{out=new File(getFilesDir(),UUID.randomUUID()+".m4a");extract(u,out);}String path=out.getAbsolutePath();runOnUiThread(()->{try{JSONObject s=null;if(!link.isEmpty())for(int j=0;j<songs.length();j++){JSONObject x=songs.optJSONObject(j);if(x.optString("url").equals(link)&&x.optString("path").isEmpty()){s=x;break;}}if(s==null){s=new JSONObject();s.put("favorite",false);songs.put(s);}s.put("title",name.replaceFirst("\\.[^.]+$",""));s.put("path",path);persist();favorites=false;play(s);ui.nav(2);Toast.makeText(this,"Saved and playing preview",Toast.LENGTH_SHORT).show();}catch(Exception ignored){}});}catch(Exception ex){if(out!=null)out.delete();runOnUiThread(()->Toast.makeText(this,"Could not import this audio format",Toast.LENGTH_LONG).show());}}).start();}
    void extract(Uri u,File out)throws Exception{MediaExtractor ex=new MediaExtractor();MediaMuxer mux=null;boolean started=false;try{ex.setDataSource(this,u,null);int track=-1;MediaFormat fmt=null;for(int i=0;i<ex.getTrackCount();i++){MediaFormat f=ex.getTrackFormat(i);if(f.getString(MediaFormat.KEY_MIME).startsWith("audio/")){track=i;fmt=f;break;}}if(track<0)throw new IOException("No audio");ex.selectTrack(track);mux=new MediaMuxer(out.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);int dst=mux.addTrack(fmt);mux.start();started=true;ByteBuffer b=ByteBuffer.allocate(4*1024*1024);MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();while(true){b.clear();int n=ex.readSampleData(b,0);if(n<0)break;info.set(0,n,ex.getSampleTime(),ex.getSampleFlags()&1);mux.writeSampleData(dst,b,info);ex.advance();}}finally{ex.release();if(mux!=null){try{if(started)mux.stop();}finally{mux.release();}}}}
    protected void onDestroy(){handler.removeCallbacks(tick);super.onDestroy();}
}
