package de.blockesp;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Zeichnet ueber Vanillas Debug-Formen ("Gizmos"), ignoreOcclusion = durch Waende sichtbar. */
public final class EspRenderer {
	private static final int MAX_TRACERS = 200;

	private EspRenderer() {
	}

	public static void render() {
		MinecraftClient client = MinecraftClient.getInstance();
		Config config = Config.get();
		if (!config.enabled || client.world == null || client.player == null) return;

		float tickProgress = client.getRenderTickCounter().getTickProgress(false);
		Vec3d start = client.player.getCameraPosVec(tickProgress)
				.add(client.player.getRotationVec(tickProgress));
		int tracers = 0;

		for (BlockPos pos : Scanner.visible()) {
			BlockState state = client.world.getBlockState(pos);
			Integer rgb = config.blocks.get(Registries.BLOCK.getId(state.getBlock()).toString());
			if (rgb == null) continue; // inzwischen abgebaut oder abgewaehlt

			int stroke = 0xFF000000 | rgb;
			DrawStyle style = config.fill
					? DrawStyle.filledAndStroked(stroke, 2.0F, 0x33000000 | rgb)
					: DrawStyle.stroked(stroke, 2.0F);
			GizmoDrawing.box(pos, style).ignoreOcclusion();

			if (config.tracers && tracers++ < MAX_TRACERS) {
				GizmoDrawing.line(start, Vec3d.ofCenter(pos), stroke, 1.5F).ignoreOcclusion();
			}
		}
	}
}
