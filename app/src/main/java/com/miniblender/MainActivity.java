package com.miniblender;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import java.util.ArrayList;

public class MainActivity extends Activity {
    private int bg = Color.rgb(16,19,25), panel = Color.rgb(28,33,42), accent = Color.rgb(91,157,255);
    private CubeView viewport;
    private TextView status, objectCount;
    private String mode = "ORBIT";
    private String renderMode = "SOLID";
    private LinearLayout root, toolbar;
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

    private Button tool(String label, String action) {
        Button b = new Button(this); b.setText(label); b.setTextSize(12); b.setAllCaps(false);
        b.setTextColor(Color.WHITE); b.setMinWidth(dp(68)); b.setPadding(dp(8),0,dp(8),0);
        b.setBackground(shape(action.equals(mode) ? accent : Color.rgb(48,56,69), 12));
        b.setOnClickListener(v -> {
            if (action.equals("ADD")) { viewport.addCube(); updateCount(); status.setText("Cube added  •  drag to edit"); }
            else if (action.equals("DUP")) { viewport.duplicateCube(); updateCount(); status.setText("Cube duplicated"); }
            else if (action.equals("DELETE")) { viewport.deleteCube(); updateCount(); status.setText("Last cube deleted"); }
            else if (action.equals("RESET")) viewport.resetView();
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

        viewport=new CubeView(this); viewport.setBackground(shape(Color.rgb(22,27,35),16));
        LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-1,0,1); vp.setMargins(dp(10),0,dp(10),dp(8));
        root.addView(viewport,vp);

        status=text("ORBIT mode  •  drag to rotate  •  pinch to zoom",11,Color.LTGRAY);
        status.setPadding(dp(16),dp(4),dp(16),dp(8)); root.addView(status);

        HorizontalScrollView sc=new HorizontalScrollView(this); sc.setHorizontalScrollBarEnabled(false);
        toolbar=new LinearLayout(this); toolbar.setPadding(dp(10),dp(6),dp(10),dp(6)); toolbar.setGravity(Gravity.CENTER_VERTICAL);
        String[][] items={{"Orbit","ORBIT"},{"Move","MOVE"},{"Rotate","ROTATE"},{"Scale","SCALE"},{"＋ Cube","ADD"},{"Duplicate","DUP"},{"Delete","DELETE"},{"Grid","GRID"},{"Render","RENDER"},{"Reset","RESET"}};
        for(String[] item:items){ Button b=tool(item[0],item[1]); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(48)); p.setMargins(0,0,dp(7),0); toolbar.addView(b,p); }
        sc.addView(toolbar); root.addView(sc,new LinearLayout.LayoutParams(-1,dp(62)));
        TextView hint=text("MINIBLENDER  •  TOUCH WORKSPACE",9,Color.rgb(130,143,162));
        hint.setGravity(Gravity.CENTER); hint.setPadding(0,0,0,dp(8)); root.addView(hint);
        setContentView(root);
    }

    class CubeView extends View {
        Paint p=new Paint(3); ArrayList<Float> cubes=new ArrayList<>();
        float angle=.65f, tilt=-.35f, zoom=1f, lastX,lastY,lastDistance, moveX=0, moveY=0;
        boolean grid=true; int active=-1; String renderMode="SOLID";
        final float[][] vertices={{-1,-1,-1},{1,-1,-1},{1,1,-1},{-1,1,-1},{-1,-1,1},{1,-1,1},{1,1,1},{-1,1,1}};
        final int[][] edges={{0,1},{1,2},{2,3},{3,0},{4,5},{5,6},{6,7},{7,4},{0,4},{1,5},{2,6},{3,7}};
        final int[][] faces={{0,1,2,3},{4,7,6,5},{0,4,5,1},{3,2,6,7},{0,3,7,4},{1,5,6,2}};
        CubeView(Activity c){super(c);cubes.add(1f);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        void addCube(){cubes.add(1f);moveX=0;moveY=0;invalidate();}
        void duplicateCube(){if(!cubes.isEmpty()){cubes.add(cubes.get(cubes.size()-1));moveX+=dp(18);moveY-=dp(12);invalidate();}}
        void deleteCube(){if(cubes.size()>1){cubes.remove(cubes.size()-1);moveX=0;moveY=0;invalidate();}}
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
                float size=cubes.get(k); float[][] pts=new float[8][2];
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
            if(e.getAction()==MotionEvent.ACTION_DOWN){lastX=e.getX();lastY=e.getY();return true;}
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