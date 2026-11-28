package com.nort8985.buildvision._probe;

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Temporary compile-probe used to confirm exact 1.21.11 API shapes. Deleted once verified. */
public final class ApiProbe implements VertexConsumer {
	private ApiProbe() {
	}

	static void probeRenderTypes() {
		RenderType a = RenderTypes.translucent();
		RenderType b = RenderTypes.solid();
		RenderType c = RenderTypes.cutout();
		RenderType d = RenderTypes.debugFilledBox();
		RenderType e = RenderTypes.lines();
	}

	static void probeBufferSource(MultiBufferSource source, RenderType type) {
		VertexConsumer consumer = source.getBuffer(type);
		consumer.addVertex(0.0F, 0.0F, 0.0F);
		consumer.setColor(255, 255, 255, 255);
		consumer.setUv(0.0F, 0.0F);
		consumer.setUv1(0, 0);
		consumer.setUv2(0, 0);
		consumer.setNormal(0.0F, 1.0F, 0.0F);
	}

	static void probeBlockRenderer(BlockState state) {
		Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
				state, new com.mojang.blaze3d.vertex.PoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
				0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
	}

	static void probeNbt(Path path) throws Exception {
		CompoundTag tag = NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
		CompoundTag tag2 = NbtIo.readCompressed(path, NbtAccounter.create(0x10000000L));
		CompoundTag alt = NbtIo.read(path);
		int i = tag.getInt("a").orElse(0);
		int i2 = tag.getIntOr("a", 0);
		byte b = tag.getByte("a").orElse((byte) 0);
		byte b2 = tag.getByteOr("a", (byte) 0);
		short s = tag.getShort("a").orElse((short) 0);
		long l = tag.getLongOr("a", 0L);
		long l2 = tag.getLong("a").orElse(0L);
		String str = tag.getString("a").orElse("");
		String str2 = tag.getStringOr("a", "");
		boolean has = tag.contains("a");
		boolean has2 = tag.contains("a", Tag.TAG_COMPOUND);
		byte[] bytes = tag.getByteArray("a").orElse(new byte[0]);
		int[] ints = tag.getIntArray("a").orElse(new int[0]);
		long[] longs = tag.getLongArray("a").orElse(new long[0]);
		ListTag list = tag.getList("a").orElse(new ListTag());
		ListTag list2 = tag.getListOrEmpty("a");
		CompoundTag child = tag.getCompound("a").orElse(new CompoundTag());
		CompoundTag child2 = tag.getCompoundOrEmpty("a");
		Set<String> keys = tag.keySet();
		Map<String, Tag> map = tag.entrySet();
	}

	static void probeBlocks(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		Block block = state.getBlock();
		Collection<Property<?>> props = state.getProperties();
		for (Property<?> p : props) {
			String name = p.getName();
			Optional<?> v = p.getValue(name);
		}
		boolean loaded = level.hasChunkAt(pos);
		Registry<Block> reg = BuiltInRegistries.BLOCK;
		Block got = reg.getValue(Identifier.parse("minecraft:stone"));
		Optional<Block> opt = reg.getOptional(Identifier.tryParse("minecraft:stone"));
		Identifier id = BuiltInRegistries.BLOCK.getKey(block);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("buildvision", "overlay"), (gfx, tick) -> {
		});
		Path configDir = FabricLoader.getInstance().getConfigDir();
	}
}
