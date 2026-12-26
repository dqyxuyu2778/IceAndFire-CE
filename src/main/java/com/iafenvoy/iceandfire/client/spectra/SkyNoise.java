package com.iafenvoy.iceandfire.client.spectra;

import java.util.Random;
import static java.lang.Math.*;

/** Seamless cell texture, generated once per GPU resource lifetime. */
final class SkyNoise {
 static float seed(int a){a ^= a>>>16;a*=0x7feb352d;a^=a>>>15;a*=0x846ca68b;a^=a>>>16;return (a&0xffffff)*5.96046448e-8f;}
 static byte[] make(){
  int side=96;byte[] b0=new byte[side*side*side*4];new Random(300117).nextBytes(b0);
  // Isotropic, periodic cellular channel. Each cell has one moving-by-advection billow.
  int m=12,bn=8;
  float[][] centers=new float[m*m*m][3];
  for(int i=0;i<centers.length;i++)for(int j=0;j<3;j++)centers[i][j]=.088f+.824f*seed(i+2148*j);
  for(int k=0;k<side;k++)for(int j=0;j<side;j++)for(int i=0;i<side;i++){
   float nd=5;
   int X=i/bn,Y=j/bn,Z=k/bn;
   float x=(float)i/bn-X,y=(float)j/bn-Y,z=(float)k/bn-Z;
   for(int w=-1;w<=1;w++)for(int p=-1;p<=1;p++)for(int l=-1;l<=1;l++){
    float[] s=centers[((Z+m+w)%m*m+(Y+m+p)%m)*m+(X+m+l)%m];
    float a=x-l-s[0],by=y-p-s[1],c=z-w-s[2];
    nd=min(nd,a*a+by*by+c*c);
   }
   b0[4*((k*side+j)*side+i)+3]=(byte)round(255*max(0f,1-(float)sqrt(nd)*.96f));
  }
  return b0;
 }
}
