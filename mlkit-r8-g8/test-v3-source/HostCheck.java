package com.sentinel.qualif.g8firebase;
import javax.imageio.ImageIO;
import java.io.File;
import java.awt.image.BufferedImage;
public class HostCheck {
 public static void main(String[] a) throws Exception {
    BufferedImage im=ImageIO.read(new File(a[0])).getSubimage(48,405,690,1534);
    int w=im.getWidth(),h=im.getHeight();
    int[] p=im.getRGB(0,0,w,h,null,0,w);
    int[] q=CyanTarget.locate(w,h,p);
    if(q==null||q[0]!=345||q[1]+405<1212||q[1]+405>1293)throw new AssertionError("button");
    System.out.println("VRAI_ECRAN_V2_HORS_ANDROID PASS x="+(q[0]+48)+" y="+(q[1]+405));
    if(CyanTarget.locate(w,h,new int[w*h])!=null||CyanTarget.locate(h,w,new int[w*h])!=null)throw new AssertionError("negative");
    java.util.Arrays.fill(p,0xff101720);
    for(int y=h*49/100;y<h*53/100;y++)for(int x=w/10;x<w*9/10;x++)p[y*w+x]=0xff20c9df;
    for(int y=h*57/100;y<h*61/100;y++)for(int x=w/10;x<w*9/10;x++)p[y*w+x]=0xff20c9df;
    if(CyanTarget.locate(w,h,p)!=null)throw new AssertionError("ambiguous");
    System.out.println("VIDE, PAYSAGE, DEUX_BANDES : REJET OK");
 }
}
