package com.nort8985.buildvision.placement;

/**
 * Pure integer geometry for rotating and mirroring a block grid. Kept free of Minecraft types so the maths can be
 * reasoned about (and tested) separately from the placement object.
 *
 * <p>Coordinates are local, zero based and use Minecraft's layout: X grows east, Y up, Z south.
 * A rotation is applied clockwise when looking down from above, mirroring happens first.
 */
public final class TransformMath {
	private TransformMath() {
	}

	/** Size of the transformed grid along X for the given source sizes. */
	public static int sizeX(int rotation, int sizeX, int sizeZ) {
		return rotation % 2 == 0 ? sizeX : sizeZ;
	}

	/** Size of the transformed grid along Z for the given source sizes. */
	public static int sizeZ(int rotation, int sizeX, int sizeZ) {
		return rotation % 2 == 0 ? sizeZ : sizeX;
	}

	/** Mirrors a local X coordinate. */
	public static int mirrorX(MirrorAxis mirror, int x, int sizeX) {
		return mirror == MirrorAxis.X ? sizeX - 1 - x : x;
	}

	/** Mirrors a local Z coordinate. */
	public static int mirrorZ(MirrorAxis mirror, int z, int sizeZ) {
		return mirror == MirrorAxis.Z ? sizeZ - 1 - z : z;
	}

	/** Applies a clockwise rotation to already mirrored coordinates. */
	public static int rotateX(int rotation, int x, int z, int sizeX, int sizeZ) {
		int mx = sizeX(rotation, sizeX, sizeZ);
		return switch (rotation & 3) {
			case 1 -> sizeZ - 1 - z;
			case 2 -> mx - 1 - x;
			case 3 -> z;
			default -> x;
		};
	}

	/** Applies a clockwise rotation to already mirrored coordinates. */
	public static int rotateZ(int rotation, int x, int z, int sizeX, int sizeZ) {
		int mz = sizeZ(rotation, sizeX, sizeZ);
		return switch (rotation & 3) {
			case 1 -> x;
			case 2 -> mz - 1 - z;
			case 3 -> sizeX - 1 - x;
			default -> z;
		};
	}

	/** Inverse of {@link #rotateX}: maps transformed coordinates back to un-mirrored source coordinates. */
	public static int unrotateX(int rotation, int x, int z, int sizeX, int sizeZ) {
		return switch (rotation & 3) {
			case 1 -> z;
			case 2 -> sizeX - 1 - x;
			case 3 -> sizeX - 1 - z;
			default -> x;
		};
	}

	/** Inverse of {@link #rotateZ}. */
	public static int unrotateZ(int rotation, int x, int z, int sizeX, int sizeZ) {
		return switch (rotation & 3) {
			case 1 -> sizeZ - 1 - x;
			case 2 -> sizeZ - 1 - z;
			case 3 -> x;
			default -> z;
		};
	}
}
