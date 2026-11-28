package com.nort8985.buildvision.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/**
 * Multi buffer source that redirects every block model into a single translucent render type so ghost blocks
 * blend instead of hiding the world behind them.
 *
 * <p>Block models normally ask for the solid/cutout/translucent layer of the block atlas; all of those share the
 * same vertex format, so redirecting them into the translucent layer is safe and gives us per vertex alpha.
 */
public final class GhostBufferSource implements MultiBufferSource {
	/** Cached once: {@code RenderTypes} allocates a new render type on every call. */
	private static final RenderType LAYER = RenderTypes.translucentMovingBlock();

	private final GhostVertexConsumer consumer = new GhostVertexConsumer();
	private boolean ready;

	/** Prepares the consumer for one frame; the delegate is the world's own buffer source. */
	public void begin(MultiBufferSource delegate, int tintRgb, float tintStrength, float alpha) {
		this.consumer.wrap(delegate.getBuffer(LAYER), tintRgb, tintStrength, alpha);
		this.ready = true;
	}

	public void end() {
		this.ready = false;
	}

	public void setTint(int tintRgb) {
		this.consumer.setTint(tintRgb);
	}

	public void setAlpha(float alpha) {
		this.consumer.setAlpha(alpha);
	}

	public static RenderType layer() {
		return LAYER;
	}

	@Override
	public VertexConsumer getBuffer(RenderType type) {
		return this.consumer;
	}
}
