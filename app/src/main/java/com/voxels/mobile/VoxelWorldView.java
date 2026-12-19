package com.voxels.mobile;

import android.content.Context;
import android.content.SharedPreferences;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.view.MotionEvent;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import java.util.Arrays;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** Persistent, touch-editable voxel world renderer. */
public final class VoxelWorldView extends GLSurfaceView {
    private final WorldRenderer world;
    private float downX, downY;
    private boolean dragged;
    private float pinchDistance;
    private boolean eraseMode;

    public VoxelWorldView(Context context) {
        super(context);
        setEGLContextClientVersion(2);
        setPreserveEGLContextOnPause(true);
        world = new WorldRenderer(context.getSharedPreferences("voxels_worlds", Context.MODE_PRIVATE));
        setRenderer(world);
        setRenderMode(RENDERMODE_CONTINUOUSLY);
        setFocusable(true);
        setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getX();
                    downY = e.getY();
                    dragged = false;
                    pinchDistance = 0f;
                    return true;
                case MotionEvent.ACTION_POINTER_DOWN:
                    pinchDistance = pointerDistance(e);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (e.getPointerCount() >= 2) {
                        float nextDistance = pointerDistance(e);
                        if (pinchDistance > 0f && nextDistance > 0f) world.zoom(pinchDistance / nextDistance);
                        pinchDistance = nextDistance;
                        dragged = true;
                        return true;
                    }
                    float dx = e.getX() - downX;
                    float dy = e.getY() - downY;
                    if (Math.abs(dx) + Math.abs(dy) > 3f) dragged = true;
                    if (dragged) world.rotate(dx * 0.48f, dy * 0.38f);
                    downX = e.getX();
                    downY = e.getY();
                    return true;
                case MotionEvent.ACTION_POINTER_UP:
                    pinchDistance = 0f;
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!dragged) {
                        final float nx = e.getX() / Math.max(1f, getWidth());
                        final float ny = e.getY() / Math.max(1f, getHeight());
                        final boolean erase = eraseMode;
                        queueEvent(() -> world.tap(nx, ny, erase));
                    }
                    performClick();
                    return true;
            }
            return true;
        });
    }

    private float pointerDistance(MotionEvent e) {
        if (e.getPointerCount() < 2) return 0f;
        float dx=e.getX(0)-e.getX(1), dy=e.getY(0)-e.getY(1);
        return (float)Math.sqrt(dx*dx+dy*dy);
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }

    public void selectBlock(int type) {
        queueEvent(() -> world.select(type));
    }
    public void setEraseMode(boolean enabled) {
        eraseMode = enabled;
    }
    public boolean isEraseMode() {
        return eraseMode;
    }
    public void undo() {
        queueEvent(world::undo);
    }
    public void clearWorld() {
        queueEvent(world::clear);
    }
    public void saveWorld() {
        queueEvent(world::save);
    }

    private static final class WorldRenderer implements Renderer {
        private static final int SIZE = 16;
        private static final int HISTORY_LIMIT = 24;
        private static final float[][] PALETTE = {
            {0.49f,0.42f,0.96f}, {0.20f,0.78f,0.86f},
            {0.30f,0.76f,0.48f}, {0.98f,0.66f,0.28f},
            {0.94f,0.39f,0.57f}, {0.72f,0.76f,0.86f},
            {0.42f,0.30f,0.22f}, {0.94f,0.86f,0.57f}
        };
        private final SharedPreferences prefs;
        private final int[][][] blocks = new int[SIZE][SIZE][SIZE];
        private final ArrayDeque<String> history = new ArrayDeque<>();
        private final float[] projection = new float[16];
        private final float[] view = new float[16];
        private final float[] vp = new float[16];
        private final float[] inverseVp = new float[16];
        private final float[] model = new float[16];
        private final float[] mvp = new float[16];
        private int program, positionHandle, shadeHandle, matrixHandle, colorHandle;
        private FloatBuffer gridBuffer;
        private final FloatBuffer[] meshPositions = new FloatBuffer[PALETTE.length];
        private final FloatBuffer[] meshShades = new FloatBuffer[PALETTE.length];
        private final int[] meshCounts = new int[PALETTE.length];
        private boolean meshDirty = true;
        private int gridVertexCount;
        private volatile float yaw = 42f, pitch = 31f, zoomDistance = 19f;
        private volatile int selected = 0;
        private int width = 1, height = 1;

        private static final float[] CUBE = {
            -0.5f,-0.5f, 0.5f,  0.5f,-0.5f, 0.5f,  0.5f,0.5f,0.5f,
            -0.5f,-0.5f, 0.5f,  0.5f,0.5f,0.5f, -0.5f,0.5f,0.5f,
             0.5f,-0.5f,-0.5f, -0.5f,-0.5f,-0.5f, -0.5f,0.5f,-0.5f,
             0.5f,-0.5f,-0.5f, -0.5f,0.5f,-0.5f, 0.5f,0.5f,-0.5f,
            -0.5f,-0.5f,-0.5f, -0.5f,-0.5f,0.5f, -0.5f,0.5f,0.5f,
            -0.5f,-0.5f,-0.5f, -0.5f,0.5f,0.5f, -0.5f,0.5f,-0.5f,
             0.5f,-0.5f,0.5f, 0.5f,-0.5f,-0.5f, 0.5f,0.5f,-0.5f,
             0.5f,-0.5f,0.5f, 0.5f,0.5f,-0.5f, 0.5f,0.5f,0.5f,
            -0.5f,0.5f,0.5f, 0.5f,0.5f,0.5f, 0.5f,0.5f,-0.5f,
            -0.5f,0.5f,0.5f, 0.5f,0.5f,-0.5f, -0.5f,0.5f,-0.5f,
            -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,-0.5f, 0.5f,-0.5f,0.5f,
            -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,0.5f, -0.5f,-0.5f,0.5f
        };

        WorldRenderer(SharedPreferences preferences) {
            prefs = preferences;
            String saved = prefs.getString("world_main", "");
            if (saved.length() == SIZE*SIZE*SIZE) {
                int at = 0;
                for (int y=0;y<SIZE;y++) for (int z=0;z<SIZE;z++) for (int x=0;x<SIZE;x++) {
                    int value = saved.charAt(at++) - '0';
                    blocks[x][y][z] = value >= 0 && value <= PALETTE.length ? value : 0;
                }
            } else {
                blocks[7][0][7]=1; blocks[7][1][7]=1;
                blocks[8][0][7]=2; blocks[6][0][7]=3;
                blocks[7][0][8]=4; blocks[7][0][6]=5;
            }
        }

        private static FloatBuffer buffer(float[] values) {
            FloatBuffer b = ByteBuffer.allocateDirect(values.length*4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
            b.put(values).position(0);
            return b;
        }

        private int shader(int type, String source) {
            int id = GLES20.glCreateShader(type);
            GLES20.glShaderSource(id, source);
            GLES20.glCompileShader(id);
            int[] ok = new int[1];
            GLES20.glGetShaderiv(id, GLES20.GL_COMPILE_STATUS, ok, 0);
            if (ok[0] == 0) {
                String error = GLES20.glGetShaderInfoLog(id);
                GLES20.glDeleteShader(id);
                throw new IllegalStateException("VOXELS shader: " + error);
            }
            return id;
        }

        @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
            String vs = "attribute vec3 aPosition; attribute float aShade; uniform mat4 uMVP; uniform vec4 uColor; varying vec4 vColor; void main(){gl_Position=uMVP*vec4(aPosition,1.0);vColor=vec4(uColor.rgb*aShade,uColor.a);}";
            String fs = "precision mediump float; varying vec4 vColor; void main(){gl_FragColor=vColor;}";
            int vertex = shader(GLES20.GL_VERTEX_SHADER, vs);
            int fragment = shader(GLES20.GL_FRAGMENT_SHADER, fs);
            program = GLES20.glCreateProgram();
            GLES20.glAttachShader(program, vertex);
            GLES20.glAttachShader(program, fragment);
            GLES20.glLinkProgram(program);
            int[] linked = new int[1];
            GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linked, 0);
            if (linked[0] == 0) throw new IllegalStateException("VOXELS shader link failed");
            positionHandle = GLES20.glGetAttribLocation(program, "aPosition");
            shadeHandle = GLES20.glGetAttribLocation(program, "aShade");
            matrixHandle = GLES20.glGetUniformLocation(program, "uMVP");
            colorHandle = GLES20.glGetUniformLocation(program, "uColor");
            gridBuffer = buildGrid();
            meshDirty = true;
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            GLES20.glDisable(GLES20.GL_CULL_FACE);
            GLES20.glClearColor(0.035f,0.043f,0.075f,1f);
        }

        private FloatBuffer buildGrid() {
            float[] lines = new float[(SIZE+1)*4*3];
            int p=0;
            float edge = SIZE/2f;
            for (int i=0;i<=SIZE;i++) {
                float v=i-edge;
                lines[p++]=v; lines[p++]=-0.505f; lines[p++]=-edge;
                lines[p++]=v; lines[p++]=-0.505f; lines[p++]=edge;
                lines[p++]=-edge; lines[p++]=-0.505f; lines[p++]=v;
                lines[p++]=edge; lines[p++]=-0.505f; lines[p++]=v;
            }
            gridVertexCount=p/3;
            return buffer(lines);
        }

        @Override public void onSurfaceChanged(GL10 gl, int w, int h) {
            width=Math.max(1,w); height=Math.max(1,h);
            GLES20.glViewport(0,0,width,height);
            float ratio=(float)width/height;
            Matrix.frustumM(projection,0,-ratio,ratio,-1,1,1.5f,70f);
        }

        private void camera() {
            double y=Math.toRadians(yaw), p=Math.toRadians(pitch);
            float distance=zoomDistance;
            float ex=(float)(Math.sin(y)*Math.cos(p)*distance);
            float ey=(float)(Math.sin(p)*distance+3.0f);
            float ez=(float)(Math.cos(y)*Math.cos(p)*distance);
            Matrix.setLookAtM(view,0,ex,ey,ez,0f,2f,0f,0f,1f,0f);
            Matrix.multiplyMM(vp,0,projection,0,view,0);
            Matrix.invertM(inverseVp,0,vp,0);
        }

        private static final float[] FACE_SHADE = {0.82f,0.66f,0.66f,0.66f,1f,0.43f};

        private static final class FloatBuilder {
            float[] values = new float[1024];
            int size = 0;
            void add(float value) {
                if (size == values.length) values = Arrays.copyOf(values, values.length*2);
                values[size++] = value;
            }
            FloatBuffer toBuffer() { return buffer(Arrays.copyOf(values,size)); }
        }

        private void rebuildMeshes() {
            FloatBuilder[] positions = new FloatBuilder[PALETTE.length];
            FloatBuilder[] shades = new FloatBuilder[PALETTE.length];
            for (int i=0;i<PALETTE.length;i++) {
                positions[i]=new FloatBuilder();
                shades[i]=new FloatBuilder();
            }
            Arrays.fill(meshCounts,0);
            for (int y=0;y<SIZE;y++) for (int z=0;z<SIZE;z++) for (int x=0;x<SIZE;x++) {
                int type=blocks[x][y][z];
                if (type==0) continue;
                int index=type-1;
                float ox=x-(SIZE-1)/2f, oy=y, oz=z-(SIZE-1)/2f;
                for (int vertex=0;vertex<36;vertex++) {
                    int p=vertex*3;
                    positions[index].add(CUBE[p]+ox);
                    positions[index].add(CUBE[p+1]+oy);
                    positions[index].add(CUBE[p+2]+oz);
                    shades[index].add(FACE_SHADE[vertex/6]);
                }
                meshCounts[index]+=36;
            }
            for (int i=0;i<PALETTE.length;i++) {
                meshPositions[i]=meshCounts[i]==0?null:positions[i].toBuffer();
                meshShades[i]=meshCounts[i]==0?null:shades[i].toBuffer();
            }
            meshDirty=false;
        }

        @Override public void onDrawFrame(GL10 gl) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);
            GLES20.glUseProgram(program);
            camera();
            if (meshDirty) rebuildMeshes();
            GLES20.glEnableVertexAttribArray(positionHandle);
            GLES20.glEnableVertexAttribArray(shadeHandle);
            Matrix.setIdentityM(model,0);
            Matrix.multiplyMM(mvp,0,vp,0,model,0);
            GLES20.glUniformMatrix4fv(matrixHandle,1,false,mvp,0);
            GLES20.glUniform4f(colorHandle,0.22f,0.27f,0.39f,1f);
            GLES20.glVertexAttribPointer(positionHandle,3,GLES20.GL_FLOAT,false,0,gridBuffer);
            GLES20.glDisableVertexAttribArray(shadeHandle);
            GLES20.glVertexAttrib1f(shadeHandle,0.42f);
            GLES20.glDrawArrays(GLES20.GL_LINES,0,gridVertexCount);
            GLES20.glEnableVertexAttribArray(shadeHandle);
            for (int type=0;type<PALETTE.length;type++) {
                if (meshCounts[type]==0) continue;
                float[] color=PALETTE[type];
                GLES20.glVertexAttribPointer(positionHandle,3,GLES20.GL_FLOAT,false,0,meshPositions[type]);
                GLES20.glVertexAttribPointer(shadeHandle,1,GLES20.GL_FLOAT,false,0,meshShades[type]);
                GLES20.glUniform4f(colorHandle,color[0],color[1],color[2],1f);
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,meshCounts[type]);
            }
            GLES20.glDisableVertexAttribArray(positionHandle);
            GLES20.glDisableVertexAttribArray(shadeHandle);
        }

        void rotate(float dx,float dy) {
            yaw+=dx;
            pitch=Math.max(9f,Math.min(78f,pitch-dy));
        }
        void zoom(float factor) {
            zoomDistance=Math.max(11f,Math.min(32f,zoomDistance*factor));
        }
        void select(int type) { selected=Math.max(0,Math.min(PALETTE.length-1,type)); }

        private void remember() {
            if (history.size()>=HISTORY_LIMIT) history.removeFirst();
            history.addLast(encode());
        }
        private String encode() {
            StringBuilder s=new StringBuilder(SIZE*SIZE*SIZE);
            for (int y=0;y<SIZE;y++) for (int z=0;z<SIZE;z++) for (int x=0;x<SIZE;x++) s.append((char)('0'+blocks[x][y][z]));
            return s.toString();
        }
        private void persist() { prefs.edit().putString("world_main",encode()).apply(); }
        void save() { persist(); }
        void clear() {
            remember();
            for (int[][] plane:blocks) for (int[] row:plane) Arrays.fill(row,0);
            meshDirty=true;
            persist();
        }
        void undo() {
            if (history.isEmpty()) return;
            String s=history.removeLast();
            int at=0;
            for (int y=0;y<SIZE;y++) for (int z=0;z<SIZE;z++) for (int x=0;x<SIZE;x++) blocks[x][y][z]=s.charAt(at++)-'0';
            meshDirty=true;
            persist();
        }

        private boolean inside(int x,int y,int z) {
            return x>=0&&x<SIZE&&y>=0&&y<SIZE&&z>=0&&z<SIZE;
        }

        private float[] unproject(float nx,float ny,float nz) {
            float[] out=new float[4];
            float[] in={(nx*2f)-1f,1f-(ny*2f),nz,1f};
            Matrix.multiplyMV(out,0,inverseVp,0,in,0);
            if (Math.abs(out[3])>0.00001f) {
                out[0]/=out[3]; out[1]/=out[3]; out[2]/=out[3];
            }
            return out;
        }

        private float hitBox(float[] origin,float[] dir,int x,int y,int z,float[] normal) {
            float cx=x-(SIZE-1)/2f, cy=y, cz=z-(SIZE-1)/2f;
            float tmin=-Float.MAX_VALUE,tmax=Float.MAX_VALUE;
            int nearAxis=-1; float nearSign=0;
            float[] o={origin[0],origin[1],origin[2]};
            float[] d={dir[0],dir[1],dir[2]};
            float[] c={cx,cy,cz};
            for (int axis=0;axis<3;axis++) {
                float min=c[axis]-0.5f,max=c[axis]+0.5f;
                if (Math.abs(d[axis])<0.000001f) {
                    if (o[axis]<min||o[axis]>max) return Float.MAX_VALUE;
                } else {
                    float t1=(min-o[axis])/d[axis],t2=(max-o[axis])/d[axis];
                    float sign=-1f;
                    if (t1>t2) { float tmp=t1;t1=t2;t2=tmp;sign=1f; }
                    if (t1>tmin) { tmin=t1;nearAxis=axis;nearSign=sign; }
                    tmax=Math.min(tmax,t2);
                    if (tmin>tmax) return Float.MAX_VALUE;
                }
            }
            float t=tmin>=0?tmin:tmax;
            if (t<0) return Float.MAX_VALUE;
            normal[0]=normal[1]=normal[2]=0;
            if (nearAxis>=0) normal[nearAxis]=nearSign;
            return t;
        }

        void tap(float nx,float ny,boolean erase) {
            camera();
            float[] near=unproject(nx,ny,-1f), far=unproject(nx,ny,1f);
            float[] dir={far[0]-near[0],far[1]-near[1],far[2]-near[2]};
            float length=(float)Math.sqrt(dir[0]*dir[0]+dir[1]*dir[1]+dir[2]*dir[2]);
            if (length<0.0001f) return;
            for (int i=0;i<3;i++) dir[i]/=length;
            float closest=Float.MAX_VALUE;
            int bx=-1,by=-1,bz=-1;
            float[] hitNormal=new float[3], tempNormal=new float[3];
            for (int y=0;y<SIZE;y++) for (int z=0;z<SIZE;z++) for (int x=0;x<SIZE;x++) {
                if (blocks[x][y][z]==0) continue;
                float t=hitBox(near,dir,x,y,z,tempNormal);
                if (t<closest) {
                    closest=t;bx=x;by=y;bz=z;
                    System.arraycopy(tempNormal,0,hitNormal,0,3);
                }
            }
            if (bx>=0) {
                if (erase) {
                    remember(); blocks[bx][by][bz]=0; meshDirty=true; persist(); return;
                }
                int tx=bx+(int)hitNormal[0], ty=by+(int)hitNormal[1], tz=bz+(int)hitNormal[2];
                if (inside(tx,ty,tz)&&blocks[tx][ty][tz]==0) {
                    remember(); blocks[tx][ty][tz]=selected+1; meshDirty=true; persist();
                }
                return;
            }
            if (Math.abs(dir[1])<0.0001f) return;
            float t=(-0.5f-near[1])/dir[1];
            if (t<0) return;
            int x=Math.round(near[0]+dir[0]*t+(SIZE-1)/2f);
            int z=Math.round(near[2]+dir[2]*t+(SIZE-1)/2f);
            if (inside(x,0,z)&&blocks[x][0][z]==0) {
                remember(); blocks[x][0][z]=selected+1; meshDirty=true; persist();
            }
        }
    }
}