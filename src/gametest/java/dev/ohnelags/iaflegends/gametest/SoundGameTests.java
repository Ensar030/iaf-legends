package dev.ohnelags.iaflegends.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.registry.LegendsSounds;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The mob sounds: every event is registered, listed in sounds.json, backed by real OGG files and subtitled. */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class SoundGameTests {
    private SoundGameTests() {
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void everySoundEventIsRegisteredAndHasFiles(GameTestHelper helper) throws Exception {
        var json = readJson("/assets/iaf_legends/sounds.json").getAsJsonObject();
        helper.assertTrue(!LegendsSounds.INFO.isEmpty(), "sounds are declared");
        helper.assertTrue(json.size() == LegendsSounds.INFO.size(), "sounds.json and LegendsSounds list the same events: " + json.size() + " vs " + LegendsSounds.INFO.size());
        for (var info : LegendsSounds.INFO) {
            helper.assertTrue(BuiltInRegistries.SOUND_EVENT.containsKey(IafLegends.id(info.name())), "registered: " + info.name());
            helper.assertTrue(json.has(info.name()), "sounds.json entry: " + info.name());
            var entry = json.getAsJsonObject(info.name());
            helper.assertTrue(entry.get("subtitle").getAsString().equals(info.subtitleKey()), "subtitle key: " + info.name());
            var files = entry.getAsJsonArray("sounds");
            helper.assertTrue(files.size() >= 1, "at least one file: " + info.name());
            for (JsonElement file : files) {
                String id = file.getAsString();
                helper.assertTrue(id.startsWith("iaf_legends:"), "namespace: " + id);
                String path = "/assets/iaf_legends/sounds/" + id.substring("iaf_legends:".length()) + ".ogg";
                try (InputStream in = SoundGameTests.class.getResourceAsStream(path)) {
                    helper.assertTrue(in != null, "file exists: " + path);
                    byte[] head = in.readNBytes(4);
                    helper.assertTrue(head.length == 4 && head[0] == 'O' && head[1] == 'g' && head[2] == 'g' && head[3] == 'S', "is an OGG: " + path);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void everySoundHasSubtitlesInBothLanguages(GameTestHelper helper) throws Exception {
        for (String lang : new String[]{"en_us", "de_de"}) {
            var json = readJson("/assets/iaf_legends/lang/" + lang + ".json").getAsJsonObject();
            for (var info : LegendsSounds.INFO) {
                helper.assertTrue(json.has(info.subtitleKey()), lang + " subtitle: " + info.name());
            }
        }
        helper.succeed();
    }

    private static JsonElement readJson(String path) throws Exception {
        try (InputStream in = SoundGameTests.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("missing resource " + path);
            }
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }
}
