package com.nort8985.buildvision.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nort8985.buildvision.util.Colors;

/**
 * Vertex consumer wrapper that turns a normal block model into a translucent, status coloured ghost.
 *
 * <p>It overrides only the colour channel, every other vertex attribute (position, uv, light, normal) is passed
 * straight through, so the model keeps its shape, texture and orientation. Vertex alpha is forced to the
 * configured ghost opacity, which is what makes the translucent pipeline blend the block.
 *
 * <p>1.21.11's {@link VertexConsumer} has eight abstract methods; all higher level methods (putBulkData etc.)
 * are default methods that funnel into those, so wrapping is complete.
 */
public final class GhostVertexConsumer implements VertexConsumer {
	private VertexConsumer delegate;
	private int tint;
	private float alpha = 1.0F;
	private float tintStrength;

	/** (Re)binds this consumer to the buffer of one frame. */
	public void wrap(VertexConsumer delegate, int tintRgb, float tintStrength, float alpha) {
		this.delegate = delegate;
		this.tint = tintRgb;
		this.tintStrength = tintStrength;
		this.alpha = alpha;
	}

	public void setTint(int tintRgb) {
		this.tint = tintRgb;
	}

	public void setAlpha(float alpha) {
		this.alpha = alpha;
	}

	private int applyColor(int argb) {
		int r = Colors.red(argb);
		int g = Colors.green(argb);
		int b = Colors.blue(argb);
		if (this.tintStrength > 0.0F) {
			r = (int) (r * (1.0F - this.tintStrength) + r * this.tintStrength * Colors.red(this.tint) / 255.0F);
			g = (int) (g * (1.0F - this.tintStrength) + g * this.tintStrength * Colors.green(this.tint) / 255.0F);
			b = (int) (b * (1.0F - this.tintStrength) + b * this.tintStrength * Colors.blue(this.tint) / 255.0F);
		}
		int a = Colors.alpha(argb);
		int outAlpha = (int) ((a <= 0 ? 255 : a) * this.alpha);
		return Colors.argb(outAlpha, r, g, b);
	}

	@Override
	public VertexConsumer addVertex(float x, float y, float z) {
		this.delegate.addVertex(x, y, z);
		return this;
	}

	@Override
	public VertexConsumer setColor(int red, int green, int blue, int alpha) {
		this.delegate.setColor(applyColor(Colors.argb(Math.max(1, alpha), red, green, blue)));
		return this;
	}

	@Override
	public VertexConsumer setColor(int argb) {
		this.delegate.setColor(applyColor(argb));
		return this;
	}

	@Override
	public VertexConsumer setLineWidth(float width) {
		this.delegate.setLineWidth(width);
		return this;
	}

	@Override
	public VertexConsumer setUv(float u, float v) {
		this.delegate.setUv(u, v);
		return this;
	}

	@Override
	public VertexConsumer setUv1(int u, int v) {
		this.delegate.setUv1(u, v);
		return this;
	}

	@Override
	public VertexConsumer setUv2(int u, int v) {
		this.delegate.setUv2(u, v);
		return this;
	}

	@Override
	public VertexConsumer setNormal(float x, float y, float z) {
		this.delegate.setNormal(x, y, z);
		return this;
	}
}
