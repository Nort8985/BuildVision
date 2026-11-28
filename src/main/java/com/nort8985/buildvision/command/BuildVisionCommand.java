package com.nort8985.buildvision.command;

import java.nio.file.Path;
import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.nort8985.buildvision.BuildVisionClient;
import com.nort8985.buildvision.helper.MaterialReport;
import com.nort8985.buildvision.placement.MirrorAxis;
import com.nort8985.buildvision.placement.SchematicPlacement;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Client side {@code /buildvision} command. It only ever runs on the client, so it works on servers where the mod
 * is not installed and cannot change anything in the world.
 */
public final class BuildVisionCommand {
	private BuildVisionCommand() {
	}

	public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher, CommandBuildContext context) {
		dispatcher.register(ClientCommandManager.literal("buildvision")
				.then(ClientCommandManager.literal("load")
						.then(ClientCommandManager.argument("path", StringArgumentType.greedyString())
								.executes(ctx -> load(ctx.getSource(), StringArgumentType.getString(ctx, "path")))))
				.then(ClientCommandManager.literal("list").executes(ctx -> list(ctx.getSource())))
				.then(ClientCommandManager.literal("export").executes(ctx -> export(ctx.getSource())))
				.then(ClientCommandManager.literal("toggle").executes(ctx -> toggle(ctx.getSource())))
				.then(ClientCommandManager.literal("rotate")
						.then(ClientCommandManager.argument("degrees", IntegerArgumentType.integer())
								.executes(ctx -> rotate(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "degrees")))))
				.then(ClientCommandManager.literal("mirror")
						.executes(ctx -> mirror(ctx.getSource(), MirrorAxis.X))
						.then(ClientCommandManager.literal("x").executes(ctx -> mirror(ctx.getSource(), MirrorAxis.X)))
						.then(ClientCommandManager.literal("z").executes(ctx -> mirror(ctx.getSource(), MirrorAxis.Z)))
						.then(ClientCommandManager.literal("none").executes(ctx -> mirror(ctx.getSource(), MirrorAxis.NONE))))
				.then(ClientCommandManager.literal("move")
						.then(ClientCommandManager.argument("dx", IntegerArgumentType.integer())
								.then(ClientCommandManager.argument("dy", IntegerArgumentType.integer())
										.then(ClientCommandManager.argument("dz", IntegerArgumentType.integer())
												.executes(ctx -> move(ctx.getSource(),
														IntegerArgumentType.getInteger(ctx, "dx"),
														IntegerArgumentType.getInteger(ctx, "dy"),
														IntegerArgumentType.getInteger(ctx, "dz"))))))));
	}

	/** Prints what is still missing and copies the full list to the clipboard. */
	private static int export(FabricClientCommandSource source) {
		BuildVisionClient client = BuildVisionClient.get();
		SchematicPlacement placement = client.placementManager().placement();
		if (placement == null) {
			source.sendError(Component.translatable("buildvision.export.nothing"));
			return 0;
		}
		Player player = source.getPlayer();
		if (player == null) {
			return 0;
		}
		MaterialReport.send(player, placement, client.progressTracker().stats(),
				client.buildHelper().materials(player));
		return 1;
	}

	private static int load(FabricClientCommandSource source, String rawPath) {
		BuildVisionClient client = BuildVisionClient.get();
		Path path = Path.of(rawPath);
		if (!path.isAbsolute()) {
			path = client.schematicFolder().resolve(rawPath);
		}
		client.schematicManager().loadAsync(path);
		source.sendFeedback(Component.translatable("buildvision.message.loading", path.toString()));
		return 1;
	}

	private static int list(FabricClientCommandSource source) {
		BuildVisionClient client = BuildVisionClient.get();
		List<com.nort8985.buildvision.schematic.Schematic> schematics = client.schematicManager().all();
		if (schematics.isEmpty()) {
			source.sendFeedback(Component.translatable("buildvision.message.no_schematics"));
			return 0;
		}
		for (com.nort8985.buildvision.schematic.Schematic schematic : schematics) {
			String mark = schematic == client.schematicManager().active() ? " *" : "";
			source.sendFeedback(Component.literal(schematic.name() + " (" + schematic.sizeX() + "x" + schematic.sizeY()
					+ "x" + schematic.sizeZ() + ", " + schematic.blockCount() + ")" + mark));
		}
		return 1;
	}

	private static int toggle(FabricClientCommandSource source) {
		BuildVisionClient client = BuildVisionClient.get();
		client.configManager().config().renderEnabled = !client.configManager().config().renderEnabled;
		client.configManager().save();
		source.sendFeedback(Component.translatable("buildvision.message.render_toggled",
				String.valueOf(client.configManager().config().renderEnabled)));
		return 1;
	}

	private static int rotate(FabricClientCommandSource source, int degrees) {
		BuildVisionClient client = BuildVisionClient.get();
		if (client.placementManager().placement() == null) {
			source.sendError(Component.translatable("buildvision.message.no_placement"));
			return 0;
		}
		int turns = Math.round(degrees / 90.0F);
		client.placementManager().placement().setRotation(turns);
		client.onPlacementChanged();
		source.sendFeedback(Component.translatable("buildvision.message.rotated", turns * 90));
		return 1;
	}

	private static int mirror(FabricClientCommandSource source, MirrorAxis axis) {
		BuildVisionClient client = BuildVisionClient.get();
		if (client.placementManager().placement() == null) {
			source.sendError(Component.translatable("buildvision.message.no_placement"));
			return 0;
		}
		client.placementManager().setMirror(axis);
		source.sendFeedback(Component.translatable("buildvision.message.mirrored", axis.displayName()));
		return 1;
	}

	private static int move(FabricClientCommandSource source, int dx, int dy, int dz) {
		BuildVisionClient client = BuildVisionClient.get();
		if (client.placementManager().placement() == null) {
			source.sendError(Component.translatable("buildvision.message.no_placement"));
			return 0;
		}
		client.placementManager().moveBy(dx, dy, dz);
		source.sendFeedback(Component.translatable("buildvision.message.moved", dx, dy, dz));
		return 1;
	}
}
