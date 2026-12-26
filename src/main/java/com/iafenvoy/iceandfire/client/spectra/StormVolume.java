package com.iafenvoy.iceandfire.client.spectra;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import static org.lwjgl.opengl.GL33C.*;
import static java.lang.Math.*;

/** Uses the actual scene colour/depth, with no FBO feedback loop and no world depth writes. */
final class StormVolume implements AutoCloseable {
    static final int RAY=0, ABYSS=1, STAR=2, RADIUM=3;
    private final Program[] shaders=new Program[3];
    private int vao, fbo, texture, w, h, noise;
    private Program compose;
    private CompletableFuture<byte[]> batch;
    void prepare(){if(noise==0 && batch==null)batch=CompletableFuture.supplyAsync(SkyNoise::make);}
    boolean prepared(){return noise!=0 || batch!=null && batch.isDone();}
    static final class Program implements AutoCloseable {
        private final int name;
        private final HashMap<String,Integer> uniforms=new HashMap<>();
        private static String source(String path) throws IOException {
            try(var in=StormVolume.class.getResourceAsStream("/assets/iceandfire/shaders/dragon_spectra/"+path)){
                if(in==null)throw new IOException("Shader resource missing: "+path);
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        private static int compile(int kind,String path) throws IOException {
            String src=source(path);
            int shader=glCreateShader(kind);
            glShaderSource(shader,src);
            glCompileShader(shader);
            if(glGetShaderi(shader,GL_COMPILE_STATUS)==0){
                String why=glGetShaderInfoLog(shader);
                glDeleteShader(shader);
                throw new IOException(path+" "+why);
            }
            return shader;
        }
        Program(String path)throws IOException{
            boolean ribbons=path.equals("ribbons");
            int v=compile(GL_VERTEX_SHADER,ribbons ? "ribbons.vsh":"quad.vsh"),f=0;
            try{
                f=compile(GL_FRAGMENT_SHADER,path+".fsh");
                name=glCreateProgram();
                glAttachShader(name,v);
                glAttachShader(name,f);
                glBindFragDataLocation(name,0,"color");
                if(ribbons){
                    glBindAttribLocation(name,0,"pos");glBindAttribLocation(name,1,"tint");
                    glBindAttribLocation(name,2,"uv");glBindAttribLocation(name,3,"kind");
                }
                glLinkProgram(name);
                if(glGetProgrami(name,GL_LINK_STATUS)==0){
                    String why=glGetProgramInfoLog(name);
                    glDeleteProgram(name);
                    throw new IOException("Cannot link "+path+" "+why);
                }
            }finally{glDeleteShader(v);if(f!=0)glDeleteShader(f);}
        }
        int u(String key){return uniforms.computeIfAbsent(key,k->glGetUniformLocation(name,k));}
        void put(String key,float value){glUniform1f(u(key),value);}
        void vec(String key,Vector3f v){glUniform3f(u(key),v.x,v.y,v.z);}
        void matrix(String key,Matrix4f m){
            try(MemoryStack stack=MemoryStack.stackPush()){
                glUniformMatrix4fv(u(key),false,m.get(stack.mallocFloat(16)));
            }
        }
        void bind(){glUseProgram(name);}
        @Override public void close(){glDeleteProgram(name);}
    }

    /** Do not leave cached Mojang state out of sync with the driver. */
    static final class State implements AutoCloseable {
        final int array=glGetInteger(GL_ARRAY_BUFFER_BINDING),func=glGetInteger(GL_DEPTH_FUNC),draw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING),read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING),
            active=glGetInteger(GL_ACTIVE_TEXTURE),program=glGetInteger(GL_CURRENT_PROGRAM),
            vao=glGetInteger(GL_VERTEX_ARRAY_BINDING),src=glGetInteger(GL_BLEND_SRC_RGB),dst=glGetInteger(GL_BLEND_DST_RGB),
            sa=glGetInteger(GL_BLEND_SRC_ALPHA),da=glGetInteger(GL_BLEND_DST_ALPHA),eq=glGetInteger(GL_BLEND_EQUATION_RGB),
            ea=glGetInteger(GL_BLEND_EQUATION_ALPHA),pbo=glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING);
        final boolean write=glGetBoolean(GL_DEPTH_WRITEMASK), useSamplers=GL.getCapabilities().OpenGL33;
        final int[] modes={GL_DEPTH_TEST,GL_BLEND,GL_CULL_FACE,GL_SCISSOR_TEST,GL_STENCIL_TEST,GL_FRAMEBUFFER_SRGB,GL_POLYGON_OFFSET_FILL};
        final int[] stores={GL_UNPACK_ROW_LENGTH,GL_UNPACK_SKIP_ROWS,GL_UNPACK_SKIP_PIXELS,GL_UNPACK_SKIP_IMAGES,GL_UNPACK_IMAGE_HEIGHT,GL_UNPACK_ALIGNMENT};
        final int[] vp=new int[4],mask=new int[4],saved=new int[stores.length],textures=new int[3],samplers=new int[3];
        final boolean[] enabled=new boolean[modes.length];
        State(){
            glGetIntegerv(GL_VIEWPORT,vp);glGetIntegerv(GL_COLOR_WRITEMASK,mask);
            for(int i=0;i<modes.length;i++){enabled[i]=glIsEnabled(modes[i]);glDisable(modes[i]);}
            for(int i=0;i<stores.length;i++){saved[i]=glGetInteger(stores[i]);glPixelStorei(stores[i],stores[i]==GL_UNPACK_ALIGNMENT?1:0);}
            glBindBuffer(GL_PIXEL_UNPACK_BUFFER,0);
            for(int i=0;i<3;i++){
                glActiveTexture(GL_TEXTURE0+i);
                textures[i]=glGetInteger(i==2?GL_TEXTURE_BINDING_3D:GL_TEXTURE_BINDING_2D);
                if(useSamplers){samplers[i]=glGetInteger(GL_SAMPLER_BINDING);glBindSampler(i,0);}
            }
            glDepthMask(false);glColorMask(true,true,true,true);glBlendEquation(GL_FUNC_ADD);
        }
        @Override public void close(){
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);glBindFramebuffer(GL_READ_FRAMEBUFFER,read);
            glViewport(vp[0],vp[1],vp[2],vp[3]);
            glUseProgram(program);glBindVertexArray(vao);glBindBuffer(GL_ARRAY_BUFFER,array);glDepthFunc(func);
            for(int i=0;i<3;i++){
                glActiveTexture(GL_TEXTURE0+i);glBindTexture(i==2?GL_TEXTURE_3D:GL_TEXTURE_2D,textures[i]);
                if(useSamplers)glBindSampler(i,samplers[i]);
            }
            glActiveTexture(active);
            glColorMask(mask[0]!=0,mask[1]!=0,mask[2]!=0,mask[3]!=0);glDepthMask(write);
            glBlendFuncSeparate(src,dst,sa,da);glBlendEquationSeparate(eq,ea);
            for(int i=0;i<stores.length;i++)glPixelStorei(stores[i],saved[i]);
            glBindBuffer(GL_PIXEL_UNPACK_BUFFER,pbo);
            for(int i=0;i<modes.length;i++)if(enabled[i])glEnable(modes[i]);else glDisable(modes[i]);
        }
    }
    private void allocate(int width,int height)throws IOException{
        if(vao==0)vao=glGenVertexArrays();
        glBindVertexArray(vao);
        if(compose==null)compose=new Program("composite");
        if(noise==0){
            byte[] pixels=batch.join();batch=null;
            ByteBuffer raw=MemoryUtil.memAlloc(pixels.length);
            try{
                glActiveTexture(GL_TEXTURE2);noise=glGenTextures();glBindTexture(GL_TEXTURE_3D,noise);
                glTexParameteri(GL_TEXTURE_3D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
                glTexParameteri(GL_TEXTURE_3D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
                glTexImage3D(GL_TEXTURE_3D,0,GL_RGBA8,96,96,96,0,GL_RGBA,GL_UNSIGNED_BYTE,raw.put(pixels).flip());
            } finally{MemoryUtil.memFree(raw);}
        }else{glActiveTexture(GL_TEXTURE2);glBindTexture(GL_TEXTURE_3D,noise);}
        if(fbo==0)fbo=glGenFramebuffers();
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,fbo);
        float factor=min(1f,min(768f/width,372f/height));
        int nextW=max(16,round(width*factor)),nextH=max(16,round(height*factor));
        if(nextW==w&&nextH==h && texture!=0)return;
        if(texture!=0)glDeleteTextures(texture);
        w=nextW;h=nextH;
        glActiveTexture(GL_TEXTURE0);texture=glGenTextures();glBindTexture(GL_TEXTURE_2D,texture);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAX_LEVEL,4);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA16F,w,h,0,GL_RGBA,GL_HALF_FLOAT,0L);
        glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,texture,0);
        if(glCheckFramebufferStatus(GL_DRAW_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)
            throw new IOException("No half-float render target for dragon volume");
    }
    static float ease(float a,float b,float x){float k=min(1,max(0,(x-a)/(b-a)));return k*k*(3-2*k);}
    static float pulse(float x){return (float)exp(-x*x);}

    /** Coordinates are local to the impact. Preserves precision even near the world border. */
    boolean draw(int kind,int scene,int color,int depth,int width,int height,Matrix4f camera,Vector3f look,
                 float lens,Vector3f localEye,Vector3f localMouth,float age,float alpha,boolean air,float flash)throws IOException{
        if(color<=0 || depth<=0 || width<16 || height<16 || alpha<=0)return false;
        prepare();if(!prepared())return false;
        try(var state=new State()){
            allocate(width,height);
            int index=min(kind,STAR);
            if(shaders[index]==null)shaders[index]=new Program(switch(index){
                case RAY -> "sovereign_ray";
                case ABYSS -> "sovereign_charge";
                default -> "nova";
            });
            Program p=shaders[index];
            p.bind();
            glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,color);
            glActiveTexture(GL_TEXTURE1);glBindTexture(GL_TEXTURE_2D,depth);
            glUniform1i(p.u("world"),0);glUniform1i(p.u("depths"),1);glUniform1i(p.u("noise3"),2);
            glUniform1i(p.u("rad"),kind==ABYSS || kind==RADIUM?1:0);
            glUniform1i(p.u("bare"),0);
            float floor=kind==ABYSS&&air?64:0;
            var eye=new Vector3f(localEye).add(0,floor,0);
            var vp=new Matrix4f(camera).translate(-eye.x,-eye.y,-eye.z);
            p.matrix("mVP",vp);p.matrix("invVP",new Matrix4f(vp).invert());
            p.vec("camRight",new Vector3f(camera.m00(),camera.m10(),camera.m20()).normalize());
            p.vec("camUp",new Vector3f(camera.m01(),camera.m11(),camera.m21()).normalize());
            p.vec("eye",eye);p.vec("forward",look);p.put("lens",lens);
            p.put("focusAltitude",floor);p.put("intensity",alpha);p.put("impactScale",flash);
            glUniform2f(p.u("sizePx"),width,height);
            glUniform3f(p.u("target"),0,floor,0);
            glUniform3f(p.u("mouth"),localMouth.x,localMouth.y+floor,localMouth.z);
            p.put("hit",age);p.put("charge",0);
            if(kind==ABYSS){
                float k=ease(2.57f,3.37f,age);
                p.put("time",age+4.58f);
                float y=5.6f+11.27f*(1-(float)exp(-age*2.9))-4.86f*k+.24f*(float)sin(4.3f*age);
                glUniform3f(p.u("ball"),0,floor+y,0);
                p.put("power",(1+3.3f*(1-(float)exp(-age*2.13))+.27f*ease(.16f,1.72f,age))*(1-.985f*k)*(1-ease(3.45f,3.7f,age)));
                p.put("pulse3",flash*(pulse((age-3.365f)*25)+pulse((age-3.535f)*26)+pulse((age-3.711f)*28)));
            }else if(kind==RAY){
                p.put("time",age+1.96f);
            }else{
                p.put("time",age+3.8f);p.put("power",1-ease(.03f,.29f,age));
                glUniform3f(p.u("ball"),0,1.5f,0);
            }
            glViewport(0,0,w,h);glDrawArrays(GL_TRIANGLES,0,3);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,scene);
            glActiveTexture(GL_TEXTURE1);glBindTexture(GL_TEXTURE_2D,0);
            glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,texture);
            glGenerateMipmap(GL_TEXTURE_2D);
            compose.bind();glUniform1i(compose.u("layer"),0);
            glViewport(0,0,width,height);glEnable(GL_BLEND);
            glBlendFuncSeparate(GL_ONE,GL_ONE_MINUS_SRC_ALPHA,GL_ZERO,GL_ONE);
            glColorMask(true,true,true,false);glDrawArrays(GL_TRIANGLES,0,3);
        }
        return true;
    }
    @Override public void close(){
        if(vao!=0)glDeleteVertexArrays(vao);
        if(texture!=0)glDeleteTextures(texture);
        if(fbo!=0)glDeleteFramebuffers(fbo);
        if(noise!=0)glDeleteTextures(noise);
        if(compose!=null)compose.close();
        for(int i=0;i<shaders.length;i++)if(shaders[i]!=null){shaders[i].close();shaders[i]=null;}
        vao=texture=fbo=noise=w=h=0;compose=null;batch=null;
    }
}
