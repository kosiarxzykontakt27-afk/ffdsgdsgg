package dev.vapevisual;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VapeVisualClient implements ClientModInitializer {
	public static final String MOD_ID = "vapevisual";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static KeyBinding menuKey;

	@Override
	public void onInitializeClient() {
		ModuleManager.load();

		menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.vapevisual.menu",
				InputUtil.Type.KEYSYM,
				GLFW.GLFW_KEY_RIGHT_SHIFT,
				"key.category.vapevisual"));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.wasPressed()) {
				if (client.currentScreen == null) {
					client.setScreen(new VapeScreen());
				}
			}
			HudRenderer.tick(client);
		});

		HudRenderCallback.EVENT.register(HudRenderer::render);
		LOGGER.info("vapevisual loaded: {} modules", ModuleManager.ALL.size());
	}
}
