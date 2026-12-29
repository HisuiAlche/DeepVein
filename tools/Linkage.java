import java.util.*;
import java.util.zip.*;
import jdk.internal.org.objectweb.asm.*;
/** Checks adapter to common code references, without loading Minecraft classes. */
public class Linkage {
    static boolean adapter(String owner){return owner.matches("vein/(Console|DeepVein|Tables|House|Relay|Decor|Wallet|Exchange|ShopScreen)(\\$.*)?");}
    public static void main(String[] args)throws Exception{
        Set<String> available=new HashSet<>(), needed=new TreeSet<>();
        try(var file=new ZipFile(args[0])){
            for(var entry:Collections.list(file.entries())){
                if(!entry.getName().endsWith(".class"))continue;
                var reader=new ClassReader(file.getInputStream(entry));
                String owner=reader.getClassName();
                reader.accept(new ClassVisitor(Opcodes.ASM8){
                    public FieldVisitor visitField(int a,String n,String d,String s,Object value){
                        available.add(owner+"."+n+d);return null;
                    }
                    public MethodVisitor visitMethod(int a,String n,String d,String s,String[] ex){
                        available.add(owner+"."+n+d);
                        if(!adapter(owner))return null;
                        return new MethodVisitor(Opcodes.ASM8){
                            void use(String o,String n,String d){
                                if(o.startsWith("vein/")&&!adapter(o))needed.add(o+"."+n+d);
                            }
                            public void visitFieldInsn(int a,String o,String n,String d){use(o,n,d);}
                            public void visitMethodInsn(int a,String o,String n,String d,boolean it){use(o,n,d);}
                        };
                    }
                },ClassReader.SKIP_DEBUG);
            }
        }
        System.out.println("Adapter to common code references: "+needed.size());
        if(needed.isEmpty())throw new AssertionError();
        needed.removeAll(available);
        if(!needed.isEmpty())throw new AssertionError(needed);
        System.out.println("All direct references resolved");
    }
}
