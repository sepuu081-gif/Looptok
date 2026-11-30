package app.looptok;

import java.io.*;
import java.net.*;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import org.json.*;
import java.util.regex.*;

final class MediaDownload {
    static final long LIMIT=150L*1024*1024;
    static boolean isTikTok(String url){try{String h=new URL(url).getHost().toLowerCase(java.util.Locale.ROOT);return h.equals("tiktok.com")||h.endsWith(".tiktok.com");}catch(Exception e){return false;}}
    static String tiktokDownload(String address)throws Exception{
        URL url=new URL(address);String html=null;
        for(int i=0;i<6;i++){
            if(!isTikTok(url.toString())||!"https".equalsIgnoreCase(url.getProtocol())||url.getUserInfo()!=null)throw new IOException("Invalid TikTok link.");
            HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(15000);
            try{int code=c.getResponseCode();if(code>=300&&code<400){String next=c.getHeaderField("Location");if(next==null)break;url=new URL(url,next);continue;}if(code!=200)throw new IOException("TikTok did not make this post available.");
                try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1){if(out.size()+n>8*1024*1024)throw new IOException("TikTok page too large.");out.write(b,0,n);}html=out.toString("UTF-8");}break;
            }finally{c.disconnect();}
        }
        if(html==null)throw new IOException("TikTok link could not be opened.");
        Matcher id=Pattern.compile("/video/(\\d+)").matcher(url.getPath());if(!id.find())throw new IOException("Not a public video link.");String videoId=id.group(1);
        Matcher scripts=Pattern.compile("<script\\b[^>]*id=[\"'](?:__UNIVERSAL_DATA_FOR_REHYDRATION__|SIGI_STATE)[\"'][^>]*>(.*?)</script>",Pattern.DOTALL).matcher(html);
        while(scripts.find())try{JSONObject root=new JSONObject(scripts.group(1));JSONObject item=findItem(root,videoId,0);if(item==null)continue;JSONObject video=item.optJSONObject("video");JSONObject controls=item.optJSONObject("itemControl");if(video==null||controls==null||!controls.optBoolean("canDownload",false)||controls.optBoolean("disableDownload",false)||item.optBoolean("privateItem",false))continue;String link=video.optString("downloadAddr","");if(link.startsWith("https://"))return link;}catch(JSONException ignored){}
        throw new IOException("This post does not expose an authorized download. Save the video in TikTok if available, then import it.");
    }
    static JSONObject findItem(Object value,String id,int depth){if(depth>22)return null;if(value instanceof JSONObject){JSONObject j=(JSONObject)value;if(id.equals(j.optString("id"))&&j.optJSONObject("video")!=null)return j;java.util.Iterator<String> keys=j.keys();while(keys.hasNext()){JSONObject found=findItem(j.opt(keys.next()),id,depth+1);if(found!=null)return found;}}else if(value instanceof JSONArray){JSONArray array=(JSONArray)value;for(int i=0;i<array.length();i++){JSONObject found=findItem(array.opt(i),id,depth+1);if(found!=null)return found;}}return null;}
    static String retryDownload(String address,File target)throws Exception{for(int i=0;;i++){try{return download(address,target);}catch(java.net.SocketTimeoutException|java.net.ConnectException e){if(i>=1)throw e;Thread.sleep(750);}}}
    static String download(String address,File target)throws Exception{
        URL url=new URL(address);
        for(int i=0;i<6;i++){
            if(!"https".equalsIgnoreCase(url.getProtocol())||url.getUserInfo()!=null)throw new IOException("Use a public HTTPS media link.");
            HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(20000);
            try{int code=c.getResponseCode();if(code>=300&&code<400){String next=c.getHeaderField("Location");if(next==null)throw new IOException("Invalid redirect.");url=new URL(url,next);continue;}
                if(code!=200)throw new IOException("Download unavailable (HTTP "+code+").");String type=c.getContentType();if(type==null)type="";type=type.toLowerCase(java.util.Locale.ROOT).split(";")[0];
                if(!(type.startsWith("audio/")||type.startsWith("video/")||type.equals("application/octet-stream")))throw new IOException("This link is a webpage, not a downloadable media file.");
                if(c.getContentLengthLong()>LIMIT)throw new IOException("File is too large (150 MB limit).");
                try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(target)){byte[] buf=new byte[65536];long total=0;int n;while((n=in.read(buf))!=-1){total+=n;if(total>LIMIT)throw new IOException("File is too large.");out.write(buf,0,n);}}
                String path=url.getPath();String name=path.substring(path.lastIndexOf('/')+1);return name.isEmpty()?"Shared audio":name;
            }finally{c.disconnect();}
        }throw new IOException("Too many redirects.");
    }
    static boolean audioOnly(File file)throws Exception {MediaExtractor ex=new MediaExtractor();try{ex.setDataSource(file.getAbsolutePath());boolean audio=false,video=false;for(int i=0;i<ex.getTrackCount();i++){String m=ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME);if(m!=null){audio|=m.startsWith("audio/");video|=m.startsWith("video/");}}if(!audio)throw new IOException("No playable audio track found.");return !video;}finally{ex.release();}}
}
