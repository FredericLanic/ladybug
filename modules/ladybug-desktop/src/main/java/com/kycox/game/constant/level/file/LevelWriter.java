package com.kycox.game.constant.level.file;

import com.kycox.game.tools.Position;

/**
 * Écrit un {@link LevelFile} au format texte, l'inverse de {@link LevelParser}
 * (étape 7B). Relire le texte écrit redonne le même niveau.
 *
 * <p>Il sert à produire les fichiers {@code levels/level-N.txt} et servira au
 * générateur de niveaux (7F). Il n'écrit {@code megagums} que s'il est non nul.
 */
public final class LevelWriter {
	private LevelWriter() {
	}

	/** Le texte du niveau, prêt à être enregistré dans un fichier {@code .txt}. */
	public static String toText(LevelFile level) {
		var text = new StringBuilder();
		text.append("name: ").append(level.name()).append('\n');
		text.append("start: ").append(position(level.ladybugStart())).append('\n');
		text.append("regen: ").append(position(level.ghostRegen())).append('\n');
		if (level.randomMegaGums() > 0) {
			text.append("megagums: ").append(level.randomMegaGums()).append('\n');
		}
		for (var pair : level.teleports()) {
			text.append("teleport: ").append(position(pair.first())).append(" <-> ").append(position(pair.second()))
			        .append('\n');
		}
		for (var wall : level.slidingWalls()) {
			text.append("slide: ").append(position(wall.first())).append('|').append(position(wall.second()))
			        .append('\n');
		}
		for (var zone : level.hiddenZones()) {
			text.append("hidden: ").append(position(zone.from())).append('-').append(position(zone.to())).append('\n');
		}
		for (var door : level.doors()) {
			text.append("door: ").append(position(door)).append('\n');
		}
		text.append("---\n");
		for (var row : level.rows()) {
			text.append(row).append('\n');
		}
		return text.toString();
	}

	private static String position(Position p) {
		return p.x() + "," + p.y();
	}
}
