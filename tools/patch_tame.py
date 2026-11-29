"""One-off patch: taming Black Frost with the crown and full staff shots. Kept for reference."""


def edit(p, pairs):
    s = open(p, encoding="utf-8").read()
    for old, new in pairs:
        assert s.count(old) == 1, (p, old)
        s = s.replace(old, new)
    open(p, "w", encoding="utf-8").write(s)


b = "src/main/java/dev/ohnelags/iaflegends/"
edit(b + "config/LegendsConfig.java", [
    ("    public static final ModConfigSpec.IntValue BLACK_FROST_STAGE;",
     "    public static final ModConfigSpec.IntValue BLACK_FROST_STAGE;\n    public static final ModConfigSpec.IntValue BLACK_FROST_TAME_SHOTS;"),
    ("        PORTAL_SHARD_FIRST_CHANCE = ",
     """        BLACK_FROST_TAME_SHOTS = b.comment("A player wearing the Crown of the Dread Queen tames Black Frost with this many fully charged",
                        "shots of the Staff of the Dreaded Queen (the shots must follow each other within 30 seconds).")
                .defineInRange("blackFrostTameShots", 3, 1, 20);
        PORTAL_SHARD_FIRST_CHANCE = """)])

edit(b + "dread/entity/BlackFrost.java", [
    ("    @Nullable\n    private UUID queenId;\n", """    /** Fully charged shots a player has to land (wearing the crown) within this many ticks of each other. */
    public static final int TAME_WINDOW = 600;

    @Nullable
    private UUID queenId;
    private int tameShots;
    private long lastTameShot = Long.MIN_VALUE;
"""),
    ("""        // Her corpse can still be harvested like every Ice and Fire dragon; while alive she does not let anyone near.
        return this.isModelDead() ? super.mobInteract(player, hand) : InteractionResult.PASS;
    }

    @Override
    public boolean isTame() {
        return false;
    }

    @Override
    protected boolean shouldTarget(Entity entity) {
        return !(entity instanceof IDreadMob) && super.shouldTarget(entity)
                || entity instanceof DragonBaseEntity dragon && !(dragon instanceof BlackFrost) && !dragon.isMobDead();
    }
""", """        // Her corpse can still be harvested like every Ice and Fire dragon, and a tamed Black Frost is handled like any
        // tamed dragon; while she is wild and alive she does not let anyone near.
        return this.isModelDead() || this.isTame() ? super.mobInteract(player, hand) : InteractionResult.PASS;
    }

    /** True if this player's next fully charged shot counts towards taming her: crowned, and she is wild and alive. */
    public boolean canBeTamedBy(Player player) {
        return !this.isTame() && this.isAlive() && !this.isModelDead() && DreadEvents.wearsCrown(player);
    }

    /**
     * A fully charged staff shot of a crowned player lands. After {@code blackFrostTameShots} of them in a row she
     * bows her head and is yours. Returns true once she is tamed.
     */
    public boolean tameShot(Player shooter) {
        if (!this.canBeTamedBy(shooter)) {
            return false;
        }
        long now = this.level().getGameTime();
        if (now - this.lastTameShot > TAME_WINDOW) {
            this.tameShots = 0;
        }
        this.lastTameShot = now;
        this.tameShots++;
        int needed = LegendsConfig.BLACK_FROST_TAME_SHOTS.get();
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + this.getBbHeight() / 2, this.getZ(),
                    60, this.getBbWidth() / 2, this.getBbHeight() / 3, this.getBbWidth() / 2, 0.05);
            level.playSound(null, this.blockPosition(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_RESONATE, net.minecraft.sounds.SoundSource.HOSTILE, 3.0F, 0.6F);
        }
        if (this.tameShots >= needed) {
            this.tameBy(shooter);
            return true;
        }
        shooter.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.iaf_legends.black_frost.bond", this.tameShots, needed), true);
        return false;
    }

    /** She is yours: bound to the queen no more, her owner is the player. */
    public void tameBy(Player owner) {
        this.queenId = null;
        this.tameShots = 0;
        this.setTarget(null);
        this.tame(owner);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, this.getX(), this.getY() + this.getBbHeight() / 2, this.getZ(),
                    30, this.getBbWidth() / 2, this.getBbHeight() / 3, this.getBbWidth() / 2, 0.1);
            level.playSound(null, this.blockPosition(), net.minecraft.sounds.SoundEvents.ENDER_DRAGON_GROWL, net.minecraft.sounds.SoundSource.HOSTILE, 3.0F, 0.8F);
        }
        owner.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.iaf_legends.black_frost.tamed"), false);
    }

    public int tameProgress() {
        return this.tameShots;
    }

    @Override
    protected boolean shouldTarget(Entity entity) {
        if (this.isTame()) {
            return !(entity instanceof IDreadMob) && super.shouldTarget(entity);
        }
        return !(entity instanceof IDreadMob) && super.shouldTarget(entity)
                || entity instanceof DragonBaseEntity dragon && !(dragon instanceof BlackFrost) && !dragon.isMobDead();
    }
"""),
    ("import dev.ohnelags.iaflegends.config.LegendsConfig;", "import dev.ohnelags.iaflegends.config.LegendsConfig;\nimport dev.ohnelags.iaflegends.dread.DreadEvents;"),
])

edit(b + "dread/entity/GlacialOrb.java", [
    ("    private void freeze(LivingEntity target, Entity owner) {\n        this.frozen.add(target.getUUID());\n",
     """    private void freeze(LivingEntity target, Entity owner) {
        this.frozen.add(target.getUUID());
        if (this.power >= 0.99F && target instanceof BlackFrost frost && owner instanceof net.minecraft.world.entity.player.Player player
                && frost.canBeTamedBy(player)) {
            // a full charge from a crowned player does not hurt her: it works on her will
            frost.tameShot(player);
            return;
        }
"""),
])

edit(b + "dread/entity/DreadQueen.java", [
    ("""                && server.getEntity(this.blackFrostId) instanceof BlackFrost frost) {
            return frost;""", """                && server.getEntity(this.blackFrostId) instanceof BlackFrost frost && !frost.isTame()) {
            return frost; // a tamed Black Frost is no longer hers"""),
])

lang_en = '''
            add("message.iaf_legends.black_frost.bond", "Black Frost shudders... (%s/%s)");
            add("message.iaf_legends.black_frost.tamed", "Black Frost bows her head. She is yours.");'''
lang_de = '''
            add("message.iaf_legends.black_frost.bond", "Black Frost erschaudert... (%s/%s)");
            add("message.iaf_legends.black_frost.tamed", "Black Frost senkt das Haupt. Sie gehört dir.");'''
edit(b + "data/LegendsDataGen.java", [
    ('            add("biome.iaf_legends.dread_wastes", "Dread Wastes");', lang_en + '\n            add("biome.iaf_legends.dread_wastes", "Dread Wastes");'),
])
s = open(b + "data/LegendsDataGen.java", encoding="utf-8").read()
marker = 'add("biome.iaf_legends.dread_wastes", "Dread Wastes");'
# the German block has its own biome entries: find the next biome line after the English one
import re
m = re.search(r'add\("biome\.iaf_legends\.dread_wastes", "[^"]+"\);', s[s.index(marker) + len(marker):])
assert m, "German biome line not found"
pos = s.index(marker) + len(marker) + m.start()
s = s[:pos] + lang_de.lstrip("\n") + "\n            " + s[pos:]
open(b + "data/LegendsDataGen.java", "w", encoding="utf-8").write(s)
