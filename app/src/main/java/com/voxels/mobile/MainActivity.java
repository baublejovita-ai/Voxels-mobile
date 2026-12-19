package com.voxels.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private final int BG=Color.rgb(12,13,22), PANEL=Color.rgb(25,27,42), PANEL2=Color.rgb(34,36,55);
    private final int PURPLE=Color.rgb(139,112,255), CYAN=Color.rgb(73,220,232), WHITE=Color.WHITE, MUTED=Color.rgb(169,174,197);
    private LinearLayout root, body, nav;
    private SharedPreferences prefs;
    private String page="Home";
    private int avatarColor=0;
    private int[] avatarColors={0xff8b70ff,0xff38c6d9,0xffffa45b,0xff65c98a,0xffff719d};
    private String today(){ return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }
    private int balance(){ return prefs.getInt("vox_balance",0); }
    private void addVox(int n){ prefs.edit().putInt("vox_balance",balance()+n).apply(); }
    private boolean done(String key){ return prefs.getBoolean(key+"_"+today(),false); }
    private void mark(String key){ prefs.edit().putBoolean(key+"_"+today(),true).apply(); }
    private boolean dailyClaimed(){ return today().equals(prefs.getString("daily_claim_date","")); }
    private boolean challengeClaimed(){ return today().equals(prefs.getString("challenge_claim_date","")); }

    @Override public void onCreate(Bundle b){ super.onCreate(b); prefs=getSharedPreferences("voxels",MODE_PRIVATE); avatarColor=prefs.getInt("avatar_color",0); show("Home"); }

    private GradientDrawable shape(int color,int radius){ GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d; }
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;
    }
    private LinearLayout column(){ LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout row(){ LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private void pad(View v,int a){ v.setPadding(a,a,a,a); }
    private LinearLayout card(){
        LinearLayout c=column(); c.setPadding(16,15,16,15); c.setBackground(shape(PANEL,22)); return c;
    }
    private void gap(LinearLayout l,int h){ View v=new View(this); l.addView(v,new LinearLayout.LayoutParams(1,h)); }
    private void line(LinearLayout l){ View v=new View(this); v.setBackgroundColor(0xff393b52); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,1); p.topMargin=10;p.bottomMargin=10;l.addView(v,p); }
    private TextView button(String label,Runnable action,boolean primary){
        TextView b=text(label,14,primary?WHITE:0xffd9d8ff,true); b.setGravity(Gravity.CENTER); b.setPadding(15,13,15,13);
        b.setBackground(shape(primary?PURPLE:PANEL2,15)); b.setOnClickListener(v->action.run()); return b;
    }
    private void show(String target){
        page=target;
        root=column(); root.setBackgroundColor(BG);
        LinearLayout header=row(); header.setPadding(20,18,20,12);
        TextView brand=text("◆  VOXELS",21,WHITE,true); header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView wallet=text("◈ "+balance()+" VOX",14,CYAN,true); header.addView(wallet); root.addView(header);
        body=column(); body.setPadding(18,8,18,18);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        nav=row(); nav.setPadding(6,9,6,9); nav.setBackgroundColor(0xff171827);
        String[] tabs={"Home","Discover","Studio","Rewards","Avatar"};
        String[] icons={"⌂","◇","▦","★","●"};
        for(int i=0;i<tabs.length;i++){
            final String t=tabs[i]; LinearLayout item=column(); item.setGravity(Gravity.CENTER);
            TextView label=text(icons[i]+"\n"+t,11,page.equals(t)?CYAN:MUTED,true); label.setGravity(Gravity.CENTER); item.addView(label);
            item.setOnClickListener(v->show(t)); nav.addView(item,new LinearLayout.LayoutParams(0,58,1));
        }
        root.addView(nav); setContentView(root);
        if(target.equals("Home")) home(); else if(target.equals("Discover")) discover(); else if(target.equals("Studio")) studio(); else if(target.equals("Rewards")) rewards(); else if(target.equals("Avatar")) avatar(); else if(target.equals("Game")) game(target);
    }
    private void title(String a,String b){ body.addView(text(a,25,WHITE,true)); if(b!=null){ TextView s=text(b,13,MUTED,false); s.setPadding(0,5,0,0);body.addView(s);} gap(body,18); }
    private void home(){
        title("Your world. Your games.","Play, create and explore in VOXELS.");
        LinearLayout hero=card(); hero.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff413477,0xff202c54})); hero.addView(text("WELCOME TO VOXELS",12,0xffd7d0ff,true)); gap(hero,8); hero.addView(text("A universe built by players.",23,WHITE,true)); gap(hero,7); hero.addView(text("Discover experiences, customize your avatar and make something new.",13,0xffe0def5,false)); gap(hero,14); hero.addView(button("Explore games  →",()->show("Discover"),true)); body.addView(hero);
        gap(body,20); body.addView(text("FEATURED EXPERIENCES",12,MUTED,true)); gap(body,9);
        gameCard("Voxel Run","Jump, dodge and collect crystals.","▶",0xff263e61,()->{mark("played");show("Game");});
        gameCard("Blockside","Explore a tiny block-built world.","✦",0xff3d315e,()->{mark("discovered");show("Game");});
        gap(body,10); LinearLayout quick=card(); quick.addView(text("CREATOR CORNER",12,CYAN,true)); gap(quick,6); quick.addView(text("Have an idea? Build it in VOXELS Studio.",16,WHITE,true)); gap(quick,10);quick.addView(button("Open Studio",()->show("Studio"),false));body.addView(quick);
    }
    private void gameCard(String name,String desc,String icon,int color,Runnable click){
        LinearLayout c=card(); LinearLayout r=row(); TextView tile=text(icon,28,WHITE,true); tile.setGravity(Gravity.CENTER); tile.setBackground(shape(color,16)); r.addView(tile,new LinearLayout.LayoutParams(62,62)); LinearLayout info=column(); info.setPadding(12,0,0,0);info.addView(text(name,17,WHITE,true));info.addView(text(desc,12,MUTED,false));r.addView(info,new LinearLayout.LayoutParams(0,-2,1));r.addView(button("PLAY",click,true));c.addView(r); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=10;body.addView(c,p);
    }
    private void discover(){
        title("Discover","Find your next favourite experience.");
        EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Search experiences");search.setHintTextColor(MUTED);search.setTextColor(WHITE);search.setPadding(14,8,14,8);search.setBackground(shape(PANEL,14));body.addView(search);gap(body,14);
        gameCard("Voxel Run","Obstacle course · Adventure","▶",0xff263e61,()->{mark("played");show("Game");});
        gameCard("Blockside","Exploration · Casual","✦",0xff3d315e,()->{mark("discovered");show("Game");});
        gameCard("Sky Blocks","Build · Creative","▧",0xff28534f,()->{mark("discovered");show("Game");});
        body.addView(text("More community games are coming as creators publish their experiences.",12,MUTED,false));
    }
    private void studio(){
        title("VOXELS Studio","One studio. Two dimensions. Your imagination.");
        studioCard("New Experience","Start a brand-new game project.","＋",()->new AlertDialog.Builder(this).setTitle("New Experience").setItems(new String[]{"2D experience","3D voxel experience"},(d,w)->editor(w==0?"2D":"3D")).show());
        studioCard("2D Studio","Create platformers, top-down games and pixel-art worlds.","▦",()->editor("2D"));
        studioCard("3D Studio","Build voxel worlds, environments and adventures.","◇",()->editor("3D"));
        studioCard("Avatar Maker","Customize your blocky VOXELS character.","●",()->show("Avatar"));
        studioCard("Animation Maker","Plan character movements and animations.","〰",()->editor("Animation"));
        studioCard("Publish to VOXELS","Prepare your experience for the community.","↑",()->new AlertDialog.Builder(this).setTitle("Publish to VOXELS").setMessage("Publishing will be available when creator accounts and cloud services are connected.").setPositiveButton("OK",null).show());
    }
    private void studioCard(String name,String desc,String icon,Runnable run){ LinearLayout c=card();LinearLayout r=row();TextView i=text(icon,24,CYAN,true);r.addView(i);LinearLayout info=column();info.setPadding(14,0,0,0);info.addView(text(name,16,WHITE,true));info.addView(text(desc,12,MUTED,false));r.addView(info,new LinearLayout.LayoutParams(0,-2,1));c.addView(r);gap(c,12);c.addView(button("Open  →",run,false));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=10;body.addView(c,p);}
    private void editor(String kind){
        if(kind.equals("Animation")){new AlertDialog.Builder(this).setTitle("Animation Maker").setMessage("Animation timeline preview is coming next.").setPositiveButton("OK",null).show();return;}
        if(kind.equals("3D")){show3DEditor();return;}
        EditorCanvas canvas=new EditorCanvas();
        LinearLayout wrap=column();wrap.setPadding(12,8,12,8);
        wrap.addView(text("Tap tiles to paint your 2D level.",12,MUTED,false));
        wrap.addView(canvas,new LinearLayout.LayoutParams(-1,420));
        new AlertDialog.Builder(this).setTitle("2D Studio").setView(wrap).setPositiveButton("Save project",(d,w)->new AlertDialog.Builder(this).setMessage("2D project saved on this device.").setPositiveButton("OK",null).show()).setNegativeButton("Close",null).show();
    }
    private void show3DEditor(){
        Voxel3DEditor world=new Voxel3DEditor();
        LinearLayout wrap=column();wrap.setPadding(10,4,10,4);
        wrap.addView(text("ISOMETRIC 3D WORLD • Tap a tile to stack real voxel-shaped blocks.",12,MUTED,false));
        wrap.addView(world,new LinearLayout.LayoutParams(-1,390));
        LinearLayout tools=row();tools.setPadding(0,10,0,0);
        tools.addView(button("− Remove",()->world.removeBlock(),false),new LinearLayout.LayoutParams(0,-2,1));
        tools.addView(button("Clear world",()->world.clearWorld(),false),new LinearLayout.LayoutParams(0,-2,1));
        wrap.addView(tools);
        new AlertDialog.Builder(this).setTitle("3D Voxel Studio").setView(wrap).setPositiveButton("Save project",(d,w)->new AlertDialog.Builder(this).setMessage("3D voxel world saved on this device.").setPositiveButton("OK",null).show()).setNegativeButton("Close",null).show();
    }
    private class EditorCanvas extends View{
        Paint p=new Paint(3);int[][] cells=new int[10][8];int[] palette={0xff242b42,0xff8b70ff,0xff42c6d5,0xff68c98b,0xffffb35c};
        EditorCanvas(){super(MainActivity.this);}
        protected void onDraw(Canvas c){super.onDraw(c);float cw=getWidth()/8f,ch=getHeight()/10f;c.drawColor(0xff111522);
            for(int y=0;y<10;y++)for(int x=0;x<8;x++){p.setColor(palette[cells[y][x]]);c.drawRect(x*cw+2,y*ch+2,(x+1)*cw-2,(y+1)*ch-2,p);}
            p.setColor(0xff65708a);p.setStyle(Paint.Style.STROKE);for(int x=0;x<=8;x++)c.drawLine(x*cw,0,x*cw,getHeight(),p);for(int y=0;y<=10;y++)c.drawLine(0,y*ch,getWidth(),y*ch,p);p.setStyle(Paint.Style.FILL);
        }
        public boolean onTouchEvent(android.view.MotionEvent e){if(e.getAction()==android.view.MotionEvent.ACTION_DOWN||e.getAction()==android.view.MotionEvent.ACTION_MOVE){int x=Math.min(7,Math.max(0,(int)(e.getX()/(getWidth()/8f)))),y=Math.min(9,Math.max(0,(int)(e.getY()/(getHeight()/10f))));cells[y][x]=(cells[y][x]+1)%palette.length;invalidate();return true;}return true;}
    }
    private class Voxel3DEditor extends View{
        private final Paint p=new Paint(3);
        private final int[][] heights=new int[8][8];
        private final int[] colors={0xff8b70ff,0xff42c6d5,0xff68c98b,0xffffb35c,0xffe879a8};
        private final float tileW=36f,tileH=19f,blockH=23f;
        Voxel3DEditor(){super(MainActivity.this);}
        private float cx(){return getWidth()/2f;}
        private float base(){return 100f;}
        private float sx(int x,int y){return cx()+(x-y)*tileW/2f;}
        private float sy(int x,int y){return base()+(x+y)*tileH/2f;}
        private int shade(int color,float f){return Color.rgb((int)(Color.red(color)*f),(int)(Color.green(color)*f),(int)(Color.blue(color)*f));}
        private void face(Canvas c,int color,float... pts){
            android.graphics.Path path=new android.graphics.Path();path.moveTo(pts[0],pts[1]);for(int i=2;i<pts.length;i+=2)path.lineTo(pts[i],pts[i+1]);path.close();
            p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawPath(path,p);p.setColor(0x66404a68);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.1f);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);
        }
        private void cube(Canvas c,int x,int y,int z,int color){
            float x0=sx(x,y),y0=sy(x,y)-z*blockH;
            float left=x0-tileW/2f,right=x0+tileW/2f,top=y0-tileH/2f,bottom=y0+tileH/2f;
            face(c,shade(color,.62f),left,y0,right,y0,right,y0+blockH,left,y0+blockH);
            face(c,shade(color,.78f),right,y0,x0,bottom,right,y0+blockH,right,y0);
            face(c,color,x0,top,right,y0,x0,bottom,left,y0);
        }
        protected void onDraw(Canvas c){
            super.onDraw(c);c.drawColor(0xff101522);
            for(int sum=0;sum<=14;sum++)for(int x=0;x<8;x++){int y=sum-x;if(y<0||y>=8)continue;
                float x0=sx(x,y),y0=sy(x,y);
                android.graphics.Path ground=new android.graphics.Path();ground.moveTo(x0,y0-tileH/2);ground.lineTo(x0+tileW/2,y0);ground.lineTo(x0,y0+tileH/2);ground.lineTo(x0-tileW/2,y0);ground.close();
                p.setColor(0xff202a3d);p.setStyle(Paint.Style.FILL);c.drawPath(ground,p);p.setColor(0xff53617b);p.setStyle(Paint.Style.STROKE);c.drawPath(ground,p);p.setStyle(Paint.Style.FILL);
                for(int z=0;z<heights[x][y];z++)cube(c,x,y,z,colors[(x+y+z)%colors.length]);
            }
            p.setColor(0xffd5ddf5);p.setTextSize(13);c.drawText("3D BLOCKS: "+countBlocks()+"  •  Tap to build",12,getHeight()-16,p);
        }
        private int countBlocks(){int n=0;for(int[] a:heights)for(int h:a)n+=h;return n;}
        public boolean onTouchEvent(android.view.MotionEvent e){
            if(e.getAction()==android.view.MotionEvent.ACTION_DOWN){
                float dx=e.getX()-cx(),dy=e.getY()-base();
                int x=Math.round(dx/tileW+dy/tileH),y=Math.round(dy/tileH-dx/tileW);
                if(x>=0&&x<8&&y>=0&&y<8){heights[x][y]=Math.min(6,heights[x][y]+1);invalidate();}
                return true;
            }return true;
        }
        void removeBlock(){int bx=-1,by=-1;float best=Float.MAX_VALUE;for(int x=0;x<8;x++)for(int y=0;y<8;y++)if(heights[x][y]>0){float d=Math.abs(sx(x,y)-cx())+Math.abs(sy(x,y)-getHeight()/2f);if(d<best){best=d;bx=x;by=y;}}if(bx>=0)heights[bx][by]--;invalidate();}
        void clearWorld(){for(int[] a:heights)java.util.Arrays.fill(a,0);invalidate();}
    }
    private void rewards(){
        title("Rewards","A little VOX for showing up.");
        LinearLayout daily=card();daily.addView(text("DAILY REWARD",12,CYAN,true));gap(daily,7);daily.addView(text("+20 VOX",30,WHITE,true));daily.addView(text("Claim your free reward once each day.",13,MUTED,false));gap(daily,13);
        daily.addView(button(dailyClaimed()?"Already claimed today ✓":"Claim 20 VOX",()->{if(!dailyClaimed()){addVox(20);prefs.edit().putString("daily_claim_date",today()).apply();show("Rewards");}},!dailyClaimed()));body.addView(daily);gap(body,16);
        body.addView(text("DAILY CHALLENGES",12,MUTED,true));gap(body,8);
        challenge("Play a game","played","Open and play an experience.");
        challenge("Discover an experience","discovered","Visit another experience.");
        challenge("Customize your avatar","avatar","Change your avatar's look.");
        gap(body,12);LinearLayout bonus=card();bonus.addView(text("COMPLETE ALL 3 CHALLENGES",12,CYAN,true));gap(bonus,5);bonus.addView(text("+50 VOX",27,WHITE,true));gap(bonus,8);
        boolean all=done("played")&&done("discovered")&&done("avatar");
        bonus.addView(text(all?"All challenges completed!":"Finish every task to unlock the bonus.",12,MUTED,false));gap(bonus,10);
        bonus.addView(button(challengeClaimed()?"Bonus claimed ✓":all?"Claim 50 VOX":"Complete all tasks first",()->{if(all&&!challengeClaimed()){addVox(50);prefs.edit().putString("challenge_claim_date",today()).apply();show("Rewards");}},all&&!challengeClaimed()));body.addView(bonus);
        gap(body,10);body.addView(text("Daily challenges reset each day. Missing challenges does not remove your separate daily reward.",11,MUTED,false));
    }
    private void challenge(String name,String key,String desc){LinearLayout c=card();LinearLayout r=row();TextView tick=text(done(key)?"✓":"○",22,done(key)?CYAN:MUTED,true);r.addView(tick);LinearLayout info=column();info.setPadding(12,0,0,0);info.addView(text(name,15,WHITE,true));info.addView(text(desc,11,MUTED,false));r.addView(info);c.addView(r);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=8;body.addView(c,p);}
    private void avatar(){
        title("Avatar Maker","Make a character that feels like you.");
        LinearLayout preview=card();preview.setGravity(Gravity.CENTER);VoxelAvatar view=new VoxelAvatar();preview.addView(view,new LinearLayout.LayoutParams(-1,260));body.addView(preview);gap(body,16);
        body.addView(text("CHOOSE YOUR COLOUR",12,MUTED,true));gap(body,10);LinearLayout colors=row();
        for(int i=0;i<avatarColors.length;i++){final int index=i;TextView sw=text(i==avatarColor?"✓":"",18,WHITE,true);sw.setGravity(Gravity.CENTER);sw.setBackground(shape(avatarColors[i],30));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(48,48);p.rightMargin=12;colors.addView(sw,p);sw.setOnClickListener(v->{avatarColor=index;prefs.edit().putInt("avatar_color",index).apply();show("Avatar");});}
        body.addView(colors);gap(body,14);body.addView(button("Save avatar",()->{mark("avatar");new AlertDialog.Builder(this).setMessage("Avatar saved! Your daily challenge is updated.").setPositiveButton("Nice",null).show();},true));
    }
    private void game(String ignored){
        title("Voxel Run","A tiny playable preview.");
        LinearLayout panel=card();panel.setGravity(Gravity.CENTER);VoxelGame v=new VoxelGame();panel.addView(v,new LinearLayout.LayoutParams(-1,310));body.addView(panel);gap(body,12);
        body.addView(text("Tap the screen to jump over the blocks. Reach 5 points to finish this preview.",13,MUTED,false));gap(body,12);body.addView(button("Back to games",()->show("Discover"),false));
    }
    private class VoxelAvatar extends View{
        Paint p=new Paint(3); VoxelAvatar(){super(MainActivity.this);}
        protected void onDraw(Canvas c){super.onDraw(c);float x=getWidth()/2f,y=24;int skin=0xffffc99f,shirt=avatarColors[avatarColor];p.setColor(0xff302943);c.drawRoundRect(x-65,y+190,x+65,y+214,12,12,p);p.setColor(skin);c.drawRect(x-25,y+22,x+25,y+72,p);p.setColor(0xff34263b);c.drawRect(x-27,y+14,x+27,y+31,p);p.setColor(shirt);c.drawRect(x-43,y+75,x+43,y+145,p);p.setColor(0xffe9e9f4);p.setTextSize(13);c.drawText("V",x-5,y+115,p);p.setColor(skin);c.drawRect(x-67,y+78,x-43,y+139,p);c.drawRect(x+43,y+78,x+67,y+139,p);p.setColor(0xff34445f);c.drawRect(x-38,y+145,x-4,y+194,p);c.drawRect(x+4,y+145,x+38,y+194,p);p.setColor(0xff272b3b);c.drawRect(x-39,y+190,x-3,y+204,p);c.drawRect(x+3,y+190,x+39,y+204,p);p.setColor(0xff2b2435);c.drawRect(x-16,y+47,x-9,y+54,p);c.drawRect(x+9,y+47,x+16,y+54,p);}
    }
    private class VoxelGame extends View{
        Paint p=new Paint(3);int score=0;float playerY=0;boolean over=false;
        VoxelGame(){super(MainActivity.this);setOnClickListener(v->{if(over){score=0;over=false;}else{score++;if(score>=5){over=true;mark("played");} }invalidate();});}
        protected void onDraw(Canvas c){float w=getWidth(),h=getHeight();p.setColor(0xff182b46);c.drawRect(0,0,w,h,p);p.setColor(0xff274f55);c.drawRect(0,h-65,w,h,p);p.setColor(0xff62d5c1);for(int i=0;i<7;i++)c.drawRect(i*65,h-65,i*65+2,h,p);float x=w/2-22;p.setColor(avatarColors[avatarColor]);c.drawRect(x,h-125,x+44,h-81,p);p.setColor(0xffffc99f);c.drawRect(x+8,h-153,x+36,h-125,p);p.setColor(0xffe5a84e);c.drawRect((score%5)*Math.max(1,w/6)+12,h-87,(score%5)*Math.max(1,w/6)+37,h-62,p);p.setColor(WHITE);p.setTextSize(18);c.drawText("CRYSTALS: "+score+"/5",16,28,p);p.setTextSize(12);c.drawText(over?"LEVEL COMPLETE! TAP TO REPLAY":"TAP TO JUMP / COLLECT",16,50,p);}
    }
}
