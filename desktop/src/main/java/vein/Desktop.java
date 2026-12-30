package vein;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import static vein.Art.*;

public final class Desktop extends JPanel {
    final Machine model=new Machine(System.nanoTime());
    static final int W=Dashboard.WIDTH,H=Dashboard.HEIGHT;
    final Dashboard show=new Dashboard();
    final java.util.Set<Integer> down=new java.util.HashSet<>();
    long prev=System.nanoTime();
    double scale(){return Math.min(getWidth()/(double)W,getHeight()/(double)H);}
    int lx(int x){return (int)((x-getWidth()*.5)/scale()+W*.5);}
    int ly(int y){return (int)((y-getHeight()*.5)/scale()+H*.5);}
    Desktop(){
        model.audio=SoundLevels.load(java.nio.file.Path.of(System.getProperty("user.home"),".deepvein","audio.properties"));
        model.custom.load(java.nio.file.Path.of(System.getProperty("user.home"),".deepvein","custom","desktop.txt"));
        model.mount();model.practice(100);model.journal.load(java.nio.file.Path.of(System.getProperty("user.home"),".deepvein","album","desktop.txt"));model.allowAudio=true;
        show.notice=()->{};
        show.finish=()->SwingUtilities.getWindowAncestor(this).dispose();
        setPreferredSize(new Dimension(1152,741));setFocusable(true);setBackground(Color.BLACK);
        addKeyListener(new KeyAdapter(){
            public void keyPressed(KeyEvent e){int k=e.getKeyCode();if(k==37||k==39||down.add(k))show.key(model,k);}
        });
        addFocusListener(new FocusAdapter(){public void focusLost(FocusEvent e){model.release();down.clear();show.endDrag();}});
        addKeyListener(new KeyAdapter(){
            public void keyReleased(KeyEvent e){down.remove(e.getKeyCode());}
        });
        addMouseWheelListener(e->{if(show.notice==null&&show.slider<0&&show.shop==null)model.command(e.getWheelRotation()<0?39:37);});
        addMouseListener(new MouseAdapter(){
            public void mousePressed(MouseEvent e){requestFocusInWindow();if(e.getButton()==1){
                int x=lx(e.getX()),y=ly(e.getY());
                if(x>=0&&x<W&&y>=0&&y<H)show.down(model,x,y);
            }}
            public void mouseReleased(MouseEvent e){if(e.getButton()==1)show.up(model,lx(e.getX()),ly(e.getY()));}
        });
        addMouseMotionListener(new MouseMotionAdapter(){
            public void mouseDragged(MouseEvent e){show.move(model,lx(e.getX()),ly(e.getY()));}
            public void mouseMoved(MouseEvent e){show.hover(lx(e.getX()),ly(e.getY()));}
        });
        Timer timer=new Timer(33,e->{
            long now=System.nanoTime();
            if(isShowing()){if(show.notice==null&&show.shop==null)model.update(Math.min(160,(now-prev)/1e6));model.ambience();repaint();}
            prev=now;
        });
        // setContentPane fires parent changes before pack creates a displayable peer.
        addHierarchyListener(e->{
            if((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED)==0)return;
            if(isShowing()){
                prev=System.nanoTime();
                timer.start();
            }else{
                timer.stop();
                model.release();down.clear();show.endDrag();
                Sfx.stop();
            }
        });
    }
    protected void paintComponent(Graphics g){
        super.paintComponent(g);int w=(int)(W*scale()),h=(int)(H*scale());
        ((Graphics2D)g).setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(show.render(model),(getWidth()-w)/2,(getHeight()-h)/2,w,h,null);
    }
    static String title(){return Lang.get("title.deep_vein_v")+java.util.Objects.toString(Desktop.class.getPackage().getImplementationVersion(),"dev");}
    static java.nio.file.Path preferenceFile(){
        return java.nio.file.Path.of(System.getProperty("user.home"),".deepvein","language.txt");
    }
    static String preference(){
        try{return java.nio.file.Files.readString(preferenceFile()).strip();}
        catch(java.io.IOException ex){return java.util.Locale.getDefault().getLanguage().equals("ja")?"ja_jp":"en_us";}
    }
    static void choose(String code){
        Lang.select(code);
        try{
            java.nio.file.Files.createDirectories(preferenceFile().getParent());
            java.nio.file.Files.writeString(preferenceFile(),code);
        }catch(java.io.IOException ex){System.err.println("Deep Vein: could not save language");}
    }
    public static void main(String[] args){
        SwingUtilities.invokeLater(()->{
            Lang.select(preference());
            JFrame f=new JFrame(title());
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);Desktop d=new Desktop();f.setContentPane(d);
            JMenuBar bar=new JMenuBar();
            for(String code:new String[]{"ja_jp","en_us"}){
                JButton b=new JButton(code.equals("ja_jp")?"日本語":"English");
                b.setFont(Art.face(b.getText(),14));b.setFocusable(false);
                b.addActionListener(e->{
                    choose(code);
                    f.setTitle(title());d.repaint();d.requestFocusInWindow();
                });
                bar.add(b);
            }
            f.setJMenuBar(bar);f.pack();
            Rectangle a=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            if(a.width<f.getWidth()||a.height<f.getHeight())f.setSize(Math.min(f.getWidth(),a.width),Math.min(f.getHeight(),a.height));
            f.setMinimumSize(new Dimension(576,390));f.setLocationRelativeTo(null);f.setVisible(true);d.requestFocusInWindow();
        });
    }
}
