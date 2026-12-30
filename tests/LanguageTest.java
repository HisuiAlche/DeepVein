package vein;

import java.nio.file.Files;
import java.util.Locale;

public class LanguageTest {
    static void check(boolean valid){if(!valid)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        var home=Files.createTempDirectory("deepvein-language");
        try{
            verify(home);
        }finally{
            // AWT may create extra font caches under the temporary home on Linux.
            try(var entries=Files.walk(home)){
                for(var entry:entries.sorted(java.util.Comparator.reverseOrder()).toList())
                    Files.deleteIfExists(entry);
            }
        }
    }
    static void verify(java.nio.file.Path home)throws Exception{
        System.setProperty("user.home",home.toString());
        Locale.setDefault(Locale.JAPAN);
        check(Desktop.preference().equals("ja_jp"));
        Desktop.choose("en_us");
        check(Desktop.preference().equals("en_us"));
        Machine m=new Machine(51);
        m.mount();m.practice(100);
        Dashboard ui=new Dashboard();
        ui.notice=()->{};
        ui.render(m);
        check(Lang.tokens(1).equals("1 token")&&Lang.tokens(2).equals("2 tokens"));
        check(Lang.balls(1).equals("1 ball")&&Lang.balls(0).equals("0 balls"));
        check(Lang.get("board.aim_right").equals("Aim right"));
        for(int i=0;i<Mina.COUNT;i++){
            String line=Lang.voice(i);
            check(!line.isBlank()&&Art.face(line,29).canDisplayUpTo(line)<0);
        }
        Desktop.choose("ja_jp");
        check(Desktop.preference().equals("ja_jp"));
        for(int i=0;i<Mina.COUNT;i++)check(Lang.voice(i).equals(Mina.SUB[i]));
        ui.render(m);
        check(Lang.select("fr_fr"));
        check(Lang.get("board.aim_right").equals("Aim right"));
        check(!Lang.get("missing.key").equals("missing.key"));
        check(Lang.select(Desktop.preference())&&Lang.ja());
        ui.down(m,840,730);
        check(ui.notice==null&&m.spins==0);
        Lang.select("en_us");ui.key(m,'P');ui.render(m);check(ui.shop!=null);
        ui.key(m,27);check(ui.shop==null);
        ui.key(m,27);ui.render(m);check(m.checking);
        ui.down(m,560,735);check(!m.checking);

        System.out.println("Language, captions and live screen switching OK");
    }
}
