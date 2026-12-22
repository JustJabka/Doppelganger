package justjabka.doppelganger.effect;

import com.google.common.collect.ComparisonChain;
import justjabka.doppelganger.Doppelganger;
import justjabka.doppelganger.DoppelgangerRegistries;
import justjabka.doppelganger.common.SerializationCodec;
import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@NullMarked
public class EffectInstance implements Keyed, Comparable<EffectInstance> {

    public static final Codec CODEC = new Codec();

    public static final int AMBIENT_ALPHA = (int) Math.floor(38.25F);
    public static final int INFINITE_DURATION = -1;
    public static final int MAX_DURATION = Integer.MAX_VALUE;
    public static final int MAX_AMPLIFIER = 255;

    private static final Random RANDOM = new Random();

    private final Effect effect;
    private int duration;
    private int amplifier;
    private boolean ambient;
    private boolean visible;
    private boolean showIcon;

    public EffectInstance(final Effect effect) {
        this(effect, 0, 0);
    }

    public EffectInstance(final Effect effect, final int duration) {
        this(effect, duration, 0);
    }

    public EffectInstance(final Effect effect, final int duration, final int amplifier) {
        this(effect, duration, amplifier, false, true);
    }

    public EffectInstance(final Effect effect, final int duration, final int amplifier, final boolean ambient, final boolean visible) {
        this(effect, duration, amplifier, ambient, visible, visible);
    }

    public EffectInstance(
            final Effect effect,
            final int duration,
            final int amplifier,
            final boolean ambient,
            final boolean visible,
            final boolean showIcon
    ) {
        this.effect = effect;
        this.duration = duration;
        this.amplifier = Math.clamp(amplifier, 0, MAX_AMPLIFIER);
        this.ambient = ambient;
        this.visible = visible;
        this.showIcon = showIcon;
    }

    public EffectInstance withEffect(final Effect effect) {
        return new EffectInstance(effect, this.duration, this.amplifier, this.ambient, this.visible, this.showIcon);
    }

    public EffectInstance withAmplifier(final int amplifier) {
        return new EffectInstance(this.effect, this.duration, amplifier, this.ambient, this.visible, this.showIcon);
    }

    public EffectInstance withDuration(final int duration) {
        return new EffectInstance(this.effect, duration, this.amplifier, this.ambient, this.visible, this.showIcon);
    }

    public EffectInstance withAmbient(final boolean ambient) {
        return new EffectInstance(this.effect, this.duration, this.amplifier, ambient, this.visible, this.showIcon);
    }

    public EffectInstance withVisibility(final boolean visible) {
        return new EffectInstance(this.effect, this.duration, this.amplifier, this.ambient, visible, this.showIcon);
    }

    public EffectInstance withIcon(final boolean showIcon) {
        return new EffectInstance(this.effect, this.duration, this.amplifier, this.ambient, this.visible, showIcon);
    }

    public EffectInstance(final EffectInstance copy) {
        this.effect = copy.effect;
        this.duration = copy.duration;
        this.amplifier = copy.amplifier;
        this.ambient = copy.ambient;
        this.visible = copy.visible;
        this.showIcon = copy.showIcon;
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

    public boolean isAmbient() {
        return this.ambient;
    }

    public boolean isVisible() {
        return this.visible;
    }

    public boolean showIcon() {
        return this.showIcon;
    }

    public void onEffectStarted(final LivingEntity entity) {
        this.effect.onStart(entity, this.amplifier);
    }

    public void onEffectAdded(final LivingEntity entity) {
        this.effect.onAdd(entity, this.amplifier);
    }

    public boolean tick(final LivingEntity entity) {
        if (isEnded()) {
            return false;
        }

        if (isFinite()) {
            decreaseDuration();
        }

        // TODO: implement hidden effect aka pain in the ass

        this.effect.onTick(entity, this.amplifier);

        if (this.isVisible()) {
            showParticles(entity);
        }

        return !isEnded();
    }

    public void onMobRemoved(final LivingEntity entity, final EntityRemoveEvent.Cause cause) {
        this.effect.onMobRemoved(entity, this.amplifier, cause);
    }

    public void onMobHurt(final LivingEntity entity, final DamageSource source, final double damage) {
        this.effect.onMobHurt(entity, this.amplifier, source, damage);
    }

    private void decreaseDuration() {
        this.duration -= 1;
    }

    public boolean update(final EffectInstance takeOver) {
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

        if (!takeOver.ambient && this.ambient || changed) {
            this.ambient = takeOver.ambient;
            changed = true;
        }

        if (takeOver.visible != this.visible) {
            this.visible = takeOver.visible;
            changed = true;
        }

        if (takeOver.showIcon != this.showIcon) {
            this.showIcon = takeOver.showIcon;
            changed = true;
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
        return this.duration == INFINITE_DURATION;
    }

    public boolean isFinite() {
        return !isInfinite();
    }

    private void showParticles(final LivingEntity entity) {
        int bound = entity.isInvisible() ? 15 : 4;
        int ambientFactor = this.ambient ? 5 : 1;

        if (RANDOM.nextInt(bound * ambientFactor) != 0) return;

        entity.getWorld().spawnParticle(
                Particle.ENTITY_EFFECT, // TODO: add support for particles other than ENTITY_EFFECT
                getParticleLocation(entity),
                1,
                0,
                0,
                0,
                isAmbient() ? this.effect.getColor().setAlpha(AMBIENT_ALPHA) : this.effect.getColor()
        );
    }

    private Location getParticleLocation(final LivingEntity entity) {
        Location location = entity.getLocation();

        double bbWidth = entity.getBoundingBox().getWidthX();
        double bbHeight = entity.getBoundingBox().getHeight();

        double x = location.getX() + getParticleSpread(bbWidth);
        double y = location.getY() + (RANDOM.nextDouble() * bbHeight);
        double z = location.getZ() + getParticleSpread(bbWidth);

        return new Location(entity.getWorld(), x, y, z);
    }

    private static double getParticleSpread(final double bbWidth) {
        double spread = 0.5;
        double progress = (2.0 * RANDOM.nextDouble() - 1.0) * spread;

        return bbWidth * progress;
    }

    @Override
    public int hashCode() {
        int result = this.effect.hashCode();
        result = 31 * result + this.duration;
        result = 31 * result + this.amplifier;
        result = 31 * result + (this.ambient ? 1 : 0);
        result = 31 * result + (this.visible ? 1 : 0);
        return 31 * result + (this.showIcon ? 1 : 0);
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        } else {
            return o instanceof EffectInstance that && this.duration == that.duration
                    && this.amplifier == that.amplifier
                    && this.ambient == that.ambient
                    && this.visible == that.visible
                    && this.showIcon == that.showIcon
                    && this.effect.equals(that.effect);
        }
    }

    @Override
    public int compareTo(final EffectInstance o) {
        int updateCutOff = 32147;
        return (this.getDuration() <= updateCutOff || o.getDuration() <= updateCutOff) && (!this.isAmbient() || !o.isAmbient())
                ? ComparisonChain.start()
                .compareFalseFirst(this.isAmbient(), o.isAmbient())
                .compareFalseFirst(this.isInfinite(), o.isInfinite())
                .compare(this.getDuration(), o.getDuration())
                .compare(this.getEffect().getColor().asARGB(), o.getEffect().getColor().asARGB())
                .result()
                : ComparisonChain.start()
                .compareFalseFirst(this.isAmbient(), o.isAmbient())
                .compare(this.getEffect().getColor().asARGB(), o.getEffect().getColor().asARGB())
                .result();
    }

    public static class Codec implements SerializationCodec<EffectInstance> {

        public static final NamespacedKey ID_KEY = Doppelganger.key("id");

        public static final NamespacedKey DURATION_KEY = Doppelganger.key("duration");
        public static final NamespacedKey AMPLIFIER_KEY = Doppelganger.key("amplifier");
        public static final NamespacedKey AMBIENT_KEY = Doppelganger.key("ambient");
        public static final NamespacedKey SHOW_PARTICLES_KEY = Doppelganger.key("show_particles");
        public static final NamespacedKey SHOW_ICON_KEY = Doppelganger.key("show_icon");

        public @Nullable EffectInstance read(PersistentDataContainer pdc) {
            if (pdc.isEmpty()) return null;

            final Effect effect = getEffect(pdc);
            if (effect == null) return null;

            final int duration = pdc.getOrDefault(DURATION_KEY, PersistentDataType.INTEGER, 0);
            final int amplifier = pdc.getOrDefault(AMPLIFIER_KEY, PersistentDataType.INTEGER, 0);
            final boolean ambient = pdc.getOrDefault(AMBIENT_KEY, PersistentDataType.BOOLEAN, false);
            final boolean visibility = pdc.getOrDefault(SHOW_PARTICLES_KEY, PersistentDataType.BOOLEAN, true);
            final boolean showIcon = pdc.getOrDefault(SHOW_ICON_KEY, PersistentDataType.BOOLEAN, true);

            return new EffectInstance(effect, duration, amplifier, ambient, visibility, showIcon);
        }

        public void write(PersistentDataContainer pdc, EffectInstance effect) {
            pdc.set(ID_KEY, PersistentDataType.STRING, effect.getKey().asString());
            pdc.set(DURATION_KEY, PersistentDataType.INTEGER, effect.getDuration());
            pdc.set(AMPLIFIER_KEY, PersistentDataType.INTEGER, effect.getAmplifier());
            pdc.set(AMBIENT_KEY, PersistentDataType.BOOLEAN, effect.isAmbient());
            pdc.set(SHOW_PARTICLES_KEY, PersistentDataType.BOOLEAN, effect.isVisible());
            pdc.set(SHOW_ICON_KEY, PersistentDataType.BOOLEAN, effect.showIcon());
        }

        public List<EffectInstance> readList(List<PersistentDataContainer> pdc) {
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

        public void writeList(PersistentDataContainer pdc, NamespacedKey key, List<EffectInstance> effects) {
            List<PersistentDataContainer> list = new ArrayList<>();

            for (EffectInstance effect : effects) {
                PersistentDataContainer container = pdc.getAdapterContext().newPersistentDataContainer();
                write(container, effect);
                list.add(container);
            }

            pdc.set(key, PersistentDataType.LIST.dataContainers(), list);
        }

        private @Nullable Effect getEffect(PersistentDataContainer pdc) {
            String effectStr = pdc.get(ID_KEY, PersistentDataType.STRING);
            if (effectStr == null) return null;

            NamespacedKey effectKey = NamespacedKey.fromString(effectStr);
            if (effectKey == null) return null;

            return DoppelgangerRegistries.EFFECTS.get(effectKey);
        }
    }
}
