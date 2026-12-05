package dev.ohnelags.iaflegends.bestiary;

import com.iafenvoy.iceandfire.data.BestiaryPage;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import dev.ohnelags.iaflegends.IafLegends;
import net.minecraft.core.Registry;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The pages of this mod in Ice and Fire's bestiary. The pages join the registry of the book, so the lectern hands them out
 * like its own; the text files (tools/gen_bestiary.py) lie in Ice and Fire's namespace, where the book reads them.
 */
public final class LegendsBestiary {
    /** Page name -> number of text pages. */
    public static final Map<String, Integer> PAGES = new LinkedHashMap<>();

    static {
        PAGES.put("legends_unicorn", 1);
        PAGES.put("legends_dread", 2);
        PAGES.put("legends_werewolf", 2);
        PAGES.put("legends_kraken", 1);
        PAGES.put("legends_vampire", 1);
        PAGES.put("legends_goblin", 2);
        PAGES.put("legends_ifrit", 2);
        PAGES.put("legends_aeon", 2);
        PAGES.put("legends_automaton", 2);
    }

    private LegendsBestiary() {
    }

    public static void register() {
        PAGES.forEach((name, count) -> {
            var id = IafLegends.id(name);
            if (!IafRegistries.BESTIARY_PAGE.containsKey(id)) {
                Registry.register(IafRegistries.BESTIARY_PAGE, id, new BestiaryPage(name, count));
            }
        });
    }
}
