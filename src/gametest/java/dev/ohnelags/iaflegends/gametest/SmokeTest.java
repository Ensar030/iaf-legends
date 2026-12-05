package dev.ohnelags.iaflegends.gametest;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.dread.portal.DreadPortalTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Smoke test on a real dedicated server (gradlew runSmokeServer): the real world has the Dreadlands dimension, which
 * the gametest server lacks. Runs the portal journey into the real Dreadlands, samples the generated terrain, then stops.
 * Only active with -Diaf_legends.smoketest=true; never shipped.
 */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class SmokeTest {
    private SmokeTest() {
    }

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean("iaf_legends.smoketest")) {
            return;
        }
        MinecraftServer server = event.getServer();
        try {
            ServerLevel dreadlands = server.getLevel(DreadPortalTravel.DREADLANDS);
            check(dreadlands != null, "Dreadlands level missing");
            String journey = PortalFlow.run(server.overworld(), new BlockPos(20000, 64, 20000), SmokeTest::check);
            IafLegends.LOGGER.info("SMOKETEST journey: {}", journey);

            // sample terrain and biomes of the Dreadlands
            Map<String, Integer> surface = new HashMap<>();
            Map<String, Integer> biomes = new HashMap<>();
            for (int i = 0; i < 12; i++) {
                for (int j = 0; j < 12; j++) {
                    int x = 20000 + i * 160;
                    int z = 20000 + j * 160;
                    dreadlands.getChunk(x >> 4, z >> 4);
                    int y = dreadlands.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
                    BlockState top = dreadlands.getBlockState(new BlockPos(x, y, z));
                    surface.merge(top.getBlock().builtInRegistryHolder().key().location().toString(), 1, Integer::sum);
                    biomes.merge(dreadlands.getBiome(new BlockPos(x, y, z)).unwrapKey().map(k -> k.location().toString()).orElse("?"), 1, Integer::sum);
                }
            }
            IafLegends.LOGGER.info("SMOKETEST surface blocks: {}", surface);
            IafLegends.LOGGER.info("SMOKETEST biomes: {}", biomes);
            check(biomes.keySet().stream().allMatch(b -> b.startsWith("iaf_legends:")), "foreign biomes in the Dreadlands: " + biomes);

            // structures generate in the real Dreadlands
            BlockPos from = new BlockPos(20000, 80, 20000);
            var structures = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            for (String name : new String[]{"dread_citadel", "lich_spire", "frozen_crypt"}) {
                var holder = structures.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(
                        net.minecraft.core.registries.Registries.STRUCTURE, IafLegends.id(name)));
                var found = dreadlands.getChunkSource().getGenerator().findNearestMapStructure(dreadlands,
                        net.minecraft.core.HolderSet.direct(holder), from, 100, false);
                check(found != null, name + " not found in the Dreadlands");
                IafLegends.LOGGER.info("SMOKETEST {} at {} ({} blocks away)", name, found.getFirst(),
                        (int) Math.sqrt(found.getFirst().distSqr(from)));
                if (name.equals("dread_citadel")) {
                    BlockPos c = found.getFirst();
                    for (int cx = -8; cx <= 8; cx++) {
                        for (int cz = -8; cz <= 8; cz++) {
                            dreadlands.getChunk((c.getX() >> 4) + cx, (c.getZ() >> 4) + cz);
                        }
                    }
                    var queens = dreadlands.getEntitiesOfClass(dev.ohnelags.iaflegends.dread.entity.DreadQueen.class,
                            new net.minecraft.world.phys.AABB(c).inflate(128, 128, 128));
                    IafLegends.LOGGER.info("SMOKETEST queens in the citadel: {}", queens.size());
                    check(queens.size() == 1 && queens.get(0).isDormant(), "citadel without its dormant queen: " + queens.size());
                    BlockPos eye = dev.ohnelags.iaflegends.dread.item.EyeOfTheDreadItem.findCitadel(dreadlands, from);
                    check(eye != null && eye.getX() >> 4 == c.getX() >> 4 && eye.getZ() >> 4 == c.getZ() >> 4,
                            "the Eye of the Dread points elsewhere: " + eye);
                }
            }
            checkBiomeModifiers(server);
            checkKrakenLair(server, structures);
            checkVampires(server, structures);
            checkGoblins(server, structures);
            checkIfrit(server, structures);
            checkAutomaton(server, structures);
            checkAeon(server);
            IafLegends.LOGGER.info("SMOKETEST PASSED");
        } catch (Throwable t) {
            IafLegends.LOGGER.error("SMOKETEST FAILED", t);
        }
        server.halt(false);
    }

    /** The biome modifiers of the real server: werewolves spawn in taiga and dark forest, wolfsbane grows there, nowhere else. */
    private static void checkBiomeModifiers(MinecraftServer server) {
        var biomes = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        for (String name : new String[]{"taiga", "dark_forest", "old_growth_pine_taiga", "desert", "plains"}) {
            var biome = biomes.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(name));
            boolean werewolves = biome.getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.MONSTER).unwrap().stream()
                    .anyMatch(d -> d.type == dev.ohnelags.iaflegends.registry.LegendsEntities.WEREWOLF.get());
            boolean wolfsbane = biome.getGenerationSettings().features().stream().flatMap(set -> set.stream())
                    .anyMatch(f -> f.unwrapKey().map(k -> k.location().equals(IafLegends.id("wolfsbane"))).orElse(false));
            boolean forest = !name.equals("desert") && !name.equals("plains");
            IafLegends.LOGGER.info("SMOKETEST {}: werewolves={} wolfsbane={}", name, werewolves, wolfsbane);
            check(werewolves == forest, name + ": werewolf spawns " + werewolves);
            check(wolfsbane == forest, name + ": wolfsbane " + wolfsbane);
        }
    }

    /** The Clockwork Foundry on a real world: the Creator sleeps on his dais, five machines guard him, the mech stands on solid floor. */
    private static void checkAutomaton(MinecraftServer server, net.minecraft.core.Registry<net.minecraft.world.level.levelgen.structure.Structure> structures) {
        ServerLevel overworld = server.overworld();
        var holder = structures.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.STRUCTURE, IafLegends.id("clockwork_foundry")));
        var found = overworld.getChunkSource().getGenerator().findNearestMapStructure(overworld,
                net.minecraft.core.HolderSet.direct(holder), new BlockPos(0, 64, 0), 250, false);
        check(found != null, "no Clockwork Foundry within 250 chunks of the origin");
        BlockPos c = found.getFirst();
        IafLegends.LOGGER.info("SMOKETEST clockwork foundry at {}", c);
        for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -3; cz <= 3; cz++) {
                overworld.getChunk((c.getX() >> 4) + cx, (c.getZ() >> 4) + cz);
            }
        }
        var box = new net.minecraft.world.phys.AABB(c).inflate(40, 150, 40);
        var creators = overworld.getEntitiesOfClass(dev.ohnelags.iaflegends.automaton.entity.AutomatonCreator.class, box);
        var machines = overworld.getEntitiesOfClass(dev.ohnelags.iaflegends.automaton.entity.Automaton.class, box);
        IafLegends.LOGGER.info("SMOKETEST foundry: {} creators, {} machines", creators.size(), machines.size());
        check(creators.size() == 1 && creators.get(0).isDormant(), "the foundry has no sleeping Creator: " + creators.size());
        check(machines.size() == 5, "the foundry has " + machines.size() + " machines instead of 5");
        var mech = creators.get(0).getBoundingBox();
        check(overworld.noCollision(mech) && !overworld.noCollision(mech.move(0.0, -0.6, 0.0)), "the Creator stands in a wall or on air");
    }

    /** The Ifrit's sanctum generates in the real Nether: the altar stands on an island with legs, in a moat of lava, under open air. */
    private static void checkIfrit(MinecraftServer server, net.minecraft.core.Registry<net.minecraft.world.level.levelgen.structure.Structure> structures) {
        ServerLevel nether = server.getLevel(net.minecraft.world.level.Level.NETHER);
        check(nether != null, "no Nether");
        var holder = structures.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.STRUCTURE, IafLegends.id("ifrit_sanctum")));
        var found = nether.getChunkSource().getGenerator().findNearestMapStructure(nether,
                net.minecraft.core.HolderSet.direct(holder), new BlockPos(0, 64, 0), 100, false);
        check(found != null, "no Ifrit sanctum within 100 chunks of the Nether origin");
        BlockPos c = found.getFirst();
        IafLegends.LOGGER.info("SMOKETEST ifrit sanctum at {}", c);
        for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -3; cz <= 3; cz++) {
                nether.getChunk((c.getX() >> 4) + cx, (c.getZ() >> 4) + cz);
            }
        }
        BlockPos altar = null;
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-24, -c.getY() + 20, -24), c.offset(24, -c.getY() + 110, 24))) {
            if (nether.getBlockState(pos).is(dev.ohnelags.iaflegends.registry.LegendsBlocks.IFRIT_ALTAR.get())) {
                altar = pos.immutable();
                break;
            }
        }
        check(altar != null, "the sanctum generated without its altar");
        int lava = 0;
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                if (nether.getBlockState(altar.offset(dx, -1, dz)).is(net.minecraft.world.level.block.Blocks.LAVA)) {
                    lava++;
                }
            }
        }
        IafLegends.LOGGER.info("SMOKETEST ifrit altar at {}, lava in the moat: {}", altar, lava);
        check(lava > 30, "no moat of lava around the altar: " + lava);
        check(nether.getBlockState(altar.above(3)).isAir() && nether.getBlockState(altar.above(8)).isAir(), "the arena over the altar is not open");
        check(!nether.getBlockState(altar.below(5)).isAir(), "the island floats without legs");
    }

    /** The Kraken's lair generates on a real deep-sea floor: the sea stays water around it, and the Kraken sleeps in it. */
    private static void checkKrakenLair(MinecraftServer server, net.minecraft.core.Registry<net.minecraft.world.level.levelgen.structure.Structure> structures) {
        ServerLevel overworld = server.overworld();
        var holder = structures.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.STRUCTURE, IafLegends.id("kraken_lair")));
        var found = overworld.getChunkSource().getGenerator().findNearestMapStructure(overworld,
                net.minecraft.core.HolderSet.direct(holder), new BlockPos(0, 64, 0), 150, false);
        check(found != null, "no Kraken lair within 150 chunks of the origin");
        BlockPos c = found.getFirst();
        IafLegends.LOGGER.info("SMOKETEST kraken lair at {}", c);
        for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -3; cz <= 3; cz++) {
                overworld.getChunk((c.getX() >> 4) + cx, (c.getZ() >> 4) + cz);
            }
        }
        var krakens = overworld.getEntitiesOfClass(dev.ohnelags.iaflegends.kraken.entity.Kraken.class,
                new net.minecraft.world.phys.AABB(c).inflate(48, 120, 48));
        check(krakens.size() == 1, "krakens in the lair: " + krakens.size());
        var kraken = krakens.get(0);
        check(kraken.isSleeping(), "the lair's Kraken is awake");
        BlockPos at = kraken.blockPosition();
        int water = 0;
        for (int dy = 0; dy <= 6; dy++) {
            if (overworld.getFluidState(at.above(dy)).is(net.minecraft.tags.FluidTags.WATER)) {
                water++;
            }
        }
        IafLegends.LOGGER.info("SMOKETEST kraken at {}, water blocks in the 7 above it: {}", at, water);
        StringBuilder column = new StringBuilder();
        for (int dy = -1; dy <= 6; dy++) {
            column.append(dy).append('=').append(overworld.getBlockState(at.above(dy)).getBlock().builtInRegistryHolder().key().location().getPath()).append(' ');
        }
        check(water == 7, "the Kraken does not sleep in open water: " + water + "/7 " + column);
        boolean chest = false;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-10, -2, -10), at.offset(10, 4, 10))) {
            if (overworld.getBlockState(p).is(net.minecraft.world.level.block.Blocks.CHEST)) {
                chest = true;
                check(overworld.getFluidState(p).is(net.minecraft.tags.FluidTags.WATER), "the lair's chest is not waterlogged");
            }
        }
        check(chest, "the lair has no chest");
    }

    /** Vampire castle on a real world: lord and court inside, a chest, solid floor; cave vampires and garlic in the biomes. */
    private static void checkVampires(MinecraftServer server, net.minecraft.core.Registry<net.minecraft.world.level.levelgen.structure.Structure> structures) {
        ServerLevel overworld = server.overworld();
        var biomes = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        for (String name : new String[]{"plains", "dark_forest", "desert"}) {
            var biome = biomes.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(name));
            boolean bats = biome.getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.MONSTER).unwrap().stream()
                    .anyMatch(d -> d.type == dev.ohnelags.iaflegends.registry.LegendsEntities.CAVE_VAMPIRE.get());
            check(bats, name + ": no cave vampires");
        }
        var plains = biomes.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("plains"));
        check(plains.getGenerationSettings().features().stream().flatMap(set -> set.stream())
                .anyMatch(f -> f.unwrapKey().map(k -> k.location().equals(IafLegends.id("garlic"))).orElse(false)), "no garlic in the plains");
        var holder = structures.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.STRUCTURE, IafLegends.id("vampire_castle")));
        var found = overworld.getChunkSource().getGenerator().findNearestMapStructure(overworld,
                net.minecraft.core.HolderSet.direct(holder), new BlockPos(0, 64, 0), 200, false);
        check(found != null, "no vampire castle within 200 chunks of the origin");
        BlockPos c = found.getFirst();
        IafLegends.LOGGER.info("SMOKETEST vampire castle at {}", c);
        for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -3; cz <= 3; cz++) {
                overworld.getChunk((c.getX() >> 4) + cx, (c.getZ() >> 4) + cz);
            }
        }
        var box = new net.minecraft.world.phys.AABB(c).inflate(48, 120, 48);
        var lords = overworld.getEntitiesOfClass(dev.ohnelags.iaflegends.vampire.entity.VampireLord.class, box);
        var nobles = overworld.getEntitiesOfClass(dev.ohnelags.iaflegends.vampire.entity.CastleVampire.class, box);
        IafLegends.LOGGER.info("SMOKETEST castle: {} lords, {} castle vampires (the lord counts as one)", lords.size(), nobles.size());
        check(lords.size() == 1 && nobles.size() >= 5, "the castle's court is missing: " + lords.size() + "/" + nobles.size());
        BlockPos at = lords.get(0).blockPosition();
        var lordBox = lords.get(0).getBoundingBox();
        check(overworld.noCollision(lordBox) && !overworld.noCollision(lordBox.move(0.0, -0.6, 0.0)), "the lord stands in a wall or on air");
        boolean chest = false;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-20, -3, -20), at.offset(20, 8, 20))) {
            chest |= overworld.getBlockState(p).is(net.minecraft.world.level.block.Blocks.CHEST);
        }
        check(chest, "the castle has no chest");
    }

    /** Goblin camp and warren on a real world: one tribe each, leader inside, riders mounted, solid floor, a chest. */
    private static void checkGoblins(MinecraftServer server, net.minecraft.core.Registry<net.minecraft.world.level.levelgen.structure.Structure> structures) {
        ServerLevel overworld = server.overworld();
        for (String name : new String[]{"goblin_camp", "goblin_warren"}) {
            boolean cave = name.equals("goblin_warren");
            var holder = structures.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.STRUCTURE, IafLegends.id(name)));
            var found = overworld.getChunkSource().getGenerator().findNearestMapStructure(overworld,
                    net.minecraft.core.HolderSet.direct(holder), new BlockPos(0, 64, 0), 250, false);
            check(found != null, "no " + name + " within 250 chunks of the origin");
            BlockPos c = found.getFirst();
            IafLegends.LOGGER.info("SMOKETEST {} at {}", name, c);
            for (int cx = -3; cx <= 3; cx++) {
                for (int cz = -3; cz <= 3; cz++) {
                    overworld.getChunk((c.getX() >> 4) + cx, (c.getZ() >> 4) + cz);
                }
            }
            var box = new net.minecraft.world.phys.AABB(c).inflate(40, 150, 40);
            var goblins = overworld.getEntitiesOfClass(dev.ohnelags.iaflegends.goblin.entity.Goblin.class, box);
            var leaders = goblins.stream().filter(dev.ohnelags.iaflegends.goblin.entity.Goblin::isLeader).toList();
            var tribes = goblins.stream().map(dev.ohnelags.iaflegends.goblin.entity.Goblin::getTribeId).distinct().toList();
            long riders = goblins.stream().filter(g -> g.getVehicle() != null || g.isSeekingMount()).count();
            IafLegends.LOGGER.info("SMOKETEST {}: {} goblins, {} leaders, tribes {}, {} riders", name, goblins.size(), leaders.size(), tribes, riders);
            check(leaders.size() == 1 && goblins.size() >= 8, name + " court is missing: " + goblins.size());
            check(tribes.size() == 1 && tribes.get(0) >= 0 && GoblinTribeCheck.isCave(tribes.get(0)) == cave, name + " mixes tribes: " + tribes);
            check(riders == 2, name + " riders: " + riders);
            var leaderBox = leaders.get(0).getBoundingBox();
            check(overworld.noCollision(leaderBox) && !overworld.noCollision(leaderBox.move(0.0, -0.6, 0.0)), name + ": the leader stands in a wall or on air");
            boolean chest = false;
            BlockPos at = leaders.get(0).blockPosition();
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-16, -4, -16), at.offset(16, 8, 16))) {
                chest |= overworld.getBlockState(p).is(net.minecraft.world.level.block.Blocks.CHEST);
            }
            check(chest, name + " has no chest");
            if (cave) {
                boolean ladder = false;
                for (int dy = 0; dy < 45 && !ladder; dy++) {
                    for (BlockPos p : BlockPos.betweenClosed(at.offset(-12, dy, -12), at.offset(12, dy, 12))) {
                        ladder |= overworld.getBlockState(p).is(net.minecraft.world.level.block.Blocks.LADDER);
                    }
                }
                check(ladder, "the warren has no shaft ladder");
            }
        }
    }

    private static final class GoblinTribeCheck {
        static boolean isCave(int tribe) {
            return dev.ohnelags.iaflegends.goblin.GoblinTribe.byId(tribe).cave;
        }
    }

    /**
     * The real End: its fight's dragon becomes the Aeon Dragon (named, visible and audible, with the configured health), and when it falls
     * the egg lies on the portal that the fight has built, and the End of Eternity next to it.
     * Nobody is in the End, so its chunks do not tick: the entities are driven by hand, as in the gametests.
     */
    private static void checkAeon(MinecraftServer server) throws ReflectiveOperationException {
        ServerLevel end = server.getLevel(net.minecraft.world.level.Level.END);
        check(end != null && end.getDragonFight() != null, "the End has no dragon fight");
        for (int cx = -4; cx <= 4; cx++) {
            for (int cz = -4; cz <= 4; cz++) {
                end.getChunk(cx, cz);
            }
        }
        var create = net.minecraft.world.level.dimension.end.EndDragonFight.class.getDeclaredMethod("createNewDragon");
        create.setAccessible(true);
        var shadow = (net.minecraft.world.entity.boss.enderdragon.EnderDragon) create.invoke(end.getDragonFight());
        check(shadow != null && shadow.getUUID().equals(end.getDragonFight().getDragonUUID()), "the fight did not create its dragon");
        shadow.tickCount = 39;
        for (int t = 0; t < 120; t++) {
            shadow.tickCount++; // the level counts the ticks, not Entity.tick
            shadow.tick();
            dev.ohnelags.iaflegends.aeon.AeonBinding.tick(end, shadow);
        }
        check(dev.ohnelags.iaflegends.aeon.AeonBinding.isBound(shadow), "the dragon of the fight is not the Aeon Dragon");
        check(dev.ohnelags.iaflegends.aeon.AeonBinding.looksAeon(shadow) && !shadow.isInvisible() && !shadow.isSilent() && shadow.getMaxHealth() > 900.0F, "the Aeon Dragon is hidden, silent, unnamed or has vanilla health");
        IafLegends.LOGGER.info("SMOKETEST aeon: health {}", shadow.getMaxHealth());
        shadow.kill(); // the kill command path: the dragon is removed first, the portal built right after
        dev.ohnelags.iaflegends.aeon.AeonBinding.onLeave(new net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent(shadow, end));
        dev.ohnelags.iaflegends.aeon.AeonBinding.flushPending(end);
        BlockPos podium = dev.ohnelags.iaflegends.aeon.AeonBinding.podium(end, shadow);
        check(end.getBlockState(podium.below()).is(dev.ohnelags.iaflegends.registry.LegendsBlocks.AEON_EGG.get()), "no Aeon Egg on the portal below " + podium + ": " + end.getBlockState(podium.below()));
        var items = end.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(podium).inflate(6, 8, 6),
                i -> i.getItem().is(dev.ohnelags.iaflegends.registry.LegendsItems.END_OF_ETERNITY.get()));
        check(items.size() == 1, "the End of Eternity is not on the portal: " + items.size());
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new IllegalStateException(message);
        }
    }
}
