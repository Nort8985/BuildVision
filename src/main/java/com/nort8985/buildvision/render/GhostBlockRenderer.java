package com.nort8985.buildvision.render;

import java.util.Arrays;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nort8985.buildvision.config.BuildVisionConfig;
import com.nort8985.buildvision.config.ConfigManager;
import com.nort8985.buildvision.compare.BuildProgressTracker;
import com.nort8985.buildvision.placement.MirrorAxis;
import com.nort8985.buildvision.placement.PlacementManager;
import com.nort8985.buildvision.placement.SchematicPlacement;
import com.nort8985.buildvision.placement.TransformMath;
import com.nort8985.buildvision.schematic.BlockStatus;
import com.nort8985.buildvision.schematic.Schematic;
import com.nort8985.buildvision.util.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3fc;

/**
 * Draws the ghost blocks of the active placement.
 *
 * <p>Performance rules that this class follows:
 * <ul>
 *     <li>Models are never rebuilt: {@link BlockRenderDispatcher#renderSingleBlock} re-uses the baked vanilla
 *     models, and the transformed palette is cached per rotation/mirror.</li>
 *     <li>Iteration uses {@link BlockIndex}, so only sections that actually contain blocks are visited and only
 *     real blocks (never air) are considered.</li>
 *     <li>Sections behind the camera or outside the configured distance are rejected with a single vector test.</li>
 *     <li>A hard per frame budget guarantees a stable frame time even for gigantic schematics.</li>
 *     <li>Nothing is allocated per block: one pose push/pop pair, primitives only, no BlockPos objects.</li>
 * </ul>
 */
public final class GhostBlockRenderer {
	private static final int FULL_BRIGHT = 0xF000F0;

	private final ConfigManager configManager;
	private final PlacementManager placementManager;
	private final BuildProgressTracker tracker;
	private final RenderFilter filter;
	private final GhostBufferSource ghostBuffers = new GhostBufferSource();

	private BlockIndex index;
	private Schematic indexedSchematic;
	private int lastRenderedCount;
	/** reused scratch buffer holding (quantised distance << 32 | section) so near sections are drawn first */
	private long[] sectionOrder = new long[0];

	public GhostBlockRenderer(ConfigManager configManager, PlacementManager placementManager, BuildProgressTracker tracker,
			RenderFilter filter) {
		this.configManager = configManager;
		this.placementManager = placementManager;
		this.tracker = tracker;
		this.filter = filter;
	}

	public int lastRenderedCount() {
		return this.lastRenderedCount;
	}

	public void invalidateIndex() {
		this.index = null;
		this.indexedSchematic = null;
	}

	public void render(WorldRenderContext context) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		BuildVisionConfig config = this.configManager.config();
		SchematicPlacement placement = this.placementManager.placement();

		if (level == null || placement == null || !config.renderEnabled) {
			this.lastRenderedCount = 0;
			return;
		}
		Schematic schematic = placement.schematic();
		if (this.index == null || this.indexedSchematic != schematic) {
			this.index = BlockIndex.build(schematic);
			this.indexedSchematic = schematic;
		}
		if (this.index.blockCount() == 0) {
			this.lastRenderedCount = 0;
			return;
		}

		Camera camera = minecraft.gameRenderer.getMainCamera();
		Vec3 cameraPos = camera.position();
		Vector3fc forward = camera.forwardVector();
		double maxDistance = config.renderDistance;
		double maxDistanceSq = maxDistance * maxDistance;
		double sectionRadius = maxDistance + 14.0D;
		double sectionRadiusSq = sectionRadius * sectionRadius;

		PoseStack matrices = context.matrices();
		MultiBufferSource consumers = context.consumers();
		BlockRenderDispatcher dispatcher = minecraft.getBlockRenderer();
		BlockState[] palette = placement.transformedPalette();
		short[] raw = schematic.rawBlocks();
		int sizeX = schematic.sizeX();
		int sizeZ = schematic.sizeZ();
		int plane = sizeX * sizeZ;
		int originX = placement.minX();
		int originY = placement.minY();
		int originZ = placement.minZ();
		int rotation = placement.rotation();
		MirrorAxis mirror = placement.mirrorOrDefault();

		RenderMode mode = config.renderMode;
		boolean hideCorrect = config.hideCorrectBlocks;
		int budget = config.maxBlocksPerFrame;
		int rendered = 0;

		VertexConsumer boxConsumer = mode == RenderMode.BOX ? consumers.getBuffer(RenderTypes.debugFilledBox()) : null;

		matrices.pushPose();
		matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
		float tintStrength = mode == RenderMode.TINTED ? config.tintStrength : 0.0F;
		this.ghostBuffers.begin(consumers, config.colorMissing, tintStrength, config.ghostAlpha);

		int sectionCount = this.index.sectionCount();
		if (this.sectionOrder.length < sectionCount) {
			this.sectionOrder = new long[sectionCount];
		}
		int ordered = 0;
		for (int section = 0; section < sectionCount; section++) {
			long key = this.index.sectionKey(section);
			double dx = sectionWorldX(key, placement, sizeX, sizeZ) - cameraPos.x;
			double dy = sectionWorldY(key, placement) - cameraPos.y;
			double dz = sectionWorldZ(key, placement, sizeX, sizeZ) - cameraPos.z;
			if (dx * dx + dy * dy + dz * dz > sectionRadiusSq) {
				continue;
			}
			// nearest sections first, so the frame budget postpones the far ones instead of the near ones
			this.sectionOrder[ordered++] = ((long) (Math.sqrt(dx * dx + dy * dy + dz * dz) * 8.0D) << 32) | section;
		}
		Arrays.sort(this.sectionOrder, 0, ordered);

		for (int order = 0; order < ordered; order++) {
			int section = (int) (this.sectionOrder[order] & 0xFFFFFFFFL);
			long key = this.index.sectionKey(section);
			double dx = sectionWorldX(key, placement, sizeX, sizeZ) - cameraPos.x;
			double dy = sectionWorldY(key, placement) - cameraPos.y;
			double dz = sectionWorldZ(key, placement, sizeX, sizeZ) - cameraPos.z;

			// cheap back face rejection: whole sections behind the camera cannot be visible. The margin keeps
			// blocks that are just behind the view plane but still project into the frustum at the screen edge.
			if (dx * forward.x() + dy * forward.y() + dz * forward.z() < -3.0D) {
				continue;
			}

			int start = this.index.sectionStart(section);
			int end = this.index.sectionEnd(section);
			for (int i = start; i < end; i++) {
				int cell = this.index.cell(i);
				short paletteIndex = raw[cell];
				if (paletteIndex < 0) {
					continue;
				}
				BlockState state = paletteIndex < palette.length ? palette[paletteIndex] : null;
				if (state == null) {
					continue;
				}
				BlockStatus status = this.tracker.statusAtIndex(cell);
				if (hideCorrect && status == BlockStatus.CORRECT) {
					continue;
				}
				if (!this.filter.isStatusVisible(status) || !this.filter.isBlockVisible(state.getBlock())) {
					continue;
				}

				int y = cell / plane;
				int rest = cell - y * plane;
				int z = rest / sizeX;
				int x = rest - z * sizeX;

				int localMirrorX = TransformMath.mirrorX(mirror, x, sizeX);
				int localMirrorZ = TransformMath.mirrorZ(mirror, z, sizeZ);
				int blockX = originX + TransformMath.rotateX(rotation, localMirrorX, localMirrorZ, sizeX, sizeZ);
				int blockY = originY + y;
				int blockZ = originZ + TransformMath.rotateZ(rotation, localMirrorX, localMirrorZ, sizeX, sizeZ);

				double bx = blockX + 0.5D - cameraPos.x;
				double by = blockY + 0.5D - cameraPos.y;
				double bz = blockZ + 0.5D - cameraPos.z;
				if (bx * bx + by * by + bz * bz > maxDistanceSq) {
					continue;
				}

				int color = config.colorFor(status);
				if (mode == RenderMode.BOX) {
					float offsetX = (float) (blockX - cameraPos.x);
					float offsetY = (float) (blockY - cameraPos.y);
					float offsetZ = (float) (blockZ - cameraPos.z);
					Matrix4f matrix = matrices.last().pose();
					BoxRenderer.drawFilledBox(boxConsumer, matrix, offsetX, offsetY, offsetZ,
							offsetX + 1.0F, offsetY + 1.0F, offsetZ + 1.0F, Colors.withAlpha(color, config.ghostAlpha));
				} else {
					this.ghostBuffers.setTint(color);
					matrices.pushPose();
					matrices.translate(blockX, blockY, blockZ);
					dispatcher.renderSingleBlock(state, matrices, this.ghostBuffers, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
					matrices.popPose();
				}

				if (++rendered >= budget) {
					matrices.popPose();
					this.ghostBuffers.end();
					this.lastRenderedCount = rendered;
					return;
				}
			}
		}

		matrices.popPose();
		this.ghostBuffers.end();
		this.lastRenderedCount = rendered;
	}

	private static double sectionWorldX(long key, SchematicPlacement placement, int sizeX, int sizeZ) {
		return placement.minX() + TransformMath.rotateX(placement.rotation(),
				TransformMath.mirrorX(placement.mirrorOrDefault(), (int) BlockIndex.sectionCenterX(key), sizeX),
				TransformMath.mirrorZ(placement.mirrorOrDefault(), (int) BlockIndex.sectionCenterZ(key), sizeZ), sizeX, sizeZ) + 0.5D;
	}

	private static double sectionWorldY(long key, SchematicPlacement placement) {
		return placement.minY() + BlockIndex.sectionCenterY(key);
	}

	private static double sectionWorldZ(long key, SchematicPlacement placement, int sizeX, int sizeZ) {
		return placement.minZ() + TransformMath.rotateZ(placement.rotation(),
				TransformMath.mirrorX(placement.mirrorOrDefault(), (int) BlockIndex.sectionCenterX(key), sizeX),
				TransformMath.mirrorZ(placement.mirrorOrDefault(), (int) BlockIndex.sectionCenterZ(key), sizeZ), sizeX, sizeZ) + 0.5D;
	}
}
