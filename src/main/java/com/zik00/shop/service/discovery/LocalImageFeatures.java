package com.zik00.shop.service.discovery;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.Base64;
import javax.imageio.ImageIO;

/** Local colour/spatial matching, not semantic AI recognition and never proof of product identity. */
public final class LocalImageFeatures {
    private LocalImageFeatures(){}
    public static BufferedImage decode(byte[] bytes) {
        if(bytes.length==0||bytes.length>10_000_000)throw new IllegalArgumentException("JPG・PNG画像は10MB以内でアップロードしてください。");
        try(var input=ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))){
            var readers=ImageIO.getImageReaders(input);if(!readers.hasNext())throw new IllegalArgumentException();
            var reader=readers.next();try{
                reader.setInput(input);long w=reader.getWidth(0),h=reader.getHeight(0);
                if(w<1||h<1||w*h>20_000_000||w>10000||h>10000)throw new IllegalArgumentException();
                if(!java.util.Set.of("JPEG","PNG").contains(reader.getFormatName().toUpperCase(java.util.Locale.ROOT)))throw new IllegalArgumentException();
                return reader.read(0);
            }finally{reader.dispose();}
        }catch(Exception invalid){throw new IllegalArgumentException("有効なJPG・PNG画像を選択してください。画像が大きすぎる場合は縮小してください。");}
    }
    public static String signature(byte[] bytes){return signature(decode(bytes));}
    private static String signature(BufferedImage image){
        float[] values=new float[40];int count=0;
        for(int y=0;y<32;y++)for(int x=0;x<32;x++){
            int rgb=image.getRGB(x*image.getWidth()/32,y*image.getHeight()/32);
            int r=(rgb>>16)&255,g=(rgb>>8)&255,b=rgb&255;values[r/32]++;values[8+g/32]++;values[16+b/32]++;
            values[24+(y/8)*4+x/8]+=(r+g+b)/(3f*255);count++;
        }
        for(int i=0;i<24;i++)values[i]/=count;for(int i=24;i<40;i++)values[i]/=64;
        ByteBuffer buffer=ByteBuffer.allocate(160);for(float value:values)buffer.putFloat(value);
        return Base64.getEncoder().encodeToString(buffer.array());
    }
    public static double similarity(String left,String right){
        try{var a=ByteBuffer.wrap(Base64.getDecoder().decode(left));var b=ByteBuffer.wrap(Base64.getDecoder().decode(right));
            if(a.remaining()!=160||b.remaining()!=160)return 0;double distance=0;
            for(int i=0;i<40;i++){float x=a.getFloat(),y=b.getFloat();if(!Float.isFinite(x)||!Float.isFinite(y))return 0;distance+=Math.abs(x-y)*(i<24?0.7/6:0.3/16);}
            return Math.max(0,1-distance);
        }catch(Exception invalid){return 0;}
    }
    public static byte[] thumbnail(byte[] source){
        BufferedImage original=decode(source);int w=Math.min(768,original.getWidth()),h=Math.max(1,original.getHeight()*w/original.getWidth());
        if(h>768){w=Math.max(1,w*768/h);h=768;}
        var target=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);var g=target.createGraphics();g.setColor(java.awt.Color.WHITE);g.fillRect(0,0,w,h);g.drawImage(original,0,0,w,h,null);g.dispose();
        try(var out=new ByteArrayOutputStream()){ImageIO.write(target,"jpg",out);return out.toByteArray();}catch(IOException impossible){throw new IllegalArgumentException();}
    }
}
