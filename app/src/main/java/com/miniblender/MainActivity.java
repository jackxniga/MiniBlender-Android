package com.miniblender;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import java.util.ArrayList;
import java.util.Stack;
import org.json.JSONArray;
import org.json.JSONObject;
import android.content.Intent;
import java.io.OutputStream;

public class MainActivity extends Activity {
    private int bg = Color.rgb(16,19,25), panel = Color.rgb(28,33,42), accent = Color.rgb(91,157,255);
    private CubeView viewport;
    private TextView status, objectCount;
    private String mode = "ORBIT";
    private String renderMode = "SOLID";
    private LinearLayout root, toolbar;
    private final Stack<String> undoStack=new Stack<>(), redoStack=new Stack<>();
    private boolean playing=false;
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        buildUi();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL); return t;
    }

    private void remember(){undoStack.push(viewport.snapshot());if(undoStack.size()>40)undoStack.remove(0);redoStack.clear();}
    private void undo(){if(!undoStack.empty()){redoStack.push(viewport.snapshot());viewport.restore(undoStack.pop());updateCount();status.setText("Undo");}}
    private void redo(){if(!redoStack.empty()){undoStack.push(viewport.snapshot());viewport.restore(redoStack.pop());updateCount();status.setText("Redo");}}
    private void saveProject(){getPreferences(0).edit().putString("scene",viewport.snapshot()).apply();status.setText("Project saved on this device");}
    private void exportObj(){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("text/plain");i.putExtra(Intent.EXTRA_TITLE,"MiniBlender-scene.obj");startActivityForResult(i,41);}
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){super.onActivityResult(requestCode,resultCode,data);if(requestCode==41&&resultCode==RESULT_OK&&data!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){out.write(viewport.toObj().getBytes("UTF-8"));status.setText("OBJ exported");}catch(Exception ex){status.setText("Export failed");}}}
    private Button tool(String label, String action) {
        Button b = new Button(this); b.setText(label); b.setTextSize(12); b.setAllCaps(false);
        b.setTextColor(Color.WHITE); b.setMinWidth(dp(68)); b.setPadding(dp(8),0,dp(8),0);
        b.setBackground(shape(action.equals(mode) ? accent : Color.rgb(48,56,69), 12));
        b.setOnClickListener(v -> {
            if (action.equals("ADD")) { remember(); viewport.addCube(); updateCount(); status.setText("Cube added  •  drag to edit"); }
            else if(action.equals("SPHERE")){remember();viewport.addSphere();updateCount();status.setText("Sphere added");}
            else if (action.equals("DUP")) { remember(); viewport.duplicateCube(); updateCount(); status.setText("Cube duplicated"); }
            else if (action.equals("DELETE")) { remember(); viewport.deleteCube(); updateCount(); status.setText("Last cube deleted"); }
            else if (action.equals("RESET")) { remember(); viewport.resetView(); }
            else if(action.equals("UNDO")) undo();
            else if(action.equals("REDO")) redo();
            else if(action.equals("SAVE")) saveProject();
            else if(action.equals("EXPORT")) exportObj();
            else if(action.equals("KEY")){remember();viewport.addKeyframe();status.setText("Keyframe "+viewport.keyframes.size()+" stored");}
            else if(action.equals("PLAY")){playing=!playing;status.setText(playing?"Animation preview playing":"Animation paused");viewport.animate(playing);}
            else if (action.equals("GRID")) { viewport.grid = !viewport.grid; viewport.invalidate(); }
            else if (action.equals("RENDER")) { viewport.cycleRenderMode(); status.setText("Render preview: " + viewport.renderMode + "  •  tap Render to change"); }
            else { mode = action; status.setText(action + " mode  •  drag in viewport"); refreshTools(); }
        });
        return b;
    }

    private void refreshTools() {
        for (int i=0;i<toolbar.getChildCount();i++) {
            View v=toolbar.getChildAt(i);
            if(v instanceof Button) {
                Button b=(Button)v;
                String s=b.getText().toString();
                b.setBackground(shape(s.equals(mode) ? accent : Color.rgb(48,56,69),12));
            }
        }
    }

    private void updateCount() { objectCount.setText("Objects  " + viewport.cubes.size()); }

    private void buildUi() {
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(bg);
        LinearLayout header = new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(dp(16),dp(8),dp(12),dp(8));
        TextView brand=text("◈  MiniBlender",19,Color.WHITE); brand.setTypeface(null,1);
        header.addView(brand,new LinearLayout.LayoutParams(0,dp(48),1));
        TextView project=text("Untitled  ▾",13,Color.LTGRAY); project.setGravity(Gravity.CENTER);
        project.setPadding(dp(12),dp(8),dp(12),dp(8)); project.setBackground(shape(panel,12));
        header.addView(project); root.addView(header);

        LinearLayout sub=new LinearLayout(this); sub.setPadding(dp(16),0,dp(16),dp(8)); sub.setGravity(Gravity.CENTER_VERTICAL);
        objectCount=text("Objects  1",12,Color.LTGRAY); sub.addView(objectCount,new LinearLayout.LayoutParams(0,dp(28),1));
        TextView modeLabel=text("●  "+mode,12,accent); sub.addView(modeLabel); root.addView(sub);

        viewport=new CubeView(this); String saved=getPreferences(0).getString("scene",null); if(saved!=null)viewport.restore(saved); viewport.setBackground(shape(Color.rgb(22,27,35),16));
        LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-1,0,1); vp.setMargins(dp(10),0,dp(10),dp(8));
        root.addView(viewport,vp);

        status=text("ORBIT mode  •  drag to rotate  •  pinch to zoom",11,Color.LTGRAY);
        status.setPadding(dp(16),dp(4),dp(16),dp(8)); root.addView(status);

        HorizontalScrollView sc=new HorizontalScrollView(this); sc.setHorizontalScrollBarEnabled(false);
        toolbar=new LinearLayout(this); toolbar.setPadding(dp(10),dp(6),dp(10),dp(6)); toolbar.setGravity(Gravity.CENTER_VERTICAL);
        String[][] items={{"Orbit","ORBIT"},{"Move","MOVE"},{"Rotate","ROTATE"},{"Scale","SCALE"},{"＋ Cube","ADD"},{"Sphere","SPHERE"},{"Duplicate","DUP"},{"Delete","DELETE"},{"Undo","UNDO"},{"Redo","REDO"},{"Save","SAVE"},{"OBJ Export","EXPORT"},{"Keyframe","KEY"},{"Play","PLAY"},{"Grid","GRID"},{"Render","RENDER"},{"Reset","RESET"}};
        for(String[] item:items){ Button b=tool(item[0],item[1]); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(48)); p.setMargins(0,0,dp(7),0); toolbar.addView(b,p); }
        sc.addView(toolbar); root.addView(sc,new LinearLayout.LayoutParams(-1,dp(62)));
        TextView hint=text("MINIBLENDER  •  TOUCH WORKSPACE",9,Color.rgb(130,143,162));
        hint.setGravity(Gravity.CENTER); hint.setPadding(0,0,0,dp(8)); root.addView(hint);
        setContentView(root);
    }

    class CubeView extends View {
        Paint p=new Paint(3); ArrayList<Float> cubes=new ArrayList<>(); ArrayList<Boolean> spheres=new ArrayList<>(); ArrayList<float[]> keyframes=new ArrayList<>(); int playbackIndex=0; float playbackT=0;
        float angle=.65f, tilt=-.35f, zoom=1f, lastX,lastY,lastDistance, moveX=0, moveY=0;
        boolean grid=true; int active=-1; String renderMode="SOLID";
        final float[][] vertices={{-1,-1,-1},{1,-1,-1},{1,1,-1},{-1,1,-1},{-1,-1,1},{1,-1,1},{1,1,1},{-1,1,1}};
        final int[][] edges={{0,1},{1,2},{2,3},{3,0},{4,5},{5,6},{6,7},{7,4},{0,4},{1,5},{2,6},{3,7}};
        final int[][] faces={{0,1,2,3},{4,7,6,5},{0,4,5,1},{3,2,6,7},{0,3,7,4},{1,5,6,2}};
        CubeView(Activity c){super(c);cubes.add(1f);spheres.add(false);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        String snapshot(){try{JSONObject o=new JSONObject();JSONArray a=new JSONArray();for(float f:cubes)a.put(f);o.put("cubes",a);JSONArray types=new JSONArray();for(Boolean v:spheres)types.put(v);o.put("spheres",types);JSONArray keys=new JSONArray();for(float[] k:keyframes){JSONArray pair=new JSONArray();pair.put(k[0]);pair.put(k[1]);keys.put(pair);}o.put("keyframes",keys);o.put("angle",angle);o.put("tilt",tilt);o.put("zoom",zoom);o.put("moveX",moveX);o.put("moveY",moveY);o.put("grid",grid);o.put("render",renderMode);return o.toString();}catch(Exception e){return "{}";}}
        void restore(String data){try{JSONObject o=new JSONObject(data);JSONArray a=o.optJSONArray("cubes");if(a!=null){cubes.clear();for(int i=0;i<a.length();i++)cubes.add((float)a.optDouble(i,1));}if(cubes.isEmpty())cubes.add(1f);spheres.clear();JSONArray types=o.optJSONArray("spheres");for(int i=0;i<cubes.size();i++)spheres.add(types!=null&&types.optBoolean(i,false));keyframes.clear();JSONArray keys=o.optJSONArray("keyframes");if(keys!=null)for(int i=0;i<keys.length();i++){JSONArray pair=keys.optJSONArray(i);if(pair!=null&&pair.length()>=2)keyframes.add(new float[]{(float)pair.optDouble(0,0),(float)pair.optDouble(1,0)});}angle=(float)o.optDouble("angle",.65);tilt=(float)o.optDouble("tilt",-.35);zoom=(float)o.optDouble("zoom",1);moveX=(float)o.optDouble("moveX",0);moveY=(float)o.optDouble("moveY",0);grid=o.optBoolean("grid",true);renderMode=o.optString("render","SOLID");invalidate();}catch(Exception ignored){}}
        String toObj(){
            StringBuilder b=new StringBuilder("# MiniBlender OBJ export\n");
            int offset=1;
            for(int k=0;k<cubes.size();k++){
                float size=cubes.get(k);
                float ox=(k%3-1)*1.5f+(k==cubes.size()-1?moveX/Math.max(1f,dp(1)*80f):0);
                float oy=-(k/3)*1.2f-(k==cubes.size()-1?moveY/Math.max(1f,dp(1)*80f):0);
                b.append("o ").append(spheres.get(k)?"Sphere_":"Cube_").append(k+1).append('\n');
                if(spheres.get(k)){
                    int rings=10,segments=16;
                    for(int r=0;r<=rings;r++){
                        double phi=Math.PI*r/rings;
                        for(int s=0;s<segments;s++){
                            double theta=2*Math.PI*s/segments;
                            float x=(float)(size*Math.sin(phi)*Math.cos(theta));
                            float y=(float)(size*Math.cos(phi));
                            float z=(float)(size*Math.sin(phi)*Math.sin(theta));
                            b.append("v ").append(x+ox).append(' ').append(y+oy).append(' ').append(z).append('\n');
                        }
                    }
                    for(int r=0;r<rings;r++)for(int s=0;s<segments;s++){
                        int a=offset+r*segments+s,bb=offset+r*segments+(s+1)%segments;
                        int cc=offset+(r+1)*segments+(s+1)%segments,dd=offset+(r+1)*segments+s;
                        if(r>0)b.append("f ").append(a).append(' ').append(dd).append(' ').append(bb).append('\n');
                        if(r<rings-1)b.append("f ").append(bb).append(' ').append(dd).append(' ').append(cc).append('\n');
                    }
                    offset+=(rings+1)*segments;
                }else{
                    float[][] v={{-size,-size,-size},{size,-size,-size},{size,size,-size},{-size,size,-size},{-size,-size,size},{size,-size,size},{size,size,size},{-size,size,size}};
                    for(float[] q:v)b.append("v ").append(q[0]+ox).append(' ').append(q[1]+oy).append(' ').append(q[2]).append('\n');
                    int[][] fs={{1,2,3,4},{5,8,7,6},{1,5,6,2},{4,3,7,8},{1,4,8,5},{2,6,7,3}};
                    for(int[] face:fs)b.append("f ").append(face[0]+offset).append(' ').append(face[1]+offset).append(' ').append(face[2]+offset).append(' ').append(face[3]+offset).append('\n');
                    offset+=8;
                }
            }
            return b.toString();
        }
        void addKeyframe(){keyframes.add(new float[]{angle,tilt});invalidate();}
        void animate(boolean run){if(run){if(keyframes.size()>1){float[] a=keyframes.get(playbackIndex%keyframes.size()),b=keyframes.get((playbackIndex+1)%keyframes.size());playbackT+=.025f;if(playbackT>=1f){playbackT=0;playbackIndex=(playbackIndex+1)%keyframes.size();}angle=a[0]+(b[0]-a[0])*playbackT;tilt=a[1]+(b[1]-a[1])*playbackT;}else{angle+=.025f;}invalidate();postDelayed(()->{if(playing)animate(true);},33);}}
        void addCube(){cubes.add(1f);spheres.add(false);moveX=0;moveY=0;invalidate();}
        void addSphere(){cubes.add(1f);spheres.add(true);moveX=0;moveY=0;invalidate();}
        void duplicateCube(){if(!cubes.isEmpty()){cubes.add(cubes.get(cubes.size()-1));spheres.add(spheres.get(spheres.size()-1));moveX+=dp(18);moveY-=dp(12);invalidate();}}
        void deleteCube(){if(cubes.size()>1){cubes.remove(cubes.size()-1);spheres.remove(spheres.size()-1);moveX=0;moveY=0;invalidate();}}
        void resetView(){angle=.65f;tilt=-.35f;zoom=1f;invalidate();}
        void cycleRenderMode(){renderMode=renderMode.equals("SOLID")?"MATERIAL":renderMode.equals("MATERIAL")?"WIREFRAME":"SOLID";invalidate();}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c); float w=getWidth(),h=getHeight(),cx=w/2,cy=h/2;
            if(grid){p.setColor(Color.rgb(39,47,59));p.setStrokeWidth(1);
                for(int i=-10;i<=10;i++){float x=cx+i*dp(28);c.drawLine(x,0,x,h,p);float y=cy+i*dp(28);c.drawLine(0,y,w,y,p);}}
            p.setColor(Color.rgb(92,107,128));p.setStrokeWidth(dp(1.2f));
            c.drawLine(0,cy,w,cy,p); c.drawLine(cx,0,cx,h,p);
            float unit=Math.min(w,h)*.20f*zoom;
            for(int k=0;k<cubes.size();k++){
                float size=cubes.get(k); if(spheres.get(k)){float sx=cx+(k%3-1)*dp(30)+(k==cubes.size()-1?moveX:0),sy=cy+(k/3)*dp(24)+(k==cubes.size()-1?moveY:0),r=unit*size*.88f;p.setStyle(Paint.Style.FILL);if(!renderMode.equals("WIREFRAME")){p.setShader(new RadialGradient(sx-r*.3f,sy-r*.35f,r*1.5f,new int[]{Color.rgb(205,225,255),accent,Color.rgb(25,53,95)},null,Shader.TileMode.CLAMP));c.drawCircle(sx,sy,r,p);p.setShader(null);}p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1.6f));p.setColor(Color.rgb(20,25,34));c.drawCircle(sx,sy,r,p);c.drawOval(sx-r,sy-r*.35f,sx+r,sy+r*.35f,p);c.drawOval(sx-r*.35f,sy-r,sx+r*.35f,sy+r,p);p.setStyle(Paint.Style.FILL);continue;} float[][] pts=new float[8][2];
                for(int i=0;i<8;i++){
                    float x=vertices[i][0]*size,y=vertices[i][1]*size,z=vertices[i][2]*size;
                    float xr=(float)(x*Math.cos(angle)-z*Math.sin(angle));
                    float zr=(float)(x*Math.sin(angle)+z*Math.cos(angle));
                    float yr=(float)(y*Math.cos(tilt)-zr*Math.sin(tilt));
                    float zz=(float)(y*Math.sin(tilt)+zr*Math.cos(tilt));
                    float d=4.5f+zz; pts[i][0]=cx+xr*unit*4.5f/d+(k%3-1)*dp(30)+(k==cubes.size()-1?moveX:0);
                    pts[i][1]=cy+yr*unit*4.5f/d+(k/3)*dp(24)+(k==cubes.size()-1?moveY:0);
                }
                int base=k==cubes.size()-1?accent:Color.rgb(115,177,235);
                if(!renderMode.equals("WIREFRAME")){
                    p.setStyle(Paint.Style.FILL);
                    for(int fi=0;fi<faces.length;fi++){
                        Path facePath=new Path(); int[] face=faces[fi];
                        facePath.moveTo(pts[face[0]][0],pts[face[0]][1]);
                        for(int j=1;j<face.length;j++)facePath.lineTo(pts[face[j]][0],pts[face[j]][1]);
                        facePath.close();
                        int shade=renderMode.equals("MATERIAL")?(150+fi*15):(105+fi*12);
                        int rr=Math.min(255,Color.red(base)*shade/150),gg=Math.min(255,Color.green(base)*shade/150),bb=Math.min(255,Color.blue(base)*shade/150);
                        p.setColor(Color.argb(renderMode.equals("MATERIAL")?220:190,rr,gg,bb));
                        c.drawPath(facePath,p);
                    }
                }
                p.setStyle(Paint.Style.STROKE);p.setColor(renderMode.equals("WIREFRAME")?base:Color.rgb(20,25,34));p.setStrokeWidth(dp(2.1f));p.setStrokeCap(Paint.Cap.ROUND);
                for(int[] e:edges)c.drawLine(pts[e[0]][0],pts[e[0]][1],pts[e[1]][0],pts[e[1]][1],p);
                p.setStyle(Paint.Style.FILL);
            }
            p.setColor(Color.rgb(190,201,218));p.setTextSize(dp(11));c.drawText("3D VIEW  /  "+cubes.size()+" OBJECT(S)  /  "+renderMode,dp(14),dp(22),p);
            p.setColor(accent);c.drawCircle(w-dp(18),dp(18),dp(4),p);
        }
        float distance(MotionEvent e){float x=e.getX(0)-e.getX(1),y=e.getY(0)-e.getY(1);return (float)Math.sqrt(x*x+y*y);}
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getPointerCount()==2){
                if(e.getActionMasked()==MotionEvent.ACTION_POINTER_DOWN){lastDistance=distance(e);return true;}
                if(e.getActionMasked()==MotionEvent.ACTION_MOVE){float d=distance(e);if(lastDistance>0)zoom=Math.max(.45f,Math.min(2.5f,zoom*d/lastDistance));lastDistance=d;invalidate();return true;}
            }
            if(e.getAction()==MotionEvent.ACTION_DOWN){if(!mode.equals("ORBIT"))remember();lastX=e.getX();lastY=e.getY();return true;}
            if(e.getAction()==MotionEvent.ACTION_MOVE){
                float dx=e.getX()-lastX,dy=e.getY()-lastY;
                if(mode.equals("ORBIT")){angle+=dx*.009f;tilt=Math.max(-1.35f,Math.min(1.35f,tilt+dy*.009f));}
                else if(mode.equals("MOVE")){moveX+=dx;moveY+=dy;}
                else if(mode.equals("ROTATE")){angle+=dx*.012f;tilt+=dy*.012f;}
                else if(mode.equals("SCALE")){float factor=1f-dy*.003f;int i=cubes.size()-1;cubes.set(i,Math.max(.25f,Math.min(2.5f,cubes.get(i)*factor)));}
                lastX=e.getX();lastY=e.getY();invalidate();return true;
            }
            return true;
        }
    }
}