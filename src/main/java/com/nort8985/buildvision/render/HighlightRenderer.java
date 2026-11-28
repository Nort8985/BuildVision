package com.nort8985.buildvision.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nort8985.buildvision.config.BuildVisionConfig;
import com.nort8985.buildvision.config.ConfigManager;
import com.nort8985.buildvision.helper.BuildHelper;
import com.nort8985.buildvision.util.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Highlights the block the player should place next: a soft glow box plus a wireframe outline.
 */
public final class HighlightRenderer {
	private static final float INFLATE = 0.002F;

	private final ConfigManager configManager;
	private final BuildHelper buildHelper;

	public HighlightRenderer(ConfigManager configManager, BuildHelper buildHelper) {
		this.configManager = configManager;
		this.buildHelper = buildHelper;
	}

	public void render(WorldRenderContext context) {
		BuildVisionConfig config = this.configManager.config();
		if (!config.highlightEnabled) {
			return;
		}
		BlockPos target = this.buildHelper.targetPos();
		if (target == null) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null) {
			return;
		}
		Vec3 camera = minecraft.gameRenderer.getMainCamera().position();
		PoseStack matrices = context.matrices();
		matrices.pushPose();
		matrices.translate(target.getX() - camera.x, target.getY() - camera.y, target.getZ() - camera.z);
		Matrix4f matrix = matrices.last().pose();

		int glow = Colors.withAlpha(config.colorHighlight, 0.20F);
		VertexConsumer filled = context.consumers().getBuffer(RenderTypes.debugFilledBox());
		BoxRenderer.drawFilledBox(filled, matrix, -INFLATE, -INFLATE, -INFLATE, 1.0F + INFLATE, 1.0F + INFLATE, 1.0F + INFLATE, glow);

		VertexConsumer lines = context.consumers().getBuffer(RenderTypes.lines());
		BoxRenderer.drawOutline(lines, matrix, -0.01F, -0.01F, -0.01F, 1.01F, 1.01F, 1.01F, Colors.withAlpha(config.colorHighlight, 1.0F));

		matrices.popPose();
	}
}
