package dev.ohnelags.iaflegends.registry;

import dev.ohnelags.iaflegends.IafLegends;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Every sound of the mod. The audio files are synthesized by {@code tools/gen_sounds.py}, which also writes
 * {@code sounds.json}; a gametest checks that each event here has an entry and files there.
 */
public final class LegendsSounds {
    public static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(Registries.SOUND_EVENT, IafLegends.MOD_ID);

    /** Event name with its English and German subtitle (read by the language datagen). */
    public record Info(String name, String en, String de) {
        public String subtitleKey() {
            return "subtitles." + IafLegends.MOD_ID + "." + name;
        }
    }

    public static final List<Info> INFO = new ArrayList<>();

    private static DeferredHolder<SoundEvent, SoundEvent> reg(String name, String en, String de) {
        INFO.add(new Info(name, en, de));
        return REGISTRY.register(name, () -> SoundEvent.createVariableRangeEvent(IafLegends.id(name)));
    }

    public static final DeferredHolder<SoundEvent, SoundEvent> AEON_DEATH = reg("aeon.death", "Aeon Dragon dies", "Aeon-Drache stirbt");
    public static final DeferredHolder<SoundEvent, SoundEvent> AEON_FLAP = reg("aeon.flap", "Aeon Dragon wings beat", "Aeon-Drache schlägt mit den Flügeln");
    public static final DeferredHolder<SoundEvent, SoundEvent> AEON_HURT = reg("aeon.hurt", "Aeon Dragon hurt", "Aeon-Drache wird verletzt");
    public static final DeferredHolder<SoundEvent, SoundEvent> AEON_ROAR = reg("aeon.roar", "Aeon Dragon roars", "Aeon-Drache brüllt");
    public static final DeferredHolder<SoundEvent, SoundEvent> AEON_WARP = reg("aeon.warp", "Time warps", "Die Zeit verzerrt sich");
    public static final DeferredHolder<SoundEvent, SoundEvent> AEON_TAMED_AMBIENT = reg("aeon_tamed.ambient", "Aeon Dragon rumbles", "Äon-Drache grollt");
    public static final DeferredHolder<SoundEvent, SoundEvent> AEON_TAMED_DEATH = reg("aeon_tamed.death", "Aeon Dragon dies", "Äon-Drache stirbt");
    public static final DeferredHolder<SoundEvent, SoundEvent> AEON_TAMED_HURT = reg("aeon_tamed.hurt", "Aeon Dragon hurt", "Äon-Drache wird verletzt");
    public static final DeferredHolder<SoundEvent, SoundEvent> AUTOMATON_AMBIENT = reg("automaton.ambient", "Automaton whirs", "Automat surrt");
    public static final DeferredHolder<SoundEvent, SoundEvent> AUTOMATON_CLAIM = reg("automaton.claim", "Machine is claimed", "Maschine wird übernommen");
    public static final DeferredHolder<SoundEvent, SoundEvent> AUTOMATON_DEATH = reg("automaton.death", "Automaton shuts down", "Automat fährt herunter");
    public static final DeferredHolder<SoundEvent, SoundEvent> AUTOMATON_HURT = reg("automaton.hurt", "Automaton clangs", "Automat scheppert");
    public static final DeferredHolder<SoundEvent, SoundEvent> AUTOMATON_SAW = reg("automaton.saw", "Automaton blades whirl", "Automatenklingen wirbeln");
    public static final DeferredHolder<SoundEvent, SoundEvent> AUTOMATON_SHOOT = reg("automaton.shoot", "Automaton fires", "Automat schießt");
    public static final DeferredHolder<SoundEvent, SoundEvent> AUTOMATON_STEP = reg("automaton.step", "Automaton clanks", "Automat klappert");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLACK_FROST_AMBIENT = reg("black_frost.ambient", "Black Frost rumbles", "Black Frost grollt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLACK_FROST_DEATH = reg("black_frost.death", "Black Frost dies", "Black Frost stirbt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLACK_FROST_HURT = reg("black_frost.hurt", "Black Frost hurt", "Black Frost wird verletzt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLACK_FROST_ROAR = reg("black_frost.roar", "Black Frost roars", "Black Frost brüllt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLACK_FROST_TAME = reg("black_frost.tame", "Black Frost is tamed", "Black Frost wird gezähmt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CASTLE_VAMPIRE_AMBIENT = reg("castle_vampire.ambient", "Vampire hisses", "Vampir zischt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CASTLE_VAMPIRE_DEATH = reg("castle_vampire.death", "Vampire dies", "Vampir stirbt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CASTLE_VAMPIRE_HURT = reg("castle_vampire.hurt", "Vampire hurt", "Vampir wird verletzt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVE_VAMPIRE_AMBIENT = reg("cave_vampire.ambient", "Vampire chitters", "Vampir zirpt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVE_VAMPIRE_BITE = reg("cave_vampire.bite", "Vampire bites", "Vampir beißt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVE_VAMPIRE_DEATH = reg("cave_vampire.death", "Vampire screeches", "Vampir kreischt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVE_VAMPIRE_HURT = reg("cave_vampire.hurt", "Vampire hurt", "Vampir wird verletzt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CREATOR_CHARGE = reg("creator.charge", "Automaton Creator charges", "Automaton-Schöpfer stürmt an");
    public static final DeferredHolder<SoundEvent, SoundEvent> CREATOR_DEATH = reg("creator.death", "Automaton Creator collapses", "Automaton-Schöpfer bricht zusammen");
    public static final DeferredHolder<SoundEvent, SoundEvent> CREATOR_GATLING = reg("creator.gatling", "Automaton Creator fires", "Automaton-Schöpfer feuert");
    public static final DeferredHolder<SoundEvent, SoundEvent> CREATOR_HURT = reg("creator.hurt", "Automaton Creator clangs", "Automaton-Schöpfer scheppert");
    public static final DeferredHolder<SoundEvent, SoundEvent> CREATOR_STEP = reg("creator.step", "Automaton Creator stomps", "Automaton-Schöpfer stampft");
    public static final DeferredHolder<SoundEvent, SoundEvent> CREATOR_STOMP = reg("creator.stomp", "Ground shakes", "Der Boden bebt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CREATOR_SUMMON = reg("creator.summon", "Machines assemble", "Maschinen werden gebaut");
    public static final DeferredHolder<SoundEvent, SoundEvent> CREATOR_WAKE = reg("creator.wake", "Automaton Creator awakens", "Automaton-Schöpfer erwacht");
    public static final DeferredHolder<SoundEvent, SoundEvent> DREAD_QUEEN_AMBIENT = reg("dread_queen.ambient", "Dread Queen whispers", "Dread Queen flüstert");
    public static final DeferredHolder<SoundEvent, SoundEvent> DREAD_QUEEN_ATTACK = reg("dread_queen.attack", "Dread Queen strikes", "Dread Queen schlägt zu");
    public static final DeferredHolder<SoundEvent, SoundEvent> DREAD_QUEEN_CAST = reg("dread_queen.cast", "Dread Queen casts", "Dread Queen zaubert");
    public static final DeferredHolder<SoundEvent, SoundEvent> DREAD_QUEEN_DEATH = reg("dread_queen.death", "Dread Queen shrieks", "Dread Queen kreischt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DREAD_QUEEN_HURT = reg("dread_queen.hurt", "Dread Queen hurt", "Dread Queen wird verletzt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DREAD_QUEEN_ROAR = reg("dread_queen.roar", "Dread Queen roars", "Dread Queen brüllt");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROST_SHATTER = reg("frost.shatter", "Ice shatters", "Eis zerspringt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_AMBIENT = reg("goblin.ambient", "Goblin gabbles", "Goblin schnattert");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_CACKLE = reg("goblin.cackle", "Goblin cackles", "Goblin kichert");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_DEATH = reg("goblin.death", "Goblin dies", "Goblin stirbt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_HURT = reg("goblin.hurt", "Goblin hurt", "Goblin wird verletzt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_THROW = reg("goblin.throw", "Goblin throws", "Goblin wirft");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_LEADER_AMBIENT = reg("goblin_leader.ambient", "Goblin chief grunts", "Goblinhäuptling grunzt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_LEADER_DEATH = reg("goblin_leader.death", "Goblin chief dies", "Goblinhäuptling stirbt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_LEADER_HURT = reg("goblin_leader.hurt", "Goblin chief hurt", "Goblinhäuptling wird verletzt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_LEADER_ROAR = reg("goblin_leader.roar", "Goblin chief roars", "Goblinhäuptling brüllt");
    public static final DeferredHolder<SoundEvent, SoundEvent> IFRIT_AMBIENT = reg("ifrit.ambient", "Ifrit rumbles", "Ifrit grollt");
    public static final DeferredHolder<SoundEvent, SoundEvent> IFRIT_DEATH = reg("ifrit.death", "Ifrit dies", "Ifrit stirbt");
    public static final DeferredHolder<SoundEvent, SoundEvent> IFRIT_FIREBALL = reg("ifrit.fireball", "Ifrit hurls fire", "Ifrit schleudert Feuer");
    public static final DeferredHolder<SoundEvent, SoundEvent> IFRIT_FLAMES = reg("ifrit.flames", "Flames roar", "Flammen toben");
    public static final DeferredHolder<SoundEvent, SoundEvent> IFRIT_HURT = reg("ifrit.hurt", "Ifrit hurt", "Ifrit wird verletzt");
    public static final DeferredHolder<SoundEvent, SoundEvent> IFRIT_ROAR = reg("ifrit.roar", "Ifrit roars", "Ifrit brüllt");
    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_AMBIENT = reg("kraken.ambient", "Kraken stirs", "Kraken regt sich");
    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_DEATH = reg("kraken.death", "Kraken dies", "Kraken stirbt");
    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_HURT = reg("kraken.hurt", "Kraken hurt", "Kraken wird verletzt");
    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_INK = reg("kraken.ink", "Kraken squirts ink", "Kraken spritzt Tinte");
    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_ROAR = reg("kraken.roar", "Kraken roars", "Kraken brüllt");
    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_SLAM = reg("kraken.slam", "Kraken slams", "Kraken schlägt zu");
    public static final DeferredHolder<SoundEvent, SoundEvent> KRAKEN_TENTACLE = reg("kraken.tentacle", "Tentacle is torn off", "Tentakel wird abgerissen");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNICORN_AMBIENT = reg("unicorn.ambient", "Unicorn nickers", "Einhorn schnaubt");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNICORN_DEATH = reg("unicorn.death", "Unicorn dies", "Einhorn stirbt");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNICORN_HEAL = reg("unicorn.heal", "Unicorn heals", "Einhorn heilt");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNICORN_HURT = reg("unicorn.hurt", "Unicorn hurt", "Einhorn wird verletzt");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNICORN_WHINNY = reg("unicorn.whinny", "Unicorn whinnies", "Einhorn wiehert");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAMPIRE_CAST = reg("vampire.cast", "Vampire casts", "Vampir zaubert");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAMPIRE_TELEPORT = reg("vampire.teleport", "Vampire vanishes", "Vampir verschwindet");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAMPIRE_WINGS = reg("vampire.wings", "Wings flutter", "Flügel flattern");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAMPIRE_LORD_AMBIENT = reg("vampire_lord.ambient", "Vampire Lord whispers", "Vampirlord flüstert");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAMPIRE_LORD_DEATH = reg("vampire_lord.death", "Vampire Lord dies", "Vampirlord stirbt");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAMPIRE_LORD_HEARTBEAT = reg("vampire_lord.heartbeat", "Heart beats", "Herz schlägt");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAMPIRE_LORD_HURT = reg("vampire_lord.hurt", "Vampire Lord hurt", "Vampirlord wird verletzt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEREWOLF_AMBIENT = reg("werewolf.ambient", "Werewolf growls", "Werwolf knurrt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEREWOLF_BITE = reg("werewolf.bite", "Werewolf snarls", "Werwolf faucht");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEREWOLF_DEATH = reg("werewolf.death", "Werewolf dies", "Werwolf stirbt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEREWOLF_HOWL = reg("werewolf.howl", "Werewolf howls", "Werwolf heult");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEREWOLF_HURT = reg("werewolf.hurt", "Werewolf hurt", "Werwolf wird verletzt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEREWOLF_TRANSFORM = reg("werewolf.transform", "Werewolf transforms", "Werwolf verwandelt sich");

    private LegendsSounds() {
    }
}
