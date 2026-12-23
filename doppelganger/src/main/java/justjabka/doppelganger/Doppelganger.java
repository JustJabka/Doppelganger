package justjabka.doppelganger;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.manager.player.PlayerManager;
import io.github.retrooper.packetevents.factory.spigot.SpigotPacketEventsBuilder;
import justjabka.doppelganger.common.impl.AttributeRegistry;
import justjabka.doppelganger.common.impl.EffectRegistry;
import justjabka.doppelganger.effect.EffectListener;
import justjabka.doppelganger.entity.EntityListener;
import justjabka.doppelganger.entity.EntityRunnable;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Doppelganger extends JavaPlugin {

    private static Doppelganger INSTANCE;

    public static final String NAMESPACE = "doppelganger";
    public static final Logger LOGGER = LoggerFactory.getLogger(NAMESPACE);

    @NonNull
    public static Doppelganger getInstance() {
        return INSTANCE;
    }

    @NonNull
    public static NamespacedKey key(@NonNull String value) {
        return new NamespacedKey(NAMESPACE, value);
    }

    @Override
    public void onEnable() {
        PacketEvents.getAPI().init();

        // Listeners
        PluginManager pm = this.getServer().getPluginManager();
        pm.registerEvents(new EntityListener(), this);
        pm.registerEvents(new EffectListener(), this);

        // Runnables
        new EntityRunnable().runTaskTimer(this, 0, 1);
    }

    @Override
    public void onDisable() {
        PacketEvents.getAPI().terminate();
    }

    @Override
    public void onLoad() {
        INSTANCE = this;

        DoppelgangerRegistries.ATTRIBUTES = new AttributeRegistry();
        DoppelgangerRegistries.EFFECTS = new EffectRegistry();

        PacketEvents.setAPI(SpigotPacketEventsBuilder.build(this));
        PacketEvents.getAPI().load();
    }

    public static PlayerManager getPlayerManager() {
        return PacketEvents.getAPI().getPlayerManager();
    }
}
