package justjabka.mimic;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Mimic extends JavaPlugin {

    public static final String NAMESPACE = "mimic";
    public static final Logger LOGGER = LoggerFactory.getLogger(NAMESPACE);

    @Override
    public void onEnable() {
        MimicAttributes.initialize();
        MimicEffects.initialize();
    }

    @NonNull
    public static NamespacedKey key(@NonNull String value) {
        return new NamespacedKey(NAMESPACE, value);
    }
}