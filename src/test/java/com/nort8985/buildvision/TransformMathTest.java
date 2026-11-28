package com.nort8985.buildvision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nort8985.buildvision.placement.MirrorAxis;
import com.nort8985.buildvision.placement.TransformMath;
import org.junit.jupiter.api.Test;

class TransformMathTest {
	@Test
	void rotationIsBijectiveAndInvertible() {
		for (int sizeX = 1; sizeX <= 6; sizeX++) {
			for (int sizeZ = 1; sizeZ <= 6; sizeZ++) {
				for (int rotation = 0; rotation < 4; rotation++) {
					boolean[][] seen = new boolean[TransformMath.sizeX(rotation, sizeX, sizeZ)][TransformMath.sizeZ(rotation, sizeX, sizeZ)];
					for (int x = 0; x < sizeX; x++) {
						for (int z = 0; z < sizeZ; z++) {
							int rx = TransformMath.rotateX(rotation, x, z, sizeX, sizeZ);
							int rz = TransformMath.rotateZ(rotation, x, z, sizeX, sizeZ);
							assertTrue(rx >= 0 && rz >= 0 && rx < seen.length && rz < seen[0].length,
									"rotation left the grid: " + x + "," + z + " -> " + rx + "," + rz);
							seen[rx][rz] = true;
							assertEquals(x, TransformMath.unrotateX(rotation, rx, rz, sizeX, sizeZ), "x round trip");
							assertEquals(z, TransformMath.unrotateZ(rotation, rx, rz, sizeX, sizeZ), "z round trip");
						}
					}
					for (boolean[] column : seen) {
						for (boolean value : column) {
							assertTrue(value, "rotation is not surjective");
						}
					}
				}
			}
		}
	}

	@Test
	void clockwiseRotationMatchesVanillaConvention() {
		// a point at the north west corner moves to the north east corner when rotated 90 degrees clockwise
		assertEquals(2, TransformMath.rotateX(1, 0, 0, 5, 3));
		assertEquals(0, TransformMath.rotateZ(1, 0, 0, 5, 3));
		// and the opposite corner ends up opposite it
		assertEquals(0, TransformMath.rotateX(1, 4, 2, 5, 3));
		assertEquals(4, TransformMath.rotateZ(1, 4, 2, 5, 3));
	}

	@Test
	void mirroringIsItsOwnInverse() {
		assertEquals(2, TransformMath.mirrorX(MirrorAxis.X, 2, 5));
		assertEquals(2, TransformMath.mirrorZ(MirrorAxis.Z, 2, 5));
		assertEquals(3, TransformMath.mirrorX(MirrorAxis.NONE, 3, 5));
	}
}
