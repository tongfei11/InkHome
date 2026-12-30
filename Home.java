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
    TextView weather, count;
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
    void rule(LinearLayout root){
        View line=new View(this); line.setBackgroundColor(0xff222222); root.addView(line,-1,2);
    }
    public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("local",0);
        if(!prefs.contains("city"))prefs.edit().putString("city","安徽省|合肥市|合肥|31.8206|117.2273").apply();
        getWindow().setStatusBarColor(0xffffffff);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        LinearLayout root=row(); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xffffffff); root.setPadding(dp(12),dp(8),dp(12),0);
        TextClock clock=new TextClock(this);
        clock.setFormat12Hour("HH:mm"); clock.setFormat24Hour("HH:mm");
        clock.setTextSize(54); clock.setGravity(Gravity.CENTER); clock.setTextColor(0xff000000);
        root.addView(clock,-1,dp(78));
        weather=label("选择城市",18); weather.setOnClickListener(v->choose());
        root.addView(weather,-1,dp(58)); rule(root);
        grid=row(); grid.setOrientation(LinearLayout.VERTICAL);
        root.addView(grid,new LinearLayout.LayoutParams(-1,0,1)); rule(root);
        LinearLayout nav=row();
        TextView prev=label("‹ 上一页",16), next=label("下一页 ›",16);
        count=label("",16);
        prev.setOnClickListener(v->{turnPage(-1);});
        next.setOnClickListener(v->{turnPage(1);});
        cell(nav,prev); cell(nav,count); cell(nav,next); root.addView(nav,-1,dp(54));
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

    int pages(){return Math.max(1,(apps.size()+15)/16);}
    public void onBackPressed(){page=0;render();}
    protected void onNewIntent(Intent i){super.onNewIntent(i);page=0;}
    final Runnable tick=new Runnable(){
        public void run(){refresh();weather.postDelayed(this,60000);}
    };
    protected void onPause(){
        weather.removeCallbacks(tick);
        super.onPause();
    }
    protected void onResume(){
        super.onResume();
        PackageManager pm=getPackageManager();
        apps=pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
        Collections.sort(apps,new ResolveInfo.DisplayNameComparator(pm));
        render(); tick.run();
    }
    android.graphics.drawable.Drawable iconFor(ResolveInfo app){
        ActivityInfo info=app.activityInfo;
        String key=info.packageName;
        if(key.equals("com.android.contacts") && info.name.endsWith("ForDialpad"))key="dial";
        switch(key){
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

    void render(){
        page=Math.min(page,pages()-1);
        count.setText((page+1)+" / "+pages());
        grid.removeAllViews();
        for(int i=0;i<4;i++){
            LinearLayout r=row();
            grid.addView(r,new LinearLayout.LayoutParams(-1,0,1));
            for(int j=0;j<4;j++){
                int k=page*16+i*4+j;
                if(k>=apps.size()){cell(r,new View(this));continue;}
                ResolveInfo a=apps.get(k);
                TextView v=label(a.loadLabel(getPackageManager()).toString(),14);
                v.setSingleLine(true);
                v.setIncludeFontPadding(false);
                LinearLayout tile=row();
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setGravity(Gravity.CENTER);
                ImageView image=new ImageView(this);
                image.setImageDrawable(iconFor(a));
                tile.addView(image,dp(46),dp(46));
                tile.addView(v,-1,dp(25));
                
                v.setPadding(dp(1),dp(4),dp(1),0);
                tile.setOnClickListener(x->{
                    try{startActivity(Intent.makeMainActivity(new ComponentName(a.activityInfo.packageName,a.activityInfo.name))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));}
                    catch(RuntimeException e){Toast.makeText(this,"应用暂不可用",0).show();}
                });
                cell(r,tile);
            }
        }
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
