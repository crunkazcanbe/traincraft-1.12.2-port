package train.common.core.handlers;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Registers every event in assets/tc/sounds.json so server->client sound packets resolve (#33). */
public class TCSounds {
    public static void register() {
        try (InputStream in = TCSounds.class.getResourceAsStream("/assets/tc/sounds.json")) {
            JsonObject root = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, ?> e : root.entrySet()) {
                ResourceLocation rl = new ResourceLocation("tc", e.getKey());
                ForgeRegistries.SOUND_EVENTS.register(new SoundEvent(rl).setRegistryName(rl));
            }
        } catch (Exception ex) {
            System.err.println("[Traincraft] could not register sounds: " + ex);
        }
    }

    /** Registered event for a tc sound name (with or without "tc:"), or null if unknown. */
    public static SoundEvent get(String name) {
        return ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(name.contains(":") ? name : "tc:" + name));
    }
}
