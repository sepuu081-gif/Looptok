package app.looptok;
import android.media.MediaMetadataRetriever;
import android.graphics.*;
final class TrackInfo {
    static String title(String path,String fallback){MediaMetadataRetriever r=new MediaMetadataRetriever();try{r.setDataSource(path);String t=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);return t==null||t.trim().isEmpty()?fallback:t;}catch(Exception e){return fallback;}finally{try{r.release();}catch(Exception ignored){}}}
    static Bitmap cover(String path){MediaMetadataRetriever r=new MediaMetadataRetriever();try{r.setDataSource(path);byte[] b=r.getEmbeddedPicture();if(b==null)return null;BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=2;return BitmapFactory.decodeByteArray(b,0,b.length,o);}catch(Exception e){return null;}finally{try{r.release();}catch(Exception ignored){}}}
}
