package cz.stunslam;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class StunSlamScreen extends Screen {
    private boolean listening = false;
    private Button keyButton;

    public StunSlamScreen() {
        super(Component.literal("Stun Slam nastavení"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 40;

        keyButton = addRenderableWidget(Button.builder(keyText(), b -> {
            listening = true;
            b.setMessage(Component.literal("> Zmáčkni klávesu <"));
        }).bounds(x, y, 200, 20).build());

        addRenderableWidget(Button.builder(delayText(), b -> {
            StunSlamClient.delay = StunSlamClient.delay % 5 + 1;
            StunSlamClient.save();
            b.setMessage(delayText());
        }).bounds(x, y + 26, 200, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Hotovo"), b -> onClose())
                .bounds(x, y + 60, 200, 20).build());
    }

    private Component keyText() {
        return Component.literal("Klávesa makra: ")
                .append(StunSlamClient.macroKey.getTranslatedKeyMessage());
    }

    private Component delayText() {
        return Component.literal("Zpoždění: " + StunSlamClient.delay + " tick");
    }

    private void bind(InputConstants.Key key) {
        StunSlamClient.macroKey.setKey(key);
        KeyMapping.resetMapping();
        minecraft.options.save();
        listening = false;
        keyButton.setMessage(keyText());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (listening) {
            if (event.isEscape()) {
                listening = false;
                keyButton.setMessage(keyText());
            } else {
                bind(InputConstants.getKey(event));
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (listening) {
            bind(InputConstants.Type.MOUSE.getOrCreate(event.button()));
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }
}
