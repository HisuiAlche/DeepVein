package vein;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;

/** Add a local caption to the same spectator artwork, once per texture. */
final class Card {
    private static final String[] KEY={"","card.play","card.reach","card.win","card.rush"};
    static BufferedImage caption(int state){
        BufferedImage image=new BufferedImage(512,512,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();
        try(var in=Card.class.getResourceAsStream("/assets/deepvein/textures/block/status"+state+".png")){
            if(in!=null)g.drawImage(ImageIO.read(in),0,0,null);
        }catch(IOException ignored){}
        g.setColor(new Color(0x09152b));g.fillRect(0,412,512,100);
        g.setColor(new Color(0xffd566));g.fillRect(0,412,512,5);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        String s=Lang.get(KEY[state]);
        g.setFont(Art.face(s,state==4?48:62));
        g.drawString(s,(512-g.getFontMetrics().stringWidth(s))/2,484);
        g.dispose();
        return image;
    }
}
