package com.nort8985.buildvision.placement;

import com.nort8985.buildvision.schematic.Schematic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A schematic plus the position, rotation and mirror that define where it should be built in the world.
 *
 * <p>The placement owns no world data; it only answers the two questions the renderer and the comparator need:
 * "where does local block (x,y,z) go" and "how does its block state look after rotation/mirror".
 *
 * <p>Rotating always keeps the minimum corner at {@link #origin()} so a rotation never makes the build jump away.
 */
public final class SchematicPlacement {
	private final Schematic schematic;
	private BlockPos origin;
	private int rotation;
	private MirrorAxis mirror;

	private BlockState[] transformedPalette;
	private int transformedPaletteStamp = -1;

	public SchematicPlacement(Schematic schematic, BlockPos origin) {
		this.schematic = schematic;
		this.origin = origin;
	}

	public Schematic schematic() {
		return this.schematic;
	}

	public BlockPos origin() {
		return this.origin;
	}

	public int rotation() {
		return this.rotation;
	}

	public MirrorAxis mirror() {
		return this.mirror;
	}

	/** Rotation in degrees, for display purposes. */
	public int rotationDegrees() {
		return this.rotation * 90;
	}

	public Rotation minecraftRotation() {
		return switch (this.rotation & 3) {
			case 1 -> Rotation.CLOCKWISE_90;
			case 2 -> Rotation.CLOCKWISE_180;
			case 3 -> Rotation.COUNTERCLOCKWISE_90;
			default -> Rotation.NONE;
		};
	}

	public void setOrigin(BlockPos origin) {
		this.origin = origin;
	}

	public void moveBy(int dx, int dy, int dz) {
		this.origin = this.origin.offset(dx, dy, dz);
	}

	public void move(Direction direction) {
		this.origin = this.origin.relative(direction);
	}

	/** Rotates the placement by 90 degrees; the bounding box stays anchored at the origin corner. */
	public void rotate(boolean clockwise) {
		this.rotation = (this.rotation + (clockwise ? 1 : 3)) & 3;
		this.transformedPaletteStamp = -1;
	}

	public void setRotation(int quarterTurns) {
		this.rotation = ((quarterTurns % 4) + 4) % 4;
		this.transformedPaletteStamp = -1;
	}

	public void setMirror(MirrorAxis mirror) {
		this.mirror = mirror;
		this.transformedPaletteStamp = -1;
	}

	public void cycleMirror() {
		setMirror(this.mirror == null ? MirrorAxis.X : this.mirror.next());
	}

	public MirrorAxis mirrorOrDefault() {
		return this.mirror == null ? MirrorAxis.NONE : this.mirror;
	}

	/** Size of the transformed bounding box along X. */
	public int sizeX() {
		return TransformMath.sizeX(this.rotation, this.schematic.sizeX(), this.schematic.sizeZ());
	}

	public int sizeZ() {
		return TransformMath.sizeZ(this.rotation, this.schematic.sizeX(), this.schematic.sizeZ());
	}

	public int sizeY() {
		return this.schematic.sizeY();
	}

	public int minX() {
		return this.origin.getX();
	}

	public int minY() {
		return this.origin.getY();
	}

	public int minZ() {
		return this.origin.getZ();
	}

	public int maxX() {
		return this.origin.getX() + sizeX() - 1;
	}

	public int maxY() {
		return this.origin.getY() + sizeY() - 1;
	}

	public int maxZ() {
		return this.origin.getZ() + sizeZ() - 1;
	}

	/** Converts local schematic coordinates into a world position. */
	public BlockPos localToWorld(int x, int y, int z) {
		MirrorAxis axis = mirrorOrDefault();
		int mx = TransformMath.mirrorX(axis, x, this.schematic.sizeX());
		int mz = TransformMath.mirrorZ(axis, z, this.schematic.sizeZ());
		int rx = TransformMath.rotateX(this.rotation, mx, mz, this.schematic.sizeX(), this.schematic.sizeZ());
		int rz = TransformMath.rotateZ(this.rotation, mx, mz, this.schematic.sizeX(), this.schematic.sizeZ());
		return new BlockPos(this.origin.getX() + rx, this.origin.getY() + y, this.origin.getZ() + rz);
	}

	/** Converts a world position into local schematic coordinates, writing into {@code out}. */
	public boolean worldToLocal(int wx, int wy, int wz, BlockPos.MutableBlockPos out) {
		int dx = wx - this.origin.getX();
		int dy = wy - this.origin.getY();
		int dz = wz - this.origin.getZ();
		if (dy < 0 || dy >= this.schematic.sizeY() || dx < 0 || dz < 0 || dx >= sizeX() || dz >= sizeZ()) {
			return false;
		}
		int ux = TransformMath.unrotateX(this.rotation, dx, dz, this.schematic.sizeX(), this.schematic.sizeZ());
		int uz = TransformMath.unrotateZ(this.rotation, dx, dz, this.schematic.sizeX(), this.schematic.sizeZ());
		MirrorAxis axis = mirrorOrDefault();
		int lx = TransformMath.mirrorX(axis, ux, this.schematic.sizeX());
		int lz = TransformMath.mirrorZ(axis, uz, this.schematic.sizeZ());
		if (lx < 0 || lz < 0 || lx >= this.schematic.sizeX() || lz >= this.schematic.sizeZ()) {
			return false;
		}
		out.set(lx, dy, lz);
		return true;
	}

	/** True when the world position is inside the transformed bounding box. */
	public boolean containsWorldPos(int wx, int wy, int wz) {
		return wx >= minX() && wx <= maxX() && wy >= minY() && wy <= maxY() && wz >= minZ() && wz <= maxZ();
	}

	/** Applies rotation and mirror to a block state, using vanilla's own transformation tables. */
	public BlockState transformState(BlockState state) {
		if (state == null) {
			return null;
		}
		Mirror mirrorValue = mirrorOrDefault().minecraftMirror();
		Rotation rotationValue = minecraftRotation();
		if (mirrorValue == Mirror.NONE && rotationValue == Rotation.NONE) {
			return state;
		}
		BlockState transformed = state;
		if (mirrorValue != Mirror.NONE) {
			transformed = transformed.mirror(mirrorValue);
		}
		if (rotationValue != Rotation.NONE) {
			transformed = transformed.rotate(rotationValue);
		}
		// TODO(buildvision): vanilla covers the common properties; modded states fall back to the source state.
		return transformed == null ? state : transformed;
	}

	/**
	 * Palette of transformed states for the current rotation/mirror. Recomputing it once per change keeps the
	 * render loop allocation free.
	 */
	public BlockState[] transformedPalette() {
		Schematic schematic = this.schematic;
		int stamp = this.rotation * 8 + mirrorOrDefault().ordinal();
		if (this.transformedPalette == null || this.transformedPaletteStamp != stamp
				|| this.transformedPalette.length != schematic.paletteSize()) {
			BlockState[] palette = new BlockState[schematic.paletteSize()];
			for (int i = 0; i < palette.length; i++) {
				palette[i] = transformState(schematic.paletteState(i));
			}
			this.transformedPalette = palette;
			this.transformedPaletteStamp = stamp;
		}
		return this.transformedPalette;
	}
}
