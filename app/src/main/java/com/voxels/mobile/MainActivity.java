package com.voxels.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;
import android.text.Editable;
import android.text.TextWatcher;
import android.graphics.drawable.GradientDrawable;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;
import android.opengl.GLSurfaceView.Renderer;

public class MainActivity extends Activity {
    private static final int BG = 0xff0c0d16;
    private static final int PANEL = 0xff191b2a;
    private static final int PURPLE = 0xff8b70ff;
    private static final int CYAN = 0xff49dce8;
    private static final int WHITE = 0xffffffff;
    private static final int MUTED = 0xffa9aec5;

    private LinearLayout root, body;
    private VoxelWorldView activeWorld;
    private SharedPreferences prefs;
    private String currentPage = "Home";
    private String selectedCategory = "All";
    private int avatarColor;
    private final int[] avatarColors = {
        0xff8b70ff, 0xff38c6d9, 0xffffa45b, 0xff65c98a, 0xffff719d, 0xffe6d76b
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("voxels_clean", MODE_PRIVATE);
        avatarColor = prefs.getInt("avatar_color", 0);
        showPage("Home");
    }

    @Override protected void onPause() {
        if (activeWorld != null) activeWorld.onPause();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (activeWorld != null) activeWorld.onResume();
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }
    private GradientDrawable gradient(int start,int end,int radius) {
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{start,end});
        d.setCornerRadius(radius); return d;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout horizontal() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private void space(LinearLayout parent, int height) {
        View v = new View(this);
        parent.addView(v, new LinearLayout.LayoutParams(1, height));
    }

    private LinearLayout card() {
        LinearLayout c = vertical();
        c.setPadding(16, 15, 16, 15);
        c.setBackground(rounded(PANEL, 20));
        return c;
    }

    private TextView actionButton(String title, Runnable action, boolean primary) {
        TextView b = label(title, 14, primary ? WHITE : 0xffdedaff, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(14, 12, 14, 12);
        b.setBackground(rounded(primary ? PURPLE : 0xff292b40, 14));
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private int voxBalance() {
        return prefs.getInt("vox_balance", 0);
    }

    private String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private boolean claimedDaily() {
        return today().equals(prefs.getString("daily_date", ""));
    }

    private boolean taskDone(String task) {
        return prefs.getBoolean(task + "_" + today(), false);
    }

    private void completeTask(String task) {
        prefs.edit().putBoolean(task + "_" + today(), true).apply();
    }

    private void showPage(String page) {
        if (activeWorld != null) {
            activeWorld.onPause();
            activeWorld = null;
        }
        currentPage = page;
        root = vertical();
        root.setBackgroundColor(BG);

        LinearLayout header = horizontal();
        header.setPadding(20, 17, 20, 13);
        LinearLayout brand=vertical();
        LinearLayout brandLine=horizontal();
        TextView mark=label("V",18,WHITE,true); mark.setGravity(Gravity.CENTER);
        mark.setBackground(gradient(0xff9a7cff,0xff4a63d8,12));
        brandLine.addView(mark,new LinearLayout.LayoutParams(34,34));
        brandLine.addView(label("  VOXELS",20,WHITE,true));
        brand.addView(brandLine);
        brand.addView(label("PLAY  ·  CREATE  ·  EXPLORE",8,MUTED,true));
        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView wallet=label("◆  "+voxBalance()+" VOX",12,CYAN,true);
        wallet.setPadding(13,10,13,10); wallet.setBackground(rounded(0xff172632,18));
        wallet.setOnClickListener(v->showPage("Rewards")); header.addView(wallet);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        body = vertical();
        body.setPadding(18, 8, 18, 18);
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout nav = horizontal();
        nav.setPadding(5, 8, 5, 8);
        nav.setBackgroundColor(0xff171827);
        String[] names = {"Home", "Discover", "Studio", "Rewards", "Avatar"};
        String[] icons = {"⌂", "◇", "▦", "★", "●"};
        for (int i = 0; i < names.length; i++) {
            final String target = names[i];
            LinearLayout item = vertical();
            item.setGravity(Gravity.CENTER);
            TextView icon=label(icons[i],18,page.equals(target)?CYAN:MUTED,true);
            icon.setGravity(Gravity.CENTER);
            TextView caption=label(target,10,page.equals(target)?WHITE:MUTED,page.equals(target));
            caption.setGravity(Gravity.CENTER);
            item.addView(icon); item.addView(caption);
            if(page.equals(target)) item.setBackground(rounded(0xff252840,14));
            item.setOnClickListener(v->showPage(target));
            nav.addView(item, new LinearLayout.LayoutParams(0, 56, 1));
        }
        root.addView(nav);
        setContentView(root);

        switch (page) {
            case "Home": buildHome(); break;
            case "Discover": buildDiscover(); break;
            case "Studio": buildStudio(); break;
            case "Rewards": buildRewards(); break;
            case "Avatar": buildAvatar(); break;
        }
    }

    private void pageTitle(String title, String subtitle) {
        body.addView(label(title, 25, WHITE, true));
        if (subtitle != null) {
            TextView sub = label(subtitle, 13, MUTED, false);
            sub.setPadding(0, 5, 0, 0);
            body.addView(sub);
        }
        space(body, 18);
    }

    private void buildHome() {
        pageTitle("Your world. Your games.", "Play, create and explore in VOXELS.");
        LinearLayout hero=card(); hero.setPadding(19,20,19,18);
        hero.setBackground(gradient(0xff493b82,0xff182e4a,22));
        hero.addView(label("✦  THE VOXELS UNIVERSE",11,0xffddd6ff,true));
        space(hero,12);
        hero.addView(label("Your next world\nawaits.",27,WHITE,true));
        space(hero,8);
        hero.addView(label("Play something new. Create something original. Make it yours.",13,0xffe0def5,false));
        space(hero,16);
        hero.addView(actionButton("Explore experiences   →",()->showPage("Discover"),true));
        body.addView(hero);
        space(body, 20);
        body.addView(label("FEATURED EXPERIENCES", 12, MUTED, true));
        space(body, 9);
        experienceCard("Voxel Run", "Jump, dodge and collect crystals.", "▶", 0xff263e61);
        experienceCard("Blockside", "Explore a tiny block-built world.", "✦", 0xff3d315e);
        LinearLayout creator = card();
        creator.addView(label("CREATOR CORNER", 12, CYAN, true));
        space(creator, 7);
        creator.addView(label("Have an idea? Build it in VOXELS Studio.", 16, WHITE, true));
        space(creator, 10);
        creator.addView(actionButton("Open Studio", () -> showPage("Studio"), false));
        body.addView(creator);
    }

    private void experienceCard(String name, String description, String icon, int tileColor) {
        LinearLayout c = card();
        LinearLayout row = horizontal();
        TextView tile = label(icon, 27, WHITE, true);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(gradient(tileColor,0xff20263c,16));
        row.addView(tile,new LinearLayout.LayoutParams(64,64));
        LinearLayout details = vertical();
        details.setPadding(12, 0, 0, 0);
        details.addView(label(name, 16, WHITE, true));
        details.addView(label(description, 12, MUTED, false));
        row.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(actionButton("PLAY", () -> {
            completeTask("played");
            completeTask("discovered");
            showGamePreview();
        }, true));
        c.addView(row);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = 10;
        body.addView(c, p);
    }

    private void buildDiscover() {
        pageTitle("Discover", "Find a world that matches your mood.");
        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setTextColor(WHITE);
        search.setHintTextColor(MUTED);
        search.setHint("⌕   Search experiences");
        search.setPadding(16, 11, 16, 11);
        search.setBackground(rounded(PANEL, 15));
        body.addView(search);
        space(body, 13);

        LinearLayout filters = horizontal();
        String[] categories = {"All", "Adventure", "Explore", "Build"};
        for (String category : categories) {
            TextView chip = label(category, 11, selectedCategory.equals(category) ? WHITE : MUTED, true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(14, 9, 14, 9);
            chip.setBackground(rounded(selectedCategory.equals(category) ? 0xff51418d : PANEL, 18));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.rightMargin = 7;
            filters.addView(chip, cp);
            chip.setOnClickListener(v -> { selectedCategory = category; showPage("Discover"); });
        }
        body.addView(filters);
        space(body, 17);
        body.addView(label("EXPERIENCES", 12, MUTED, true));
        space(body, 9);
        LinearLayout results = vertical();
        body.addView(results);

        Runnable refresh = () -> {
            results.removeAllViews();
            String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            String[][] games = {
                {"Voxel Run","Adventure","Obstacle course · Collect crystals","▶"},
                {"Blockside","Explore","A calm block-built world","✦"},
                {"Sky Blocks","Build","Create your sky island","▧"}
            };
            int[] colors = {0xff263e61,0xff3d315e,0xff28534f};
            for (int i=0;i<games.length;i++) {
                String[] g=games[i];
                if (!selectedCategory.equals("All") && !selectedCategory.equals(g[1])) continue;
                if (!g[0].toLowerCase(Locale.ROOT).contains(query) && !g[2].toLowerCase(Locale.ROOT).contains(query)) continue;
                LinearLayout item=card();
                LinearLayout line=horizontal();
                TextView cover=label(g[3],25,WHITE,true);
                cover.setGravity(Gravity.CENTER);
                cover.setBackground(gradient(colors[i],0xff20263c,15));
                line.addView(cover,new LinearLayout.LayoutParams(58,58));
                LinearLayout info=vertical();info.setPadding(12,0,0,0);
                info.addView(label(g[0],16,WHITE,true));
                info.addView(label(g[1]+"  ·  Experience",10,CYAN,true));
                line.addView(info,new LinearLayout.LayoutParams(0,-2,1));
                item.addView(line);space(item,10);
                item.addView(label(g[2],12,MUTED,false));space(item,11);
                item.addView(actionButton("PLAY  →",()->{
                    completeTask("played");completeTask("discovered");showGamePreview();
                },true));
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
                p.bottomMargin=10;results.addView(item,p);
            }
            if(results.getChildCount()==0) results.addView(label("No experiences found. Try another search.",13,MUTED,false));
        };
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count) { refresh.run(); }
            @Override public void afterTextChanged(Editable e) {}
        });
        refresh.run();
    }

    private void buildStudio() {
        pageTitle("VOXELS Studio", "Everything starts with an idea.");
        LinearLayout hero=card();
        hero.setPadding(18,19,18,18);
        hero.setBackground(gradient(0xff463878,0xff1a2945,20));
        hero.addView(label("CREATOR SPACE",11,0xffd9d2ff,true));
        space(hero,9);
        hero.addView(label("Build your\nown universe.",25,WHITE,true));
        space(hero,7);
        hero.addView(label("Create in 2D or 3D, then bring your world to life.",12,0xffdeddf2,false));
        space(hero,14);
        hero.addView(actionButton("＋  New experience",()->new AlertDialog.Builder(this)
            .setTitle("New Experience")
            .setItems(new String[]{"2D experience","3D voxel experience"},(d,w)->{
                if(w==0)open2DEditor();else open3DEditor();
            }).show(),true));
        body.addView(hero);
        space(body,19);
        body.addView(label("CREATE TOOLS",12,MUTED,true));
        space(body,9);
        studioCard("2D Studio","Build platformers, pixel art and top-down games.","▦",this::open2DEditor);
        studioCard("3D Studio","Shape voxel worlds with a real 3D camera.","◇",this::open3DEditor);
        studioCard("Avatar Maker","Make a character that represents you.","●",()->showPage("Avatar"));
        studioCard("Animation Maker","Character animation tools are coming next.","〰",()->new AlertDialog.Builder(this)
            .setTitle("Animation Maker").setMessage("This tool is planned for a future update.")
            .setPositiveButton("OK",null).show());
        studioCard("Publish to VOXELS","Get your creation ready for the community.","↑",()->new AlertDialog.Builder(this)
            .setTitle("Publishing").setMessage("Online publishing is not connected yet. Your projects are saved locally on this device.")
            .setPositiveButton("OK",null).show());
    }

    private void studioCard(String title, String description, String icon, Runnable open) {
        LinearLayout c = card();
        LinearLayout row = horizontal();
        row.addView(label(icon, 24, CYAN, true));
        LinearLayout details = vertical();
        details.setPadding(13, 0, 0, 0);
        details.addView(label(title, 16, WHITE, true));
        details.addView(label(description, 12, MUTED, false));
        row.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(row);
        space(c, 12);
        c.addView(actionButton("Open  →", open, false));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = 10;
        body.addView(c, p);
    }

    private void open2DEditor() {
        final int[][] tiles = new int[12][9];
        String savedTiles = prefs.getString("2d_world_main", "");
        if (savedTiles.length() == 108) {
            int at = 0;
            for (int y=0;y<12;y++) for (int x=0;x<9;x++) {
                int value = savedTiles.charAt(at++) - '0';
                tiles[y][x] = value >= 0 && value < 5 ? value : 0;
            }
        }
        final View canvas = new View(this) {
            private final android.graphics.Paint paint = new android.graphics.Paint(3);
            @Override protected void onDraw(android.graphics.Canvas c) {
                float cw = getWidth() / 9f, ch = getHeight() / 12f;
                c.drawColor(0xff101522);
                int[] palette = {0xff242b42, 0xff8b70ff, 0xff42c6d5, 0xff68c98b, 0xffffb35c};
                for (int y = 0; y < 12; y++) for (int x = 0; x < 9; x++) {
                    paint.setColor(palette[tiles[y][x]]);
                    c.drawRect(x*cw+2, y*ch+2, (x+1)*cw-2, (y+1)*ch-2, paint);
                }
            }
            @Override public boolean onTouchEvent(MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
                    int x = Math.max(0, Math.min(8, (int)(e.getX()/(getWidth()/9f))));
                    int y = Math.max(0, Math.min(11, (int)(e.getY()/(getHeight()/12f))));
                    tiles[y][x] = (tiles[y][x] + 1) % 5;
                    invalidate();
                    return true;
                }
                return true;
            }
        };
        LinearLayout panel = vertical();
        panel.setPadding(10, 8, 10, 8);
        panel.addView(label("2D TILE EDITOR", 12, MUTED, true));
        panel.addView(canvas, new LinearLayout.LayoutParams(-1, 460));
        new AlertDialog.Builder(this).setTitle("2D Studio").setView(panel)
            .setPositiveButton("Save locally", (d, w) -> {
                StringBuilder data = new StringBuilder(108);
                for (int y=0;y<12;y++) for (int x=0;x<9;x++) data.append((char)('0'+tiles[y][x]));
                prefs.edit().putString("2d_world_main", data.toString()).apply();
                Toast.makeText(this, "2D world saved on this device", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Close", null).show();
    }

    private void open3DEditor() {
        LinearLayout screen = vertical();
        screen.setBackgroundColor(BG);

        LinearLayout top = horizontal();
        top.setPadding(16, 13, 16, 10);
        TextView back = actionButton("‹", () -> showPage("Studio"), false);
        top.addView(back, new LinearLayout.LayoutParams(44, 42));
        LinearLayout titleGroup = vertical();
        titleGroup.setPadding(12, 0, 0, 0);
        titleGroup.addView(label("3D WORLD BUILDER", 16, WHITE, true));
        titleGroup.addView(label("Untitled world  ·  Auto-saved", 11, MUTED, false));
        top.addView(titleGroup, new LinearLayout.LayoutParams(0, -2, 1));
        screen.addView(top);

        VoxelWorldView world = new VoxelWorldView(this);
        activeWorld = world;
        screen.addView(world, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout editorPanel = vertical();
        editorPanel.setPadding(14, 11, 14, 12);
        editorPanel.setBackground(rounded(0xff141624, 20));

        LinearLayout paletteHeader = horizontal();
        paletteHeader.addView(label("BLOCK PALETTE", 11, MUTED, true),
            new LinearLayout.LayoutParams(0, -2, 1));
        paletteHeader.addView(label("Tap a block to select", 10, MUTED, false));
        editorPanel.addView(paletteHeader);
        space(editorPanel, 9);

        LinearLayout palette = horizontal();
        int[] colors = {0xff7d6cff,0xff35c8d8,0xff4dc17b,0xffffad55,
            0xffed648e,0xffb7c0d8,0xff79533e,0xfff0d978};
        for (int i=0;i<colors.length;i++) {
            final int type=i;
            TextView swatch=label(" ",16,WHITE,true);
            swatch.setGravity(Gravity.CENTER);
            swatch.setBackground(rounded(colors[i],12));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,38,1);
            p.setMargins(2,0,2,0);
            palette.addView(swatch,p);
            swatch.setOnClickListener(v -> {
                world.selectBlock(type);
                world.setEraseMode(false);
                Toast.makeText(this,"Block selected",Toast.LENGTH_SHORT).show();
            });
        }
        editorPanel.addView(palette);
        space(editorPanel, 10);

        LinearLayout tools = horizontal();
        tools.addView(actionButton("Undo", world::undo, false),
            new LinearLayout.LayoutParams(0,42,1));
        final TextView[] eraseButtonRef = new TextView[1];
        TextView eraseButton=actionButton("Erase", () -> {
            boolean next=!world.isEraseMode();
            world.setEraseMode(next);
            eraseButtonLabel(eraseButtonRef[0],next);
        }, false);
        eraseButtonRef[0]=eraseButton;
        tools.addView(eraseButton,new LinearLayout.LayoutParams(0,42,1));
        tools.addView(actionButton("Clear", () -> new AlertDialog.Builder(this)
            .setTitle("Clear this world?")
            .setMessage("This removes every block from the current world. You can use Undo immediately afterwards.")
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Clear", (d,w) -> world.clearWorld()).show(),
            false),new LinearLayout.LayoutParams(0,42,1));
        tools.addView(actionButton("Save", () -> {
            world.saveWorld();
            Toast.makeText(this,"World saved on this device",Toast.LENGTH_SHORT).show();
        }, true),new LinearLayout.LayoutParams(0,42,1));
        editorPanel.addView(tools);
        screen.addView(editorPanel);
        setContentView(screen);
    }

    private void eraseButtonLabel(TextView button, boolean enabled) {
        button.setText(enabled ? "Erase: ON" : "Erase");
        button.setBackground(rounded(enabled ? 0xffa43d63 : 0xff292b40, 14));
    }

    private void buildRewards() {
        pageTitle("Rewards", "A little VOX for showing up.");
        LinearLayout daily = card();
        daily.addView(label("DAILY REWARD", 12, CYAN, true));
        space(daily, 7);
        daily.addView(label("+20 VOX", 30, WHITE, true));
        daily.addView(label("Claim once each day.", 13, MUTED, false));
        space(daily, 12);
        boolean claimed = claimedDaily();
        daily.addView(actionButton(claimed ? "Already claimed today ✓" : "Claim 20 VOX", () -> {
            if (!claimedDaily()) {
                prefs.edit().putInt("vox_balance", voxBalance() + 20)
                    .putString("daily_date", today()).apply();
                showPage("Rewards");
            }
        }, !claimed));
        body.addView(daily);
        space(body, 15);
        int completedCount = (taskDone("played") ? 1 : 0) + (taskDone("discovered") ? 1 : 0) + (taskDone("avatar") ? 1 : 0);
        LinearLayout progress = card();
        LinearLayout progressHead = horizontal();
        progressHead.addView(label("TODAY'S PROGRESS", 11, MUTED, true), new LinearLayout.LayoutParams(0, -2, 1));
        progressHead.addView(label(completedCount + " / 3", 12, CYAN, true));
        progress.addView(progressHead);
        space(progress, 10);
        LinearLayout segments = horizontal();
        String[] progressKeys = {"played","discovered","avatar"};
        for (String key : progressKeys) {
            View segment = new View(this);
            segment.setBackground(rounded(taskDone(key) ? 0xff62d9a1 : 0xff30344a, 5));
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, 7, 1);
            sp.rightMargin = 5;
            segments.addView(segment, sp);
        }
        progress.addView(segments);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(-1, -2);
        progressParams.bottomMargin = 14;
        body.addView(progress, progressParams);
        body.addView(label("DAILY CHALLENGES", 12, MUTED, true));
        space(body, 8);
        challengeCard("Play a game", "played");
        challengeCard("Discover an experience", "discovered");
        challengeCard("Customize your avatar", "avatar");
        boolean all = taskDone("played") && taskDone("discovered") && taskDone("avatar");
        boolean bonusClaimed = today().equals(prefs.getString("bonus_date", ""));
        LinearLayout bonus = card();
        bonus.addView(label("COMPLETE ALL 3 CHALLENGES", 12, CYAN, true));
        space(bonus, 5);
        bonus.addView(label("+50 VOX", 27, WHITE, true));
        space(bonus, 8);
        bonus.addView(actionButton(bonusClaimed ? "Bonus claimed ✓" : all ? "Claim 50 VOX" : "Complete all tasks first", () -> {
            if (all && !today().equals(prefs.getString("bonus_date", ""))) {
                prefs.edit().putInt("vox_balance", voxBalance() + 50)
                    .putString("bonus_date", today()).apply();
                showPage("Rewards");
            }
        }, all && !bonusClaimed));
        body.addView(bonus);
    }

    private void challengeCard(String title, String key) {
        LinearLayout c = card();
        c.addView(label((taskDone(key) ? "✓  " : "○  ") + title, 15, WHITE, true));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = 8;
        body.addView(c, p);
    }

    private void buildAvatar() {
        pageTitle("Avatar Maker", "Choose your character colour.");
        LinearLayout preview = card();
        preview.setGravity(Gravity.CENTER);
        AvatarPreview character = new AvatarPreview();
        preview.addView(character, new LinearLayout.LayoutParams(-1, 250));
        body.addView(preview);
        space(body, 15);
        body.addView(label("COLOURS", 12, MUTED, true));
        space(body, 10);
        LinearLayout colors = horizontal();
        for (int i = 0; i < avatarColors.length; i++) {
            final int selected = i;
            TextView swatch = label(i == avatarColor ? "✓" : "", 18, WHITE, true);
            swatch.setGravity(Gravity.CENTER);
            swatch.setBackground(rounded(avatarColors[i], 30));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(48, 48);
            p.rightMargin = 10;
            colors.addView(swatch, p);
            swatch.setOnClickListener(v -> {
                avatarColor = selected;
                prefs.edit().putInt("avatar_color", selected).apply();
                showPage("Avatar");
            });
        }
        body.addView(colors);
        space(body, 15);
        body.addView(actionButton("Save avatar", () -> {
            completeTask("avatar");
            Toast.makeText(this, "Avatar saved!", Toast.LENGTH_SHORT).show();
        }, true));
    }

    private class AvatarPreview extends View {
        private final android.graphics.Paint p = new android.graphics.Paint(3);
        AvatarPreview() { super(MainActivity.this); }
        @Override protected void onDraw(android.graphics.Canvas c) {
            float x = getWidth()/2f, y = 20;
            p.setColor(0xffffc99f); c.drawRect(x-25,y+20,x+25,y+70,p);
            p.setColor(0xff34263b); c.drawRect(x-27,y+12,x+27,y+30,p);
            p.setColor(avatarColors[avatarColor]); c.drawRect(x-43,y+73,x+43,y+145,p);
            p.setColor(0xffe9e9f4); p.setTextSize(13); c.drawText("V",x-5,y+115,p);
            p.setColor(0xffffc99f); c.drawRect(x-65,y+78,x-43,y+137,p); c.drawRect(x+43,y+78,x+65,y+137,p);
            p.setColor(0xff34445f); c.drawRect(x-37,y+145,x-4,y+194,p); c.drawRect(x+4,y+145,x+37,y+194,p);
            p.setColor(0xff272b3b); c.drawRect(x-39,y+190,x-3,y+204,p); c.drawRect(x+3,y+190,x+39,y+204,p);
            p.setColor(0xff2b2435); c.drawRect(x-16,y+45,x-9,y+53,p); c.drawRect(x+9,y+45,x+16,y+53,p);
        }
    }

    private void showGamePreview() {
        LinearLayout screen=vertical();
        screen.setBackgroundColor(BG);
        LinearLayout top=horizontal();
        top.setPadding(16,14,16,12);
        top.addView(actionButton("‹  Back",()->showPage("Discover"),false));
        LinearLayout title=vertical();
        title.setPadding(12,0,0,0);
        title.addView(label("VOXEL RUN",16,WHITE,true));
        title.addView(label("TAP TO JUMP  ·  A MINI GAME",9,CYAN,true));
        top.addView(title);
        screen.addView(top);
        GamePreviewView game=new GamePreviewView();
        screen.addView(game,new LinearLayout.LayoutParams(-1,0,1));
        TextView hint=label("Tap anywhere to jump. Avoid the blocks and beat your best score.",11,MUTED,false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(16,10,16,15);
        screen.addView(hint);
        setContentView(screen);
    }

    private class GamePreviewView extends View {
        private final android.graphics.Paint p=new android.graphics.Paint(3);
        private float playerY, velocity, obstacleX, elapsed;
        private long lastFrame=0;
        private int score=0, best=prefs.getInt("voxel_run_best",0);
        private boolean gameOver=false;
        private final float density=getResources().getDisplayMetrics().density;
        GamePreviewView(){super(MainActivity.this);reset();}
        private float dp(float value){return value*density;}
        private void reset(){
            playerY=0;velocity=0;obstacleX=getWidth()+dp(80);score=0;
            elapsed=0;gameOver=false;lastFrame=System.nanoTime();
            invalidate();
        }
        @Override protected void onDraw(android.graphics.Canvas c){
            float w=getWidth(),h=getHeight(),ground=h-dp(72);
            c.drawColor(0xff10172a);
            p.setShader(new android.graphics.LinearGradient(0,0,w,h,0xff293a68,0xff111827,android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,p);p.setShader(null);
            p.setColor(0xff26324d);
            for(int i=0;i<7;i++){
                float sx=(i*dp(73)+dp(15))%Math.max(1,w);
                c.drawCircle(sx,dp(35+(i*29)%105),dp(2),p);
            }
            p.setColor(0xff202b43);c.drawRect(0,ground,w,h,p);
            p.setColor(0xff596a91);c.drawRect(0,ground,w,ground+dp(4),p);
            if(!gameOver){
                long now=System.nanoTime();
                float dt=Math.min(0.04f,(now-lastFrame)/1000000000f);
                lastFrame=now;elapsed+=dt;
                velocity+=dp(1850)*dt;playerY+=velocity*dt;
                float playerSize=dp(34);
                if(playerY>ground-playerSize){playerY=ground-playerSize;velocity=0;}
                obstacleX-=dp(245)*dt;
                if(obstacleX<-dp(30)){obstacleX=w+dp(40);score++;if(score>best){best=score;prefs.edit().putInt("voxel_run_best",best).apply();}}
                float px=dp(65),py=ground-playerSize-playerY;
                if(obstacleX<px+playerSize-dp(5)&&obstacleX+dp(25)>px+dp(5)&&py+playerSize>ground-dp(48)){
                    gameOver=true;
                }
            }
            float size=dp(34),px=dp(65),py=ground-size-playerY;
            p.setColor(0xff8c75ff);c.drawRoundRect(px,py,px+size,py+size,dp(7),dp(7),p);
            p.setColor(0xffffffff);c.drawCircle(px+dp(11),py+dp(12),dp(3),p);c.drawCircle(px+dp(24),py+dp(12),dp(3),p);
            p.setColor(0xff49dce8);c.drawRect(obstacleX,ground-dp(38),obstacleX+dp(25),ground,p);
            p.setColor(WHITE);p.setTextSize(dp(19));p.setTypeface(Typeface.DEFAULT_BOLD);c.drawText("SCORE  "+score,dp(18),dp(35),p);
            p.setTextSize(dp(11));p.setColor(0xffc2c9dc);c.drawText("BEST  "+best,dp(19),dp(55),p);
            if(gameOver){
                p.setColor(0xcc0b0d17);c.drawRoundRect(w/2-dp(135),h/2-dp(75),w/2+dp(135),h/2+dp(75),dp(20),dp(20),p);
                p.setColor(WHITE);p.setTextSize(dp(23));p.setTextAlign(android.graphics.Paint.Align.CENTER);
                c.drawText("RUN OVER",w/2,h/2-dp(19),p);
                p.setTextSize(dp(13));p.setColor(0xffc5c9dc);c.drawText("Score: "+score+"   ·   Best: "+best,w/2,h/2+dp(9),p);
                p.setColor(CYAN);c.drawText("TAP TO PLAY AGAIN",w/2,h/2+dp(39),p);
                p.setTextAlign(android.graphics.Paint.Align.LEFT);
            }else{
                postInvalidateDelayed(16);
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getAction()==MotionEvent.ACTION_DOWN){
                if(gameOver){reset();return true;}
                float ground=getHeight()-dp(72);
                if(playerY<=1){velocity=-dp(650);}
                return true;
            }
            return true;
        }
    }

    // Real 3D scene: OpenGL ES 2.0 cube meshes, perspective projection and orbit camera.
    private static class VoxelGLSurface extends GLSurfaceView {
        private final WorldRenderer worldRenderer;
        private float downX, downY;
        private boolean moved;

        VoxelGLSurface(Activity activity) {
            super(activity);
            setEGLContextClientVersion(2);
            worldRenderer = new WorldRenderer();
            setRenderer(worldRenderer);
            setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
            setOnTouchListener((view, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    downX = event.getX();
                    downY = event.getY();
                    moved = false;
                    return true;
                }
                if (event.getAction() == MotionEvent.ACTION_MOVE) {
                    float dx = event.getX() - downX;
                    float dy = event.getY() - downY;
                    if (Math.abs(dx) + Math.abs(dy) > 5) moved = true;
                    worldRenderer.rotateCamera(dx * 0.6f, dy * 0.45f);
                    downX = event.getX();
                    downY = event.getY();
                    return true;
                }
                if (event.getAction() == MotionEvent.ACTION_UP) {
                    if (!moved) {
                        float nx = event.getX() / Math.max(1f, getWidth());
                        float ny = event.getY() / Math.max(1f, getHeight());
                        worldRenderer.placeAt(nx, ny);
                    }
                    return true;
                }
                return true;
            });
        }

        void addAtCenter() { queueEvent(worldRenderer::addCenter); }
        void removeAtCenter() { queueEvent(worldRenderer::removeCenter); }
        void clearWorld() { queueEvent(worldRenderer::clear); }
        @Override public void onPause() { super.onPause(); }
        @Override public void onResume() { super.onResume(); }
    }

    private static class WorldRenderer implements Renderer {
        private final int[][][] blocks = new int[9][9][9];
        private final float[] projection = new float[16];
        private final float[] view = new float[16];
        private final float[] vp = new float[16];
        private final float[] model = new float[16];
        private final float[] mvp = new float[16];
        private int program, positionHandle, colorHandle, matrixHandle;
        private FloatBuffer cubeBuffer, colorBuffer;
        private float yaw = 42f, pitch = 28f;
        private int width = 1, height = 1;
        private final float[] cubeVertices = {
            // front
            -0.5f,-0.5f, 0.5f,  0.5f,-0.5f, 0.5f,  0.5f,0.5f,0.5f,
            -0.5f,-0.5f, 0.5f,  0.5f,0.5f,0.5f, -0.5f,0.5f,0.5f,
            // back
             0.5f,-0.5f,-0.5f, -0.5f,-0.5f,-0.5f, -0.5f,0.5f,-0.5f,
             0.5f,-0.5f,-0.5f, -0.5f,0.5f,-0.5f, 0.5f,0.5f,-0.5f,
            // left
            -0.5f,-0.5f,-0.5f, -0.5f,-0.5f,0.5f, -0.5f,0.5f,0.5f,
            -0.5f,-0.5f,-0.5f, -0.5f,0.5f,0.5f, -0.5f,0.5f,-0.5f,
            // right
             0.5f,-0.5f,0.5f, 0.5f,-0.5f,-0.5f, 0.5f,0.5f,-0.5f,
             0.5f,-0.5f,0.5f, 0.5f,0.5f,-0.5f, 0.5f,0.5f,0.5f,
            // top
            -0.5f,0.5f,0.5f, 0.5f,0.5f,0.5f, 0.5f,0.5f,-0.5f,
            -0.5f,0.5f,0.5f, 0.5f,0.5f,-0.5f, -0.5f,0.5f,-0.5f,
            // bottom
            -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,-0.5f, 0.5f,-0.5f,0.5f,
            -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,0.5f, -0.5f,-0.5f,0.5f
        };
        private final float[] cubeColors = new float[36*4];

        WorldRenderer() {
            for (int face = 0; face < 6; face++) {
                float shade = face == 4 ? 1f : (face == 5 ? 0.42f : 0.72f);
                for (int i = 0; i < 6; i++) {
                    int n = (face*6+i)*4;
                    cubeColors[n] = 0.55f*shade;
                    cubeColors[n+1] = 0.43f*shade;
                    cubeColors[n+2] = 1.0f*shade;
                    cubeColors[n+3] = 1f;
                }
            }
            blocks[4][0][4] = 1;
            blocks[4][1][4] = 1;
            blocks[5][0][4] = 2;
            blocks[3][0][4] = 3;
            blocks[4][0][5] = 4;
        }

        private int compileShader(int type, String source) {
            int shader = GLES20.glCreateShader(type);
            GLES20.glShaderSource(shader, source);
            GLES20.glCompileShader(shader);
            int[] status = new int[1];
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0);
            if (status[0] == 0) {
                String error = GLES20.glGetShaderInfoLog(shader);
                GLES20.glDeleteShader(shader);
                throw new RuntimeException("Shader compile failed: " + error);
            }
            return shader;
        }

        @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
            String vertex =
                "attribute vec4 aPosition;" +
                "attribute vec4 aColor;" +
                "uniform mat4 uMVP;" +
                "varying vec4 vColor;" +
                "void main(){ gl_Position=uMVP*aPosition; vColor=aColor; }";
            String fragment =
                "precision mediump float;" +
                "varying vec4 vColor;" +
                "void main(){ gl_FragColor=vColor; }";
            int vs = compileShader(GLES20.GL_VERTEX_SHADER, vertex);
            int fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragment);
            program = GLES20.glCreateProgram();
            GLES20.glAttachShader(program, vs);
            GLES20.glAttachShader(program, fs);
            GLES20.glLinkProgram(program);
            positionHandle = GLES20.glGetAttribLocation(program, "aPosition");
            colorHandle = GLES20.glGetAttribLocation(program, "aColor");
            matrixHandle = GLES20.glGetUniformLocation(program, "uMVP");

            cubeBuffer = ByteBuffer.allocateDirect(cubeVertices.length*4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
            cubeBuffer.put(cubeVertices).position(0);
            colorBuffer = ByteBuffer.allocateDirect(cubeColors.length*4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
            colorBuffer.put(cubeColors).position(0);

            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            GLES20.glClearColor(0.055f, 0.065f, 0.105f, 1f);
        }

        @Override public void onSurfaceChanged(GL10 gl, int w, int h) {
            width = Math.max(1, w);
            height = Math.max(1, h);
            GLES20.glViewport(0, 0, width, height);
            float ratio = (float)width/(float)height;
            Matrix.frustumM(projection, 0, -ratio, ratio, -1, 1, 2.0f, 60f);
        }

        private void updateCamera() {
            double yr = Math.toRadians(yaw);
            double pr = Math.toRadians(pitch);
            float distance = 15f;
            float eyeX = (float)(Math.sin(yr)*Math.cos(pr)*distance);
            float eyeY = (float)(Math.sin(pr)*distance + 3.0f);
            float eyeZ = (float)(Math.cos(yr)*Math.cos(pr)*distance);
            Matrix.setLookAtM(view, 0, eyeX, eyeY, eyeZ, 0f, 1.5f, 0f, 0f, 1f, 0f);
            Matrix.multiplyMM(vp, 0, projection, 0, view, 0);
        }

        @Override public void onDrawFrame(GL10 gl) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
            GLES20.glUseProgram(program);
            updateCamera();
            GLES20.glEnableVertexAttribArray(positionHandle);
            GLES20.glEnableVertexAttribArray(colorHandle);
            cubeBuffer.position(0);
            colorBuffer.position(0);
            GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, cubeBuffer);
            GLES20.glVertexAttribPointer(colorHandle, 4, GLES20.GL_FLOAT, false, 0, colorBuffer);

            for (int x = 0; x < 9; x++) {
                for (int z = 0; z < 9; z++) {
                    for (int y = 0; y < 9; y++) {
                        int type = blocks[x][y][z];
                        if (type == 0) continue;
                        Matrix.setIdentityM(model, 0);
                        Matrix.translateM(model, 0, x-4f, y-0.5f, z-4f);
                        Matrix.multiplyMM(mvp, 0, vp, 0, model, 0);
                        GLES20.glUniformMatrix4fv(matrixHandle, 1, false, mvp, 0);
                        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36);
                    }
                }
            }
            GLES20.glDisableVertexAttribArray(positionHandle);
            GLES20.glDisableVertexAttribArray(colorHandle);
        }

        void rotateCamera(float dx, float dy) {
            yaw += dx;
            pitch = Math.max(8f, Math.min(78f, pitch - dy));
        }

        void placeAt(float nx, float ny) {
            int x = Math.max(0, Math.min(8, (int)(nx*9f)));
            int z = Math.max(0, Math.min(8, (int)(ny*9f)));
            for (int y = 0; y < 9; y++) {
                if (blocks[x][y][z] == 0) {
                    blocks[x][y][z] = 1 + ((x+z+y)%4);
                    return;
                }
            }
        }

        void addCenter() {
            for (int y = 0; y < 9; y++) {
                if (blocks[4][y][4] == 0) {
                    blocks[4][y][4] = 1 + (y%4);
                    return;
                }
            }
        }

        void removeCenter() {
            for (int y = 8; y >= 0; y--) {
                if (blocks[4][y][4] != 0) {
                    blocks[4][y][4] = 0;
                    return;
                }
            }
        }

        void clear() {
            for (int x=0;x<9;x++) for (int y=0;y<9;y++) for (int z=0;z<9;z++) blocks[x][y][z]=0;
        }
    }
}