package com.nort8985.buildvision.helper;

import java.util.List;

import com.nort8985.buildvision.compare.ProgressStats;
import com.nort8985.buildvision.placement.SchematicPlacement;
import com.nort8985.buildvision.util.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * "What is still missing" report: the remaining materials of the active schematic as chat lines plus a full plain
 * text copy on the clipboard.
 *
 * <p>Both the {@code /buildvision export} command and the button in the material screen use this, so the output is
 * identical no matter where it is triggered.
 */
public final class MaterialReport {
	/** How many material lines are printed into chat; the rest goes to the clipboard only. */
	private static final int CHAT_LINES = 10;

	private MaterialReport() {
	}

	/** Full report as plain text, suitable for a text file or a spreadsheet. */
	public static String plainText(SchematicPlacement placement, ProgressStats stats, List<MaterialEntry> materials) {
		StringBuilder out = new StringBuilder();
		out.append("BuildVision - ").append(placement.schematic().name()).append('\n');
		out.append("size: ").append(Text.size(placement.sizeX(), placement.sizeY(), placement.sizeZ()))
				.append("  blocks: ").append(placement.schematic().blockCount()).append('\n');
		out.append(String.format("progress: %.1f%%  correct: %d  wrong: %d  remaining: %d  unknown: %d%n",
				stats.percent(), stats.correct(), stats.wrong(), stats.remaining(), stats.unknown()));
		int printed = 0;
		for (MaterialEntry entry : materials) {
			if (entry.missing() <= 0) {
				continue;
			}
			out.append(entry.needed()).append("x ").append(entry.displayName().getString())
					.append(" (have ").append(entry.have()).append(", missing ").append(entry.missing()).append(")\n");
			printed++;
		}
		if (printed == 0) {
			out.append("nothing missing\n");
		}
		return out.toString();
	}

	/**
	 * Sends the report to the player and copies the full text to the clipboard.
	 *
	 * @return number of missing material entries, {@code 0} when nothing is left to place
	 */
	public static int send(Player player, SchematicPlacement placement, ProgressStats stats, List<MaterialEntry> materials) {
		String plain = plainText(placement, stats, materials);
		copyToClipboard(plain);

		player.displayClientMessage(Text.colored(
				Text.tr("buildvision.export.title", placement.schematic().name()), net.minecraft.ChatFormatting.AQUA), false);
		player.displayClientMessage(Text.tr("buildvision.export.size", placement.sizeX(), placement.sizeY(),
				placement.sizeZ(), placement.schematic().blockCount()), false);
		player.displayClientMessage(Text.tr("buildvision.export.progress", String.format("%.1f", stats.percent()),
				stats.correct(), stats.wrong(), stats.remaining()), false);

		int printed = 0;
		int totalMissing = 0;
		for (MaterialEntry entry : materials) {
			if (entry.missing() <= 0) {
				continue;
			}
			totalMissing++;
			if (printed < CHAT_LINES) {
				player.displayClientMessage(Text.tr("buildvision.export.line", entry.needed(),
						entry.displayName().copy().withStyle(net.minecraft.ChatFormatting.YELLOW),
						entry.have(), entry.missing()), false);
				printed++;
			}
		}
		if (totalMissing == 0) {
			player.displayClientMessage(Text.tr("buildvision.export.complete"), false);
		} else if (totalMissing > printed) {
			player.displayClientMessage(Text.tr("buildvision.export.more", totalMissing - printed), false);
		}
		player.displayClientMessage(Text.colored(Text.tr("buildvision.export.clipboard"),
				net.minecraft.ChatFormatting.DARK_GRAY), false);
		return totalMissing;
	}

	private static void copyToClipboard(String text) {
		try {
			Minecraft.getInstance().keyboardHandler.setClipboard(text);
		} catch (RuntimeException exception) {
			// a clipboard that is unavailable (remote session, permission) must not break the export
		}
	}

	/** Convenience overload used by GUIs that already have a component but no stats. */
	public static Component summary(ProgressStats stats) {
		return Text.tr("buildvision.export.progress", String.format("%.1f", stats.percent()), stats.correct(),
				stats.wrong(), stats.remaining());
	}
}
