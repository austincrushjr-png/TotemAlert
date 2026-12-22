package totemalert;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class TotemAlert implements ClientModInitializer {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("totemalert.properties");
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static int volume = 100;   // percent
    private static int threshold = 20; // durability percent that counts as low
    private int cooldown = 0;

    public static void play(String name) {
        SoundEvent sound = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("totemalert", name));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0f, volume / 100f));
    }

    @Override
    public void onInitializeClient() {
        load();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) { cooldown = 0; return; }
            boolean low = false;
            for (EquipmentSlot slot : ARMOR) {
                ItemStack s = mc.player.getItemBySlot(slot);
                if (s.isDamageableItem() && (s.getMaxDamage() - s.getDamageValue()) * 100 <= s.getMaxDamage() * threshold) low = true;
            }
            if (!low) cooldown = 0;
            else if (cooldown-- <= 0) { play("mend"); cooldown = 200; } // repeats every 10 seconds
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(literal("totemalert")
            .then(literal("volume").then(argument("percent", IntegerArgumentType.integer(0, 100)).executes(c -> {
                volume = IntegerArgumentType.getInteger(c, "percent");
                save();
                play("totem");
                c.getSource().sendFeedback(Component.literal("Alert volume: " + volume + "%"));
                return 1;
            })))
            .then(literal("threshold").then(argument("percent", IntegerArgumentType.integer(1, 90)).executes(c -> {
                threshold = IntegerArgumentType.getInteger(c, "percent");
                save();
                c.getSource().sendFeedback(Component.literal("Mend warning at " + threshold + "% durability"));
                return 1;
            })))));
    }

    private static void load() {
        Properties p = new Properties();
        try (var in = Files.newInputStream(FILE)) {
            p.load(in);
            volume = Integer.parseInt(p.getProperty("volume", "100"));
            threshold = Integer.parseInt(p.getProperty("threshold", "20"));
        } catch (IOException | NumberFormatException ignored) { }
    }

    private static void save() {
        Properties p = new Properties();
        p.setProperty("volume", String.valueOf(volume));
        p.setProperty("threshold", String.valueOf(threshold));
        try (var out = Files.newOutputStream(FILE)) { p.store(out, null); } catch (IOException ignored) { }
    }
}
