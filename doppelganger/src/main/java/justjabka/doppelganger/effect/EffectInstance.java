package justjabka.doppelganger.effect;

import com.github.retrooper.packetevents.manager.player.PlayerManager;
import com.github.retrooper.packetevents.protocol.potion.PotionType;
import com.github.retrooper.packetevents.protocol.potion.PotionTypes;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerRemoveEntityEffect;
import justjabka.doppelganger.Doppelganger;
import justjabka.doppelganger.common.PersistentHolder;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.jspecify.annotations.NullMarked;

import java.util.Random;

@NullMarked
public class EffectInstance implements PersistentHolder {

    private static final Random RANDOM = new Random();

    private final Effect effect;
    private int duration;
    private int amplifier;
    private boolean visible;

    public EffectInstance(Effect effect) {
        this.effect = effect;
        this.duration = EffectManager.DEFAULT_DURATION;
        this.amplifier = EffectManager.DEFAULT_AMPLIFIER;
        this.visible = EffectManager.DEFAULT_SHOW_PARTICLES;
    }

    public EffectInstance(Effect effect, int duration) {
        this.effect = effect;
        this.duration = duration;
        this.amplifier = EffectManager.DEFAULT_AMPLIFIER;
        this.visible = EffectManager.DEFAULT_SHOW_PARTICLES;
    }

    public EffectInstance(Effect effect, int duration, int amplifier) {
        this.effect = effect;
        this.duration = duration;
        this.amplifier = amplifier;
        this.visible = EffectManager.DEFAULT_SHOW_PARTICLES;
    }

    public EffectInstance(Effect effect, int duration, int amplifier, boolean visible) {
        this.effect = effect;
        this.duration = duration;
        this.amplifier = amplifier;
        this.visible = visible;
    }

    public EffectInstance withEffect(Effect effect) {
        return new EffectInstance(effect, this.duration, this.amplifier, this.visible);
    }

    public EffectInstance withAmplifier(int amplifier) {
        return new EffectInstance(this.effect, this.duration, amplifier, this.visible);
    }

    public EffectInstance withDuration(int duration) {
        return new EffectInstance(this.effect, duration, this.amplifier, this.visible);
    }

    public EffectInstance withVisibility(boolean visible) {
        return new EffectInstance(this.effect, this.duration, this.amplifier, visible);
    }

    @Override
    public NamespacedKey getKey() {
        return this.effect.getKey();
    }

    @Override
    public NamespacedKey getContainerKey() {
        return EffectManager.ACTIVE_EFFECTS_KEY;
    }

    public Effect getEffect() {
        return this.effect;
    }

    public int getDuration() {
        return this.duration;
    }

    public int getAmplifier() {
        return this.amplifier;
    }

    public boolean isVisible() {
        return this.visible;
    }

    public void start(LivingEntity entity) {
        updateEntityData(entity);

        // TODO: finish ts
        if (entity instanceof Player player) {
            addClientSideEffect(player);
        }

        this.effect.addAttributeModifiers(entity, this.amplifier);
        this.effect.onStart(entity, this.amplifier);
    }

    public void tick(LivingEntity entity) {
        if (isEnded()) {
            end(entity);
            return;
        }

        if (isFinite()) {
            decreaseDuration();
        }

        this.effect.onTick(entity, this.amplifier);

        if (this.isVisible()) {
            showParticles(entity);
        }

        updateEntityData(entity);
    }

    public void end(LivingEntity entity) {
        this.effect.removeAttributeModifiers(entity);
        this.effect.onEnd(entity);

        if (entity instanceof Player player) {
            removeClientSideEffect(player);
        }

        removeContainerData(entity, getKey());
    }

    public void updateEntityData(LivingEntity entity) {
        setEntryInt(entity, EffectManager.DURATION_KEY, this.duration);
        setEntryInt(entity, EffectManager.AMPLIFIER_KEY, this.amplifier);
        setEntryBoolean(entity, EffectManager.SHOW_PARTICLES_KEY, this.visible);
    }

    private void decreaseDuration() {
        this.duration -= 1;
    }

    public boolean update(LivingEntity entity, EffectInstance takeOver) {
        boolean changed = false;

        if (!takeOver.effect.equals(this.effect)) {
            Doppelganger.LOGGER.warn("This method should only be called for matching effects!");
            return changed;
        }

        if (takeOver.amplifier > this.amplifier) {
            this.amplifier = takeOver.amplifier;
            this.duration = takeOver.duration;
            changed = true;
        } else if (this.isShorterDurationThan(takeOver)) {
            if (takeOver.amplifier == this.amplifier) {
                this.duration = takeOver.duration;
                changed = true;
            }
        }

        if (takeOver.visible != this.visible) {
            this.visible = takeOver.visible;
            changed = true;
        }

        if (changed) {
            updateEntityData(entity);

            if (entity instanceof Player player) {
                addClientSideEffect(player);
            }

            this.effect.removeAttributeModifiers(entity);
            this.effect.addAttributeModifiers(entity, this.amplifier);
        }

        return changed;
    }

    private boolean isShorterDurationThan(final EffectInstance other) {
        return this.isFinite() && (this.duration < other.duration || other.isInfinite());
    }

    public boolean endsWithin(final int ticks) {
        return isFinite() && this.duration <= ticks;
    }

    public boolean isEnded() {
        return this.duration <= 0 && isFinite();
    }

    public boolean isInfinite() {
        return this.duration == EffectManager.INFINITE_DURATION;
    }

    public boolean isFinite() {
        return !isInfinite();
    }

    private void showParticles(LivingEntity entity) {
        int bound = 4;

        if (RANDOM.nextInt(bound) != 0) return;

        entity.getWorld().spawnParticle(
                Particle.ENTITY_EFFECT,
                getParticleLocation(entity),
                1,
                0,
                0,
                0,
                this.effect.getColor()
        );
    }

    private Location getParticleLocation(LivingEntity entity) {
        Location location = entity.getLocation();

        double bbWidth = entity.getBoundingBox().getWidthX();
        double bbHeight = entity.getBoundingBox().getHeight();

        double x = location.getX() + getParticleSpread(bbWidth);
        double y = location.getY() + (RANDOM.nextDouble() * bbHeight);
        double z = location.getZ() + getParticleSpread(bbWidth);

        return new Location(entity.getWorld(), x, y, z);
    }

    private static double getParticleSpread(double bbWidth) {
        double spread = 0.5;
        double progress = (2.0 * RANDOM.nextDouble() - 1.0) * spread;

        return bbWidth * progress;
    }


    private void addClientSideEffect(Player player) {
        PlayerManager pm = Doppelganger.getPlayerManager();

        WrapperPlayServerEntityEffect packet = new WrapperPlayServerEntityEffect(
                player.getEntityId(),
                getRowByCategory(),
                this.amplifier,
                this.duration,
                (byte) 0b11
        );

        packet.setShowIcon(true);
        packet.setAmbient(false);

        pm.sendPacket(player, packet);
    }

    private void removeClientSideEffect(Player player) {
        PlayerManager pm = Doppelganger.getPlayerManager();

        WrapperPlayServerRemoveEntityEffect removePacket =
                new WrapperPlayServerRemoveEntityEffect(player.getEntityId(), getRowByCategory());
        pm.sendPacket(player, removePacket);
    }

    // Minecraft renders effects in hud in two rows
    // First row is only for beneficial effects
    // Seconds is for negative and neutral effects
    private PotionType getRowByCategory() {
        return this.effect.getCategory() == PotionEffectType.Category.BENEFICIAL ? PotionTypes.LUCK : PotionTypes.UNLUCK;
    }
}
