package com.nort8985.buildvision.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/**
 * Emits a filled axis aligned box as six quads into a {@code POSITION_COLOR} render type.
 */
public final class BoxRenderer {
	private BoxRenderer() {
	}

	public static void drawFilledBox(VertexConsumer consumer, Matrix4f matrix, float minX, float minY, float minZ,
			float maxX, float maxY, float maxZ, int color) {
		// -Z face
		consumer.addVertex(matrix, minX, minY, minZ).setColor(color);
		consumer.addVertex(matrix, maxX, minY, minZ).setColor(color);
		consumer.addVertex(matrix, maxX, maxY, minZ).setColor(color);
		consumer.addVertex(matrix, minX, maxY, minZ).setColor(color);
		// +Z face
		consumer.addVertex(matrix, maxX, minY, maxZ).setColor(color);
		consumer.addVertex(matrix, minX, minY, maxZ).setColor(color);
		consumer.addVertex(matrix, minX, maxY, maxZ).setColor(color);
		consumer.addVertex(matrix, maxX, maxY, maxZ).setColor(color);
		// -X face
		consumer.addVertex(matrix, minX, minY, maxZ).setColor(color);
		consumer.addVertex(matrix, minX, minY, minZ).setColor(color);
		consumer.addVertex(matrix, minX, maxY, minZ).setColor(color);
		consumer.addVertex(matrix, minX, maxY, maxZ).setColor(color);
		// +X face
		consumer.addVertex(matrix, maxX, minY, minZ).setColor(color);
		consumer.addVertex(matrix, maxX, minY, maxZ).setColor(color);
		consumer.addVertex(matrix, maxX, maxY, maxZ).setColor(color);
		consumer.addVertex(matrix, maxX, maxY, minZ).setColor(color);
		// +Y face
		consumer.addVertex(matrix, minX, maxY, minZ).setColor(color);
		consumer.addVertex(matrix, maxX, maxY, minZ).setColor(color);
		consumer.addVertex(matrix, maxX, maxY, maxZ).setColor(color);
		consumer.addVertex(matrix, minX, maxY, maxZ).setColor(color);
		// -Y face
		consumer.addVertex(matrix, minX, minY, maxZ).setColor(color);
		consumer.addVertex(matrix, maxX, minY, maxZ).setColor(color);
		consumer.addVertex(matrix, maxX, minY, minZ).setColor(color);
		consumer.addVertex(matrix, minX, minY, minZ).setColor(color);
	}

	/**
	 * Emits 12 edge lines ({@code LINE_STRIP} free format: pairs of vertices).
	 */
	public static void drawOutline(VertexConsumer consumer, Matrix4f matrix, float minX, float minY, float minZ,
			float maxX, float maxY, float maxZ, int color) {
		// bottom square
		line(consumer, matrix, minX, minY, minZ, maxX, minY, minZ, color);
		line(consumer, matrix, maxX, minY, minZ, maxX, minY, maxZ, color);
		line(consumer, matrix, maxX, minY, maxZ, minX, minY, maxZ, color);
		line(consumer, matrix, minX, minY, maxZ, minX, minY, minZ, color);
		// top square
		line(consumer, matrix, minX, maxY, minZ, maxX, maxY, minZ, color);
		line(consumer, matrix, maxX, maxY, minZ, maxX, maxY, maxZ, color);
		line(consumer, matrix, maxX, maxY, maxZ, minX, maxY, maxZ, color);
		line(consumer, matrix, minX, maxY, maxZ, minX, maxY, minZ, color);
		// verticals
		line(consumer, matrix, minX, minY, minZ, minX, maxY, minZ, color);
		line(consumer, matrix, maxX, minY, minZ, maxX, maxY, minZ, color);
		line(consumer, matrix, maxX, minY, maxZ, maxX, maxY, maxZ, color);
		line(consumer, matrix, minX, minY, maxZ, minX, maxY, maxZ, color);
	}

	private static void line(VertexConsumer consumer, Matrix4f matrix, float x1, float y1, float z1, float x2, float y2,
			float z2, int color) {
		consumer.addVertex(matrix, x1, y1, z1).setColor(color);
		consumer.addVertex(matrix, x2, y2, z2).setColor(color);
	}
}
