package app.looptok;

import java.io.*;
import java.net.*;
import android.media.MediaExtractor;
import android.media.MediaFormat;

final class MediaDownload {
    static final long LIMIT=150L*1024*1024;
    static boolean isTikTok(String url){try{String h=new URL(url).getHost().toLowerCase(java.util.Locale.ROOT);return h.equals("tiktok.com")||h.endsWith(".tiktok.com");}catch(Exception e){return false;}}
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
