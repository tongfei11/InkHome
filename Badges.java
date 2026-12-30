package cn.tung.inkhome;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.app.Notification;
import java.util.*;

public final class Badges extends NotificationListenerService {
    // Android 9 delivers these callbacks on the main thread. Retain only package names.
    static Set<String> packages=Collections.emptySet();
    static Runnable changed;
    private boolean connected;
    private final Runnable update=()->{
        if(!connected)return;
        HashSet<String> next=new HashSet<>();
        try{
            StatusBarNotification[] active=getActiveNotifications();
            RankingMap rankings=getCurrentRanking();
            Ranking rank=new Ranking();
            if(active!=null)for(StatusBarNotification n:active){
                if(n==null || !n.isClearable() || n.isOngoing()
                    || (n.getNotification().flags & Notification.FLAG_GROUP_SUMMARY)!=0)continue;
                if(rankings!=null && rankings.getRanking(n.getKey(),rank) && !rank.canShowBadge())continue;
                next.add(n.getPackageName());
            }
        }catch(SecurityException ignored){next.clear();}
        publish(next);
    };
    private void publish(Set<String> next){
        if(packages.equals(next))return;
        packages=next;
        if(changed!=null)changed.run();
    }
    private final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
    private void schedule(){
        handler.removeCallbacks(update);
        if(connected)handler.postDelayed(update,150);
    }
    public void onListenerConnected(){connected=true;schedule();}
    public void onNotificationPosted(StatusBarNotification n){schedule();}
    public void onNotificationRemoved(StatusBarNotification n){schedule();}
    public void onNotificationRankingUpdate(RankingMap map){schedule();}
    public void onListenerDisconnected(){
        connected=false;
        handler.removeCallbacks(update);
        publish(Collections.emptySet());
    }
}
