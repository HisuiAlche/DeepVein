package vein;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.*;

@EventBusSubscriber(modid="deepvein")
public final class GameSuite {
    interface Test { void run(GameTestHelper helper) throws Exception; }
    private static final Map<String,Test> TESTS = Map.ofEntries(
        Map.entry("firstboot",ChipGame::firstboot),
        Map.entry("configuredcurrency",ChipGame::configuredcurrency),
        Map.entry("missingcurrency",ChipGame::missingcurrency),
        Map.entry("profiles",ChipGame::profiles),
        Map.entry("register",ChipGame::register),
        Map.entry("resume",ChipGame::resume),
        Map.entry("conservation",ChipGame::conservation),
        Map.entry("controls",ChipGame::controls),
        Map.entry("tower",HallGame::tower),
        Map.entry("upgrade",HallGame::upgrade),
        Map.entry("place",HallGame::place),
        Map.entry("packet",HallGame::packet),
        Map.entry("days",HallGame::days),
        Map.entry("gap",HallGame::gap),
        Map.entry("orders",PrizeGame::orders),
        Map.entry("firstclaim",PrizeGame::firstClaim),
        Map.entry("prizes",PrizeGame::prizes),
        Map.entry("seating",SeatingGame::seating)
    );
    static CompoundTag save(ServerPlayer player){
        var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,player.registryAccess());
        player.saveWithoutId(out);
        return out.buildResult();
    }
    static ValueInput read(GameTestHelper t,CompoundTag tag){
        return TagValueInput.create(ProblemReporter.DISCARDING,t.getLevel().registryAccess(),tag);
    }
    static Identifier id(String name){return Identifier.fromNamespaceAndPath("deepvein",name);}
    @SubscribeEvent public static void functions(RegisterEvent e){
        e.register(Registries.TEST_FUNCTION,helper->TESTS.forEach((name,test)->helper.register(id(name),t->{
            try{test.run(t);}catch(RuntimeException ex){throw ex;}
            catch(Exception ex){throw new IllegalStateException(ex);}
        })));
    }
    @SubscribeEvent public static void tests(RegisterGameTestsEvent e){
        var env=e.registerEnvironment(id("default"));
        for(var name:TESTS.keySet())e.registerTest(id(name),new FunctionGameTestInstance(
            ResourceKey.create(Registries.TEST_FUNCTION,id(name)),new TestData<>(env,id("empty"),120,0,true)));
    }
}
