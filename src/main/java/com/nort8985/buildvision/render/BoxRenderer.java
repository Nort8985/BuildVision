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

}
