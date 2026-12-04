package dev.ohnelags.iaflegends.gametest;

import com.iafenvoy.iceandfire.data.BestiaryPage;
import com.iafenvoy.iceandfire.registry.IafItems;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.bestiary.LegendsBestiary;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The pages of this mod in the bestiary of Ice and Fire. */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class BestiaryGameTests {
    private BestiaryGameTests() {
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void ourPagesJoinTheBookAndTheLecternCanHandThemOut(GameTestHelper helper) {
        var offered = BestiaryPage.possiblePages(new ItemStack(IafItems.BESTIARY.get()));
        for (var entry : LegendsBestiary.PAGES.entrySet()) {
            var page = IafRegistries.BESTIARY_PAGE.get(IafLegends.id(entry.getKey()));
            helper.assertTrue(page != null && page.name().equals(entry.getKey()) && page.pageCount() == entry.getValue(), "registered: " + entry.getKey());
            helper.assertTrue(offered.contains(page), "offered to a fresh book: " + entry.getKey());
        }
        helper.assertTrue(offered.stream().anyMatch(p -> p.name().equals("firedragon") || p.name().equals("alchemy")), "the book's own pages are still there");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void everyPageHasItsTextInBothLanguages(GameTestHelper helper) {
        for (var entry : LegendsBestiary.PAGES.entrySet()) {
            for (String lang : new String[]{"en_us", "de_de"}) {
                for (int i = 0; i < entry.getValue(); i++) {
                    String path = "/assets/iceandfire/lang/bestiary/" + lang + "_0/" + entry.getKey() + "_" + i + ".txt";
                    helper.assertTrue(BestiaryGameTests.class.getResource(path) != null, "text file " + path);
                }
            }
        }
        helper.succeed();
    }
}
