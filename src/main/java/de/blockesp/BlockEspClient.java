package de.blockesp;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class BlockEspClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Config.load();

		KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("blockesp", "main"));
		KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.blockesp.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
		KeyBinding toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.blockesp.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menu.wasPressed()) {
				client.setScreen(new EspScreen());
			}
			while (toggle.wasPressed()) {
				Config.get().enabled = !Config.get().enabled;
				Config.save();
				if (client.player != null) {
					client.player.sendMessage(Text.literal("Block ESP: " + (Config.get().enabled ? "§aAN" : "§cAUS")), true);
				}
			}
			Scanner.tick(client);
		});

		WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> EspRenderer.render());
	}
}
