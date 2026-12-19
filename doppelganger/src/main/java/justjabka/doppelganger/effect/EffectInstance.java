package justjabka.doppelganger.effect;

import com.github.retrooper.packetevents.manager.player.PlayerManager;
import com.github.retrooper.packetevents.protocol.potion.PotionType;
import com.github.retrooper.packetevents.protocol.potion.PotionTypes;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerRemoveEntityEffect;
import justjabka.doppelganger.Doppelganger;
import justjabka.doppelganger.DoppelgangerRegistries;
import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@NullMarked
public class EffectInstance implements Keyed {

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
        if (entity instanceof Player player) {
            addClientSideEffect(player);
        }

        this.effect.addAttributeModifiers(entity, this.amplifier);
        this.effect.onStart(entity, this.amplifier);
    }

    public boolean tick(LivingEntity entity) {
        if (isEnded()) {
            end(entity);
            return false;
        }

        if (isFinite()) {
            decreaseDuration();
        }

        this.effect.onTick(entity, this.amplifier);

        if (this.isVisible()) {
            showParticles(entity);
        }

        return true;
    }

    public void end(LivingEntity entity) {
        if (entity instanceof Player player) {
            removeClientSideEffect(player);
        }

        this.effect.removeAttributeModifiers(entity);
        this.effect.onEnd(entity);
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

    public static class Codec {

        public static @Nullable EffectInstance read(PersistentDataContainer pdc) {
            if (pdc.isEmpty()) return null;

            final Effect effect = getEffect(pdc);
            if (effect == null) return null;

            final int duration = pdc.getOrDefault(EffectManager.DURATION_KEY, PersistentDataType.INTEGER, EffectManager.DEFAULT_DURATION);
            final int amplifier = pdc.getOrDefault(EffectManager.AMPLIFIER_KEY, PersistentDataType.INTEGER, EffectManager.DEFAULT_AMPLIFIER);
            final boolean visibility = pdc.getOrDefault(EffectManager.SHOW_PARTICLES_KEY, PersistentDataType.BOOLEAN, EffectManager.DEFAULT_SHOW_PARTICLES);

            return new EffectInstance(effect, duration, amplifier, visibility);
        }

        public static void write(PersistentDataContainer pdc, EffectInstance effect) {
            pdc.set(EffectManager.ID_KEY, PersistentDataType.STRING, effect.getKey().asString());
            pdc.set(EffectManager.DURATION_KEY, PersistentDataType.INTEGER, effect.getDuration());
            pdc.set(EffectManager.AMPLIFIER_KEY, PersistentDataType.INTEGER, effect.getAmplifier());
            pdc.set(EffectManager.SHOW_PARTICLES_KEY, PersistentDataType.BOOLEAN, effect.isVisible());
        }

        public static List<EffectInstance> readList(List<PersistentDataContainer> pdc) {
            if (pdc.isEmpty()) return new ArrayList<>();

            List<EffectInstance> list = new ArrayList<>();
            for (PersistentDataContainer container : pdc) {
                if (container.isEmpty()) continue;

                EffectInstance instance = read(container);
                if (instance == null) continue;

                list.add(instance);
            }

            return List.copyOf(list);
        }

        public static void writeList(PersistentDataContainer pdc, NamespacedKey key, List<EffectInstance> effects) {
            List<PersistentDataContainer> list = new ArrayList<>();

            for (EffectInstance effect : effects) {
                PersistentDataContainer container = pdc.getAdapterContext().newPersistentDataContainer();
                write(container, effect);
                list.add(container);
            }

            pdc.set(key, PersistentDataType.LIST.dataContainers(), list);
        }

        private static @Nullable Effect getEffect(PersistentDataContainer pdc) {
            String effectStr = pdc.get(EffectManager.ID_KEY, PersistentDataType.STRING);
            if (effectStr == null) return null;

            NamespacedKey effectKey = NamespacedKey.fromString(effectStr);
            if (effectKey == null) return null;

            return DoppelgangerRegistries.EFFECTS.get(effectKey);
        }
    }
}
