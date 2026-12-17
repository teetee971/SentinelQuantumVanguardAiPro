package com.sentinel.qualif.g8firebase;
final class CyanTarget {
    private static boolean accent(int c){
        int r=(c>>>16)&255,g=(c>>>8)&255,b=c&255;
        return r<=100 && g>=155 && b>=170 && g-r>=83 && b-r>=90 && b+10>=g;
    }
    static int[] locate(int w,int h,int[] px){
        if(w<240||h<w*1.45||px.length!=w*h)return null;
        int first=-1,last=-1,bands=0,bestFirst=0,bestLast=0;
        for(int y=h*48/100;y<=h*65/100;y+=2){
            int total=0;
            for(int x=w*8/100;x<w*92/100;x+=2)if(accent(px[y*w+x]))total++;
            boolean row=total>=w*29/100;
            if(row){if(first<0)first=y;last=y;}else if(first>=0){
                if(last-first>=h*27/1000 && last-first<=h*75/1000){bands++;bestFirst=first;bestLast=last;}
                first=-1;
            }
        }
        if(first>=0&&last-first>=h*27/1000&&last-first<=h*75/1000){bands++;bestFirst=first;bestLast=last;}
        if(bands!=1)return null;
        int y=(bestFirst+bestLast)/2;
        for(int dy:new int[]{-h/125,h/125}){
            if(!accent(px[(y+dy)*w+w/5])||!accent(px[(y+dy)*w+w*4/5]))return null;
        }
        return new int[]{w/2,y};
    }
}
