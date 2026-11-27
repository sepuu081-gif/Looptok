package app.looptok;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.net.Uri;
import android.webkit.*;
import android.widget.*;
import android.view.*;
import java.net.*;
import java.util.regex.*;

public class LinkPlayerActivity extends Activity {
    WebView web; TextView status; boolean loop=true; String id;
    static boolean valid(String url){try{Uri u=Uri.parse(url);String h=u.getHost();return "https".equalsIgnoreCase(u.getScheme())&&h!=null&&(h.equalsIgnoreCase("tiktok.com")||h.toLowerCase(java.util.Locale.ROOT).endsWith(".tiktok.com"));}catch(Exception e){return false;}}
    static String videoId(String url){Matcher m=Pattern.compile("/(?:video|player/v1)/(\\d{8,})").matcher(url);return m.find()?m.group(1):null;}
    static String resolve(String url)throws Exception {for(int i=0;i<8;i++){if(!valid(url))throw new Exception("Not a TikTok link");String id=videoId(url);if(id!=null)return id;HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();try{c.setInstanceFollowRedirects(false);c.setConnectTimeout(9000);c.setReadTimeout(9000);int code=c.getResponseCode();String next=c.getHeaderField("Location");if(code>=300&&code<400&&next!=null){url=new URL(new URL(url),next).toString();}else break;}finally{c.disconnect();}}throw new Exception("Could not resolve public video link");}
    @Override public void onCreate(Bundle b){super.onCreate(b);stopService(new android.content.Intent(this,PlayerService.class));String url=getIntent().getStringExtra("url");LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xff101118);root.setPadding(16,16,16,16);setContentView(root);if(android.os.Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets x=in.getInsets(WindowInsets.Type.systemBars());v.setPadding(16,x.top+16,16,x.bottom+16);return in;});TextView title=new TextView(this);title.setText("LoopTok · Online preview");title.setTextSize(23);title.setTextColor(0xffa8f5d6);root.addView(title);status=new TextView(this);status.setText("Loading public TikTok video...");status.setTextColor(Color.WHITE);root.addView(status);web=new WebView(this);web.setBackgroundColor(Color.BLACK);web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.getSettings().setMediaPlaybackRequiresUserGesture(false);web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(false);web.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !valid(r.getUrl().toString());}@Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame())status.setText("Preview unavailable. Check your connection or video availability.");}});root.addView(web,new LinearLayout.LayoutParams(-1,0,1));LinearLayout controls=new LinearLayout(this);Button back=new Button(this);back.setText("Back to library");back.setOnClickListener(v->finish());controls.addView(back,new LinearLayout.LayoutParams(0,-2,1));Button repeat=new Button(this);repeat.setText("Loop on");repeat.setOnClickListener(v->{loop=!loop;repeat.setText(loop?"Loop on":"Loop off");if(id!=null)loadPlayer();});controls.addView(repeat,new LinearLayout.LayoutParams(0,-2,1));root.addView(controls);if(url==null||!valid(url)){status.setText("Invalid TikTok URL");return;}new Thread(()->{try{String resolved=resolve(url);runOnUiThread(()->{if(isFinishing()||isDestroyed())return;id=resolved;status.setText("Online preview · tap play if needed");loadPlayer();});}catch(Exception e){runOnUiThread(()->{if(!isFinishing())status.setText("This video could not be loaded. Try a public full TikTok link.");});}}).start();}
    void loadPlayer(){String player="https://www.tiktok.com/player/v1/"+id+"?autoplay=1&loop="+(loop?1:0)+"&music_info=1&description=1";web.loadUrl(player);}
    @Override protected void onPause(){super.onPause();web.onPause();}
    @Override protected void onResume(){super.onResume();if(web!=null)web.onResume();}
    @Override protected void onDestroy(){if(web!=null){web.stopLoading();web.destroy();}super.onDestroy();}
}
