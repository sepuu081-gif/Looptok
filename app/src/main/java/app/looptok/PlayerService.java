package app.looptok;

import android.app.*;
import android.content.*;
import android.media.MediaPlayer;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.media.MediaMetadata;
import android.os.*;

public class PlayerService extends Service {
    static MediaPlayer player;
    static String path = "", title = "Nothing playing";
    static boolean loop = true;
    static android.media.audiofx.Equalizer eq;
    static boolean eqEnabled=false;
    static final short[] levels=new short[32];
    static void applyEq(){if(eq==null)return;try{for(short i=0;i<eq.getNumberOfBands()&&i<levels.length;i++)eq.setBandLevel(i,levels[i]);eq.setEnabled(eqEnabled);}catch(Exception ignored){}}
    static void releaseEq(){if(eq!=null){eq.release();eq=null;}}
    private MediaSession session;
    public void onCreate(){
        super.onCreate();
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("music", "LoopTok playback", NotificationManager.IMPORTANCE_LOW));
        session = new MediaSession(this,"LoopTok");
        session.setCallback(new MediaSession.Callback(){public void onPlay(){if(player!=null){player.start();update();}} public void onPause(){if(player!=null){player.pause();update();}} public void onStop(){stopSelf();} public void onSeekTo(long p){if(player!=null){player.seekTo((int)p);update();}}});
        session.setActive(true);
    }
    public int onStartCommand(Intent i,int flags,int id){
        if(i==null) return START_NOT_STICKY;
        try {
            String action=i.getAction();
            if("play".equals(action)){
                releaseEq();if(player!=null)player.release();
                path=i.getStringExtra("path");title=i.getStringExtra("title");
                player=new MediaPlayer();player.setDataSource(path);player.prepare();player.setLooping(loop);try{eq=new android.media.audiofx.Equalizer(0,player.getAudioSessionId());applyEq();}catch(Exception ignored){}player.setOnCompletionListener(p->update());player.start();
            } else if("toggle".equals(action)&&player!=null){if(player.isPlaying())player.pause();else player.start();}
            else if("loop".equals(action)){loop=!loop;if(player!=null)player.setLooping(loop);}
            else if("stop".equals(action)){stopSelf();return START_NOT_STICKY;}
            update();
        }catch(Exception e){stopSelf();}
        return START_NOT_STICKY;
    }
    private PendingIntent action(String a,int id){return PendingIntent.getService(this,id,new Intent(this,PlayerService.class).setAction(a),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
    void update(){
        boolean playing=player!=null&&player.isPlaying();
        session.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,title).putLong(MediaMetadata.METADATA_KEY_DURATION,player==null?0:player.getDuration()).build());
        session.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY_PAUSE|PlaybackState.ACTION_SEEK_TO|PlaybackState.ACTION_STOP).setState(playing?PlaybackState.STATE_PLAYING:PlaybackState.STATE_PAUSED,player==null?0:player.getCurrentPosition(),playing?1:0).build());
        Notification n=new Notification.Builder(this,"music").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(title).setContentText("LoopTok · Repeat "+(loop?"on":"off")).setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE)).setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0,1)).addAction(playing?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,playing?"Pause":"Play",action("toggle",1)).addAction(android.R.drawable.ic_menu_rotate,"Repeat",action("loop",2)).addAction(android.R.drawable.ic_menu_close_clear_cancel,"Stop",action("stop",3)).setOngoing(playing).build();
        startForeground(1,n);
    }
    public IBinder onBind(Intent i){return null;}
    public void onDestroy(){releaseEq();if(player!=null){player.release();player=null;}path="";title="Nothing playing";if(session!=null)session.release();stopForeground(true);super.onDestroy();}
}
