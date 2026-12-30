package cn.tung.inkhome;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.JSONObject;

public class Home extends Activity {
    SharedPreferences prefs;
    TextView weather;
    LinearLayout grid;
    List<ResolveInfo> apps;
    int page, request;
    boolean loading;
    int dp(int n){ return Math.round(n*getResources().getDisplayMetrics().density); }
    TextView label(String s,int size){
        TextView v=new TextView(this);
        v.setText(s); v.setTextSize(size); v.setTextColor(0xff000000);
        v.setGravity(Gravity.CENTER); v.setMaxLines(2);
        v.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return v;
    }
    LinearLayout row(){return new LinearLayout(this);}
    void cell(LinearLayout r,View v){r.addView(v,new LinearLayout.LayoutParams(0,-1,1));}
    LinearLayout header,indicator;
    final ArrayList<String> pins=new ArrayList<>();
    final ArrayList<ResolveInfo> favorites=new ArrayList<>();
    static final int PER_PAGE=24;
    public void onCreate(Bundle b){
        super.onCreate(b);
        layout=getSharedPreferences("layout",0);
        if(b!=null)page=b.getInt("page",0);
        prefs=getSharedPreferences("local",0);
        if(!prefs.contains("city"))prefs.edit().putString("city","安徽省|合肥市|合肥|31.8206|117.2273").apply();
        getWindow().setStatusBarColor(0xffffffff);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        LinearLayout root=row(); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xffffffff); root.setPadding(dp(12),dp(8),dp(12),0);
        header=row();
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER);
        root.addView(header,new LinearLayout.LayoutParams(-1,0,1));
        TextClock clock=new TextClock(this);
        clock.setOnClickListener(v->{
            Intent alarm=getPackageManager().getLaunchIntentForPackage("com.android.deskclock");
            if(alarm!=null)open(alarm);
        });
        clock.setFormat12Hour("HH:mm"); clock.setFormat24Hour("HH:mm");
        clock.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,88);
        clock.setGravity(Gravity.CENTER);clock.setTextColor(0xff000000);
        clock.setIncludeFontPadding(false);
        clock.setOnLongClickListener(v->{searchApps(false,true);return true;});
        header.addView(clock,-1,dp(114));
        weather=label("选择城市",20);weather.setOnClickListener(v->choose());
        header.addView(weather,-1,dp(52));
        grid=row(); grid.setOrientation(LinearLayout.VERTICAL);
        root.addView(grid,new LinearLayout.LayoutParams(-1,0,1));
        indicator=row();indicator.setGravity(Gravity.CENTER);
        indicator.setOnClickListener(v->searchApps(false));
        root.addView(indicator,-1,dp(46));
        setContentView(root);
    }
    void turnPage(int direction){
        if(pages()<2)return;
        page=(page+pages()+direction)%pages();
        render();
    }

    float downX, downY;
    boolean tracking, swiped;
    @Override public boolean dispatchTouchEvent(MotionEvent event){
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            downX=event.getX();
            downY=event.getY();
            tracking=true;
            swiped=false;
            super.dispatchTouchEvent(event);
            return true;
        }
        if(swiped)return true;
        if(action==MotionEvent.ACTION_POINTER_DOWN || action==MotionEvent.ACTION_CANCEL)
            tracking=false;
        if(tracking && (action==MotionEvent.ACTION_MOVE || action==MotionEvent.ACTION_UP)){
            float dx=event.getX()-downX, dy=Math.abs(event.getY()-downY);
            if(dy>dp(20) && dy>Math.abs(dx))tracking=false;
            if(tracking && Math.abs(dx)>=dp(42) && Math.abs(dx)>dy*1.5f){
                // Cancel the pressed icon before replacing the page.
                MotionEvent cancel=MotionEvent.obtain(event);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                cancel.recycle();
                swiped=true;
                turnPage(dx<0?1:-1);
                return true;
            }
        }
        super.dispatchTouchEvent(event);
        return true;
    }

    SharedPreferences layout;
    List<ResolveInfo> all;

    String id(ResolveInfo a){
        return new ComponentName(a.activityInfo.packageName,a.activityInfo.name).flattenToString();
    }
    void launch(ResolveInfo a){
        open(Intent.makeMainActivity(ComponentName.unflattenFromString(id(a)))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
    }
    void arrange(){
        all=new ArrayList<>(apps);
        Set<String> hidden=layout.getStringSet("hidden",Collections.emptySet());
        apps.removeIf(a->hidden.contains(id(a)));
        if(!layout.contains("pins")){
            for(ResolveInfo a:apps)if(a.activityInfo.packageName.equals("com.android.settings")){
                layout.edit().putString("pins",id(a)).apply();
                break;
            }
        }
        pins.clear();
        favorites.clear();
        for(String key:layout.getString("pins","").split(",")){
            for(ResolveInfo a:apps)if(id(a).equals(key)){
                pins.add(key);
                favorites.add(a);
                break;
            }
        }
    }
    void togglePin(ResolveInfo a){
        String key=id(a);
        if(!pins.remove(key)){
            if(pins.size()>=9){
                Toast.makeText(this,"首页最多固定 9 个应用，请先取消一个",Toast.LENGTH_SHORT).show();
                return;
            }
            pins.add(key);
        }
        layout.edit().putString("pins",String.join(",",pins)).apply();

        reloadApps();
    }
    void visibility(ResolveInfo a,boolean hide){
        HashSet<String> hidden=new HashSet<>(layout.getStringSet("hidden",Collections.emptySet()));
        if(hide){
            hidden.add(id(a));
            if(pins.remove(id(a)))layout.edit().putString("pins",String.join(",",pins)).apply();
        }else hidden.remove(id(a));
        layout.edit().putStringSet("hidden",hidden).apply();
        reloadApps();
        if(hide)Toast.makeText(this,"已隐藏，点底部页码可恢复",Toast.LENGTH_LONG).show();
        else{
            for(int i=0;i<apps.size();i++)if(id(apps.get(i)).equals(id(a)))page=1+i/PER_PAGE;
            render();
        }
    }
    void searchApps(boolean hiddenOnly){searchApps(hiddenOnly,false);}
    void searchApps(boolean hiddenOnly,boolean manage){
        LinearLayout body=row();
        body.setOrientation(LinearLayout.VERTICAL);
        EditText query=new EditText(this);
        query.setHint("搜索应用名或包名");
        query.setSingleLine();
        body.addView(query,-1,dp(50));
        ListView list=new ListView(this);
        body.addView(list,-1,dp(306));
        ArrayList<ResolveInfo> matches=new ArrayList<>();
        ArrayAdapter<String> labels=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1);
        list.setAdapter(labels);
        Runnable filter=()->{
            String term=query.getText().toString().trim().toLowerCase(Locale.ROOT);
            Set<String> hidden=layout.getStringSet("hidden",Collections.emptySet());
            matches.clear();labels.clear();
            for(ResolveInfo a:all){
                if(hidden.contains(id(a))!=hiddenOnly)continue;
                String name=a.loadLabel(getPackageManager()).toString();
                if(!(name+" "+a.activityInfo.packageName).toLowerCase(Locale.ROOT).contains(term))continue;
                matches.add(a);
                labels.add(hiddenOnly?name+"    恢复":manage && pins.contains(id(a))?name+"    ✓":name);
            }
            if(matches.isEmpty())labels.add(hiddenOnly && term.isEmpty()?"没有隐藏的应用":"没有匹配的应用");
        };
        query.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(android.text.Editable e){filter.run();}
        });
        filter.run();
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(manage?"添加到主屏":hiddenOnly?"隐藏的应用":"全部应用")
            .setView(body).setNegativeButton("关闭",null)
            .setNeutralButton(manage?null:hiddenOnly?"全部应用":"隐藏的应用",(d,w)->searchApps(!hiddenOnly)).show();
        list.setOnItemClickListener((p,v,i,l)->{
            if(i>=matches.size())return;
            ResolveInfo app=matches.get(i);
            if(manage){togglePin(app);filter.run();return;}
            dialog.dismiss();
            if(hiddenOnly)visibility(app,false);else launch(app);
        });
    }
    List<ShortcutInfo> shortcuts(ResolveInfo a){
        LauncherApps service=getSystemService(LauncherApps.class);
        try{
            if(service.hasShortcutHostPermission()){
                LauncherApps.ShortcutQuery q=new LauncherApps.ShortcutQuery()
                    .setPackage(a.activityInfo.packageName)
                    .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC|LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST);
                List<ShortcutInfo> found=service.getShortcuts(q,android.os.Process.myUserHandle());
                ArrayList<ShortcutInfo> enabled=new ArrayList<>();
                if(found!=null)for(ShortcutInfo s:found)
                    if(s.isEnabled() && s.getShortLabel()!=null &&
                       (s.getActivity()==null || id(a).equals(s.getActivity().flattenToString())))enabled.add(s);
                enabled.sort(Comparator.comparingInt(ShortcutInfo::getRank));
                return enabled;
            }
        }catch(RuntimeException ignored){}
        return Collections.emptyList();
    }
    protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("page",page);}
    int pages(){return 1+(apps.size()+PER_PAGE-1)/PER_PAGE;}
    public void onBackPressed(){page=0;render();}
    protected void onNewIntent(Intent i){super.onNewIntent(i);page=0;if(apps!=null)render();}
    final Runnable tick=new Runnable(){
        public void run(){refresh();weather.postDelayed(this,60000);}
    };
    private final Runnable reload=this::reloadApps;
    private final BroadcastReceiver packageChanges=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent intent){
            // A replacement emits several events. Query the final installed state once.
            grid.removeCallbacks(reload);
            grid.postDelayed(reload,200);
        }
    };
    protected void onPause(){
        unregisterReceiver(packageChanges);
        grid.removeCallbacks(reload);
        if(menu!=null)menu.dismiss();
        Badges.changed=null;
        weather.removeCallbacks(tick);
        super.onPause();
    }
    protected void onResume(){
        super.onResume();
        Badges.changed=this::updateDots;
        IntentFilter packages=new IntentFilter();
        packages.addDataScheme("package");
        packages.addAction(Intent.ACTION_PACKAGE_ADDED);
        packages.addAction(Intent.ACTION_PACKAGE_REMOVED);
        packages.addAction(Intent.ACTION_PACKAGE_REPLACED);
        packages.addAction(Intent.ACTION_PACKAGE_CHANGED);
        registerReceiver(packageChanges,packages);
        reloadApps();
        tick.run();
    }
    private void reloadApps(){
        if(menu!=null)menu.dismiss();
        PackageManager pm=getPackageManager();
        apps=pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
        Collections.sort(apps,new ResolveInfo.DisplayNameComparator(pm));
        arrange();
        render();
    }
    android.graphics.drawable.Drawable iconFor(ResolveInfo app){
        ActivityInfo info=app.activityInfo;
        String key=info.packageName;
        if(key.equals("com.android.contacts") && info.name.endsWith("ForDialpad"))key="dial";
        switch(key){
            case "org.koreader.launcher": return getDrawable(R.drawable.koreader);
            case "app.reeden.eink": return getDrawable(R.drawable.reeden);
            case "com.hmct.hsmemo": return getDrawable(R.drawable.memo);
            case "dial": return getDrawable(R.drawable.phone);
            case "com.dragon.read": return getDrawable(R.drawable.tomato);
            case "com.android.calculator2": return getDrawable(R.drawable.calc);
            case "com.kingsoft": return getDrawable(R.drawable.dict);
            case "com.hisense.hicloud.edca.mobile": return getDrawable(R.drawable.school);
            case "com.android.contacts": return getDrawable(R.drawable.person);
            case "com.android.browser": return getDrawable(R.drawable.globe);
            case "com.android.soundrecorder": return getDrawable(R.drawable.mic);
            case "com.android.calendar": return getDrawable(R.drawable.calendar);
            case "com.android.settings": return getDrawable(R.drawable.gear);
            case "com.android.deskclock": return getDrawable(R.drawable.time);
            case "com.android.hplayer": return getDrawable(R.drawable.film);
            case "com.android.hmctconsumerservice": return getDrawable(R.drawable.support);
            case "com.android.mobilemanager": return getDrawable(R.drawable.shield);
            case "com.hmct.secretlauncher": return getDrawable(R.drawable.lock);
            case "com.android.gallery3d": return getDrawable(R.drawable.photo);
            case "com.hmct.FileManager.Activity": return getDrawable(R.drawable.folder);
            case "com.android.providers.downloads.ui": return getDrawable(R.drawable.download);
            case "com.android.camera2": return getDrawable(R.drawable.camera);
            case "com.android.mms": return getDrawable(R.drawable.sms);
            case "com.iflytek.inputmethod": return getDrawable(R.drawable.keys);
            case "com.hmct.music": return getDrawable(R.drawable.music);
            case "com.zhangyue.read.iReader": return getDrawable(R.drawable.book);
            case "com.chaozh.iReaderFree": return getDrawable(R.drawable.bookmark);
            case "fm.qingting.open.hisense": return getDrawable(R.drawable.radio);
            case "cn.wps.moffice_eng": return getDrawable(R.drawable.doc);
            default:
                android.graphics.drawable.Drawable icon=app.loadIcon(getPackageManager()).mutate();
                android.graphics.ColorMatrix gray=new android.graphics.ColorMatrix();
                gray.setSaturation(0);
                icon.setColorFilter(new android.graphics.ColorMatrixColorFilter(gray));
                return icon;
        }
    }

    final Map<View,String> dots=new HashMap<>();
    void updateDots(){
        for(Map.Entry<View,String> e:dots.entrySet())
            e.getKey().setVisibility(Badges.packages.contains(e.getValue())?View.VISIBLE:View.INVISIBLE);
    }
    View badgeIcon(ImageView image,String pkg){
        FrameLayout box=new FrameLayout(this);
        box.addView(image,new FrameLayout.LayoutParams(dp(46),dp(46),Gravity.CENTER));
        View dot=new View(this);
        android.graphics.drawable.GradientDrawable circle=new android.graphics.drawable.GradientDrawable();
        circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        circle.setColor(0xff000000);
        circle.setStroke(dp(2),0xffffffff);
        dot.setBackground(circle);
        dot.setContentDescription("有通知");
        box.addView(dot,new FrameLayout.LayoutParams(dp(13),dp(13),Gravity.TOP|Gravity.RIGHT));
        dots.put(dot,pkg);
        return box;
    }
    void open(Intent i){
        try{startActivity(i);}
        catch(RuntimeException ex){Toast.makeText(this,"系统未提供此入口",Toast.LENGTH_SHORT).show();}
    }
    PopupWindow menu;
    void popup(View anchor,String[] items,int selected,java.util.function.IntConsumer click){
        if(menu!=null)menu.dismiss();
        LinearLayout list=row();
        list.setOrientation(LinearLayout.VERTICAL);
        android.graphics.drawable.GradientDrawable border=new android.graphics.drawable.GradientDrawable();
        border.setColor(0xffffffff);
        border.setStroke(dp(1),0xff000000);
        border.setCornerRadius(dp(9));
        list.setBackground(border);
        list.setPadding(dp(5),dp(3),dp(5),dp(3));
        PopupWindow window=new PopupWindow(list,dp(139),-2,true);
        menu=window;
        window.setOutsideTouchable(true);
        window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
        window.setAnimationStyle(0);
        for(int k=0;k<items.length;k++){
            final int index=k;
            FrameLayout item=new FrameLayout(this);
            item.addView(label(items[k],16),-1,-1);
            if(k==selected){
                TextView check=label("✓",16);
                check.setContentDescription("已选中");
                item.addView(check,new FrameLayout.LayoutParams(dp(32),-1,Gravity.END));
            }
            item.setOnClickListener(v->{window.dismiss();click.accept(index);});
            list.addView(item,-1,dp(44));
        }
        int[] loc=new int[2];
        anchor.getLocationInWindow(loc);
        int left=loc[0]+(anchor.getWidth()-dp(139))/2;
        int top=loc[1]+anchor.getHeight()-dp(4);
        if(top+dp(44*items.length+6)>getWindow().getDecorView().getHeight()-dp(50))
            top=loc[1]-dp(44*items.length+2);
        left=Math.max(dp(6),Math.min(left,getWindow().getDecorView().getWidth()-dp(145)));
        top=Math.max(dp(26),top);
        window.showAtLocation(anchor,Gravity.TOP|Gravity.LEFT,left,top);
    }
    void actions(View anchor,ResolveInfo a){
        String pkg=a.activityInfo.packageName;
        String name=a.loadLabel(getPackageManager()).toString();
        boolean system=(a.activityInfo.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM)!=0;
        android.net.Uri uri=android.net.Uri.parse("package:"+pkg);
        Intent info=new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,uri);
        List<ShortcutInfo> shortcuts=shortcuts(a);
        ArrayList<String> items=new ArrayList<>(Arrays.asList(
            pins.contains(id(a))?"取消固定":"添加到主屏","应用信息","刷新模式  ›","隐藏应用"));
        if(pkg.equals("com.android.settings"))items.remove("隐藏应用");
        int shortcutIndex=items.size();
        if(!shortcuts.isEmpty())items.add("快捷操作  ›");
        if(!system)items.add("卸载应用");
        popup(anchor,items.toArray(new String[0]),-1,index->{
            if(index==0){togglePin(a);return;}
            if(index==3 && index<shortcutIndex){visibility(a,true);return;}
            if(index==shortcutIndex && !shortcuts.isEmpty()){
                String[] labels=shortcuts.stream().map(s->s.getShortLabel().toString()).toArray(String[]::new);
                java.util.function.IntConsumer runShortcut=i->{
                    try{getSystemService(LauncherApps.class).startShortcut(shortcuts.get(i),null,null);}
                    catch(RuntimeException ex){Toast.makeText(this,"快捷操作不可用",Toast.LENGTH_SHORT).show();}
                };
                if(labels.length<=5)popup(anchor,labels,-1,runShortcut);
                else new AlertDialog.Builder(this).setTitle(name).setItems(labels,(d,i)->runShortcut.accept(i)).show();
                return;
            }
            if(index==2){chooseMode(anchor,pkg,name);return;}
            if(index>=4 && !system){open(new Intent(Intent.ACTION_DELETE,uri));return;}
            open(info);
        });
    }
    void systemModes(){
        open(new Intent().setClassName("com.hmct.einksettings","com.hmct.einksettings.smoothmode.DisplayModeMainActivity"));
    }
    void chooseMode(View anchor,String pkg,String name){
        try{
            Modes modes=new Modes();
            int current=modes.read(pkg);
            popup(anchor,Modes.names,current,which->{
                    if(which==current)return;
                    try{if(modes.apply(pkg,which))return;}catch(Exception ignored){}
                    Toast.makeText(this,"无法直接设置，请在系统列表中选择"+name,Toast.LENGTH_SHORT).show();
                    systemModes();
                });
        }catch(Exception e){systemModes();}
    }
    void render(){
        dots.clear();
        page=Math.min(page,pages()-1);
        boolean home=page==0;
        header.setVisibility(home?View.VISIBLE:View.GONE);
        indicator.removeAllViews();
        indicator.setContentDescription("第"+(page+1)+"页，共"+pages()+"页，点击搜索");
        for(int n=0;n<pages();n++){
            View dot=new View(this);
            android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
            shape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            shape.setColor(n==page?0xff000000:0xffffffff);
            shape.setStroke(dp(1),0xff000000);
            dot.setBackground(shape);
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(dp(8),dp(8));
            params.setMargins(dp(6),0,dp(6),0);
            indicator.addView(dot,params);
        }
        grid.removeAllViews();
        List<ResolveInfo> source=home?favorites:apps;
        int start=home?0:(page-1)*PER_PAGE;
        int size=home?source.size():Math.min(PER_PAGE,source.size()-start);
        grid.setOnLongClickListener(home?v->{searchApps(false,true);return true;}:null);
        if(home && size==0){
            TextView add=label("＋",34);
            add.setOnClickListener(v->searchApps(false,true));
            grid.addView(add,-1,-1);
        }
        int cols=home?(size==4?2:Math.min(3,Math.max(1,size))):4;
        int rows=home?(size+cols-1)/cols:PER_PAGE/cols;
        // Anchor favorites to the same bottom row for every pin count.
        if(home && rows>0 && rows<3)
            grid.addView(new Space(this),new LinearLayout.LayoutParams(-1,0,3-rows));
        for(int i=0;i<rows;i++){
            LinearLayout r=row();
            r.setGravity(Gravity.CENTER);
            grid.addView(r,new LinearLayout.LayoutParams(-1,0,1));
            int used=Math.min(cols,size-i*cols);
            if(home && used<cols)r.addView(new Space(this),new LinearLayout.LayoutParams(0,1,(cols-used)/2f));
            for(int j=0;j<cols;j++){
                if(j>=used){
                    if(!home)cell(r,new Space(this));
                    continue;
                }
                ResolveInfo a=source.get(start+i*cols+j);
                TextView v=label(a.loadLabel(getPackageManager()).toString(),14);
                v.setSingleLine(true);
                v.setIncludeFontPadding(false);
                LinearLayout tile=row();
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setGravity(Gravity.CENTER);
                ImageView image=new ImageView(this);
                image.setImageDrawable(iconFor(a));
                tile.addView(badgeIcon(image,a.activityInfo.packageName),dp(60),dp(46));
                tile.addView(v,-1,dp(25));
                
                v.setPadding(dp(1),dp(4),dp(1),0);
                tile.setOnLongClickListener(x->{actions(x,a);return true;});
                tile.setOnClickListener(x->launch(a));
                cell(r,tile);
            }
            if(home && used<cols)r.addView(new Space(this),new LinearLayout.LayoutParams(0,1,(cols-used)/2f));
        }
        updateDots();
    }
    void choose(){
        ArrayList<String> names=new ArrayList<>();
        Map<String,String> data=new HashMap<>();
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(getAssets().open("cities")))){
            String s;
            while((s=reader.readLine())!=null){
                String[] p=s.split("[|]");
                String n=p[2]+"  "+p[0]+" "+p[1];
                names.add(n); data.put(n,s);
            }
        }catch(IOException e){return;}
        LinearLayout layout=row(); layout.setOrientation(LinearLayout.VERTICAL);
        EditText input=new EditText(this); input.setSingleLine(); input.setHint("输入城市或区县名");
        layout.addView(input);
        ListView list=new ListView(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,names);
        list.setAdapter(adapter); layout.addView(list,-1,dp(320));
        input.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(android.text.Editable s){adapter.getFilter().filter(s.toString().trim());}
        });
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("选择城市").setView(layout)
            .setNegativeButton("取消",null).setNeutralButton("刷新天气",(d,w)->{
                prefs.edit().remove("attempt").remove("time").apply();refresh();
            }).setMessage("天气 Open-Meteo · 城市 和风天气").show();
        list.setOnItemClickListener((parent,v,k,id)->{
            prefs.edit().clear().putString("city",data.get(adapter.getItem(k))).apply();
            request++;loading=false; dialog.dismiss();refresh();
        });
    }
    String sky(int c){
        if(c==0)return "晴";
        if(c<=2)return "多云";
        if(c==3)return "阴";
        if(c<=48)return "雾";
        if(c<=57)return "毛毛雨";
        if(c<=67)return "雨";
        if(c<=77||c==85||c==86)return "雪";
        return c<=82?"阵雨":"雷雨";
    }
    void refresh(){
        String city=prefs.getString("city",null);
        if(city==null)return;
        String[] p=city.split("[|]");
        String prefix=p[2]+"  ";
        long now=System.currentTimeMillis(),age=now-prefs.getLong("time",0);
        String cached=prefs.getString("value","");
        if(age>=0&&age<3600000L&&!cached.isEmpty()){weather.setText(prefix+cached);return;}
        String fallback=prefix+(cached.isEmpty()?"暂未联网或更新失败":cached+"（未更新）");
        if(loading)return;
        long since=now-prefs.getLong("attempt",0);
        if(since>=0&&since<300000){weather.setText(fallback);return;}
        prefs.edit().putLong("attempt",now).apply();
        loading=true;int token=++request;
        weather.setText(prefix+(cached.isEmpty()?"正在更新…":cached));
        new Thread(()->{
            String result=null;
            try{
                URLConnection conn=new URL("https://api.open-meteo.com/v1/forecast?latitude="+p[3]+"&longitude="+p[4]+"&current=temperature_2m,weather_code").openConnection();
                conn.setConnectTimeout(6000);conn.setReadTimeout(6000);
                try(Scanner sc=new Scanner(conn.getInputStream(),"UTF-8")){
                    JSONObject json=new JSONObject(sc.useDelimiter("\\A").next()).getJSONObject("current");
                    result=sky(json.getInt("weather_code"))+"  "+Math.round(json.getDouble("temperature_2m"))+"°C";
                }
            }catch(Exception e){android.util.Log.w("InkHome",e.getClass().getSimpleName());}
            String value=result;
            runOnUiThread(()->{
                if(token!=request||isDestroyed())return;
                loading=false;
                if(value!=null)prefs.edit().putString("value",value).putLong("time",System.currentTimeMillis()).apply();
                weather.setText(value==null?fallback:prefix+value);
            });
        }).start();
    }
}
