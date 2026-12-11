package com.fixyourlife.blocker;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.SystemClock;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class ShortVideoService extends AccessibilityService {
    private static final Set<String> SHORT_APPS=new HashSet<>(Arrays.asList(
        "com.zhiliaoapp.musically","com.ss.android.ugc.trill","com.next.innovation.takatak","com.moj.android"));
    // Conservative candidate IDs; app updates may change them. Never match ordinary navigation labels.
    private static final Set<String> YT_IDS=new HashSet<>(Arrays.asList(
        "com.google.android.youtube:id/reel_watch_fragment",
        "com.google.android.youtube:id/reel_player_page",
        "com.google.android.youtube:id/reel_watch_player",
        "com.google.android.youtube:id/shorts_player"));
    private static final Set<String> IG_IDS=new HashSet<>(Arrays.asList(
        "com.instagram.android:id/clips_viewer_view_pager",
        "com.instagram.android:id/clips_viewer_container",
        "com.instagram.android:id/clips_viewer_root",
        "com.instagram.android:id/clips_viewer_video_container"));
    private long lastBack=0;
    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        if(event==null||event.getPackageName()==null||
            !getSharedPreferences(MainActivity.PREF,MODE_PRIVATE).getBoolean("armed",false)) return;
        long now=SystemClock.elapsedRealtime();
        if(now-lastBack<1100)return;
        String pkg=event.getPackageName().toString();
        if(!SHORT_APPS.contains(pkg)&&!pkg.equals("com.instagram.android")&&!pkg.equals("com.google.android.youtube"))return;
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null)return;
        if(root.getPackageName()==null||!pkg.contentEquals(root.getPackageName())){root.recycle();return;}
        boolean blocked;
        if(SHORT_APPS.contains(pkg)){root.recycle();blocked=true;}
        else blocked=matches(root,pkg.equals("com.instagram.android")?IG_IDS:YT_IDS);
        if(blocked){lastBack=now;performGlobalAction(GLOBAL_ACTION_BACK);}
    }
    private boolean matches(AccessibilityNodeInfo root,Set<String> ids){
        ArrayDeque<AccessibilityNodeInfo> queue=new ArrayDeque<>();queue.add(root);
        boolean found=false;int visited=0;
        try{
            while(!queue.isEmpty()&&visited++<450){
                AccessibilityNodeInfo n=queue.removeFirst();
                try{
                    if(n.isVisibleToUser()&&ids.contains(n.getViewIdResourceName())){found=true;break;}
                    for(int i=0;i<n.getChildCount()&&queue.size()<450;i++){
                        AccessibilityNodeInfo child=n.getChild(i);if(child!=null)queue.addLast(child);
                    }
                }finally{n.recycle();}
            }
        }finally{while(!queue.isEmpty())queue.removeFirst().recycle();}
        return found;
    }
    @Override public void onInterrupt(){}
}
