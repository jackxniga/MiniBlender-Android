package com.miniblender;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(24, 26, 31));

        TextView top = new TextView(this);
        top.setText("  MiniBlender     •     Untitled scene");
        top.setTextColor(Color.WHITE);
        top.setTextSize(18);
        top.setPadding(12, 14, 12, 14);
        root.addView(top, new LinearLayout.LayoutParams(-1, -2));

        CubeView viewport = new CubeView(this);
        root.addView(viewport, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout tools = new LinearLayout(this);
        tools.setPadding(8, 8, 8, 8);
        tools.setGravity(Gravity.CENTER);
        String[] labels = {"Select", "Move", "Rotate", "Add cube"};
        for (String label : labels) {
            Button b = new Button(this);
            b.setText(label);
            b.setTextSize(11);
            tools.addView(b, new LinearLayout.LayoutParams(0, 52, 1));
            b.setOnClickListener(v -> {
                if (label.equals("Add cube")) viewport.resetCube();
                else Toast.makeText(this, label + " tool selected", Toast.LENGTH_SHORT).show();
            });
        }
        root.addView(tools);
        setContentView(root);
    }

    static class CubeView extends View {
        Paint p = new Paint(3);
        float angle = 0.55f, tilt = -0.35f, lastX, lastY;
        final float[][] vertices = {
            {-1,-1,-1},{1,-1,-1},{1,1,-1},{-1,1,-1},
            {-1,-1,1},{1,-1,1},{1,1,1},{-1,1,1}
        };
        final int[][] edges = {{0,1},{1,2},{2,3},{3,0},{4,5},{5,6},{6,7},{7,4},{0,4},{1,5},{2,6},{3,7}};
        public CubeView(Activity c) { super(c); setBackgroundColor(Color.rgb(31,34,41)); }
        void resetCube() { angle = 0.55f; tilt = -0.35f; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float cx=getWidth()/2f, cy=getHeight()/2f;
            p.setColor(Color.rgb(55,61,72)); p.setStrokeWidth(1);
            for(int i=-8;i<=8;i++){
                float x=cx+i*34; c.drawLine(x,0,x,getHeight(),p);
                float y=cy+i*34; c.drawLine(0,y,getWidth(),y,p);
            }
            float[][] pts=new float[8][2];
            for(int i=0;i<8;i++){
                float x=vertices[i][0], y=vertices[i][1], z=vertices[i][2];
                float xr=(float)(x*Math.cos(angle)-z*Math.sin(angle));
                float zr=(float)(x*Math.sin(angle)+z*Math.cos(angle));
                float yr=(float)(y*Math.cos(tilt)-zr*Math.sin(tilt));
                float zz=(float)(y*Math.sin(tilt)+zr*Math.cos(tilt));
                float d=4.2f+zz;
                pts[i][0]=cx+xr* Math.min(getWidth(),getHeight())*0.19f*4.2f/d;
                pts[i][1]=cy+yr* Math.min(getWidth(),getHeight())*0.19f*4.2f/d;
            }
            p.setColor(Color.rgb(90,170,255)); p.setStrokeWidth(4); p.setStrokeCap(Paint.Cap.ROUND);
            for(int[] e:edges) c.drawLine(pts[e[0]][0],pts[e[0]][1],pts[e[1]][0],pts[e[1]][1],p);
            p.setColor(Color.WHITE); p.setTextSize(14); c.drawText("3D VIEW  •  Drag to orbit",18,26,p);
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e) {
            if(e.getAction()==MotionEvent.ACTION_DOWN){lastX=e.getX();lastY=e.getY();return true;}
            if(e.getAction()==MotionEvent.ACTION_MOVE){
                angle+=(e.getX()-lastX)*0.012f; tilt+=(e.getY()-lastY)*0.012f;
                lastX=e.getX();lastY=e.getY();invalidate();return true;
            }
            return true;
        }
    }
}
