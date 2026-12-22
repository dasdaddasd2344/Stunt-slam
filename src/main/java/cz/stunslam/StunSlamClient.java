package cz.stunslam;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;

public class StunSlamClient implements ClientModInitializer {
    public static KeyMapping macroKey;
    public static KeyMapping menuKey;
    public static int delay = 1; // ticky mezi sekerou a mace

    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("stunslam.txt");

    private int step = 0; // 0 = nic, 1 = čeká na mace, 2 = vrátit slot
    private int wait;
    private int originalSlot;
    private int maceSlot;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("stunslam", "main"));
        macroKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.stunslam.macro", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, category));
        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.stunslam.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, category));
        load();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft client) {
        while (menuKey.consumeClick()) {
            client.setScreen(new StunSlamScreen());
        }
        boolean pressed = false;
        while (macroKey.consumeClick()) pressed = true;

        if (client.player == null || client.gameMode == null || client.screen != null) {
            step = 0;
            return;
        }
        var inventory = client.player.getInventory();

        if (step == 0) {
            if (!pressed) return;
            if (!(client.hitResult instanceof EntityHitResult)) {
                message(client, "Stun Slam: nemíříš na cíl v dosahu");
                return;
            }
            int axeSlot = find(client, s -> s.is(ItemTags.AXES));
            maceSlot = find(client, s -> s.is(Items.MACE));
            if (axeSlot < 0 || maceSlot < 0) {
                message(client, axeSlot < 0 ? "Stun Slam: chybí sekera na hotbaru"
                        : "Stun Slam: chybí mace na hotbaru");
                return;
            }
            message(client, "Stun Slam!");
            originalSlot = inventory.getSelectedSlot();
            inventory.setSelectedSlot(axeSlot);
            attack(client);
            step = 1;
            wait = delay;
        } else if (--wait <= 0) {
            if (step == 1) {
                inventory.setSelectedSlot(maceSlot);
                attack(client);
                step = 2;
                wait = 2;
            } else {
                inventory.setSelectedSlot(originalSlot);
                step = 0;
            }
        }
    }

    private static void message(Minecraft client, String text) {
        client.player.sendOverlayMessage(Component.literal(text));
    }

    private static int find(Minecraft client, Predicate<ItemStack> match) {
        for (int i = 0; i < 9; i++) {
            if (match.test(client.player.getInventory().getItem(i))) return i;
        }
        return -1;
    }

    // Útočí jen na to, na co opravdu míříš a dosáhneš
    private static void attack(Minecraft client) {
        if (client.hitResult instanceof EntityHitResult hit) {
            client.gameMode.attack(client.player, hit.getEntity());
            client.player.swing(InteractionHand.MAIN_HAND);
        }
    }

    public static void save() {
        try {
            Files.writeString(CONFIG, Integer.toString(delay));
        } catch (Exception ignored) {
        }
    }

    private static void load() {
        try {
            delay = Math.clamp(Integer.parseInt(Files.readString(CONFIG).trim()), 1, 5);
        } catch (Exception ignored) {
        }
    }
}
