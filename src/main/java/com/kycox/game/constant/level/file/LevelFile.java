package com.kycox.game.constant.level.file;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.kycox.game.tools.Position;

/**
 * Le contenu d'un niveau lu dans un fichier texte (étape 7.1, voir le format
 * dans {@code doc/} et le plan {@code 11-etape-07.md}).
 *
 * <p>C'est un simple conteneur, <b>sans règle de jeu</b> : il sait dire la taille
 * de la grille et ce qu'il y a dans une case, mais ne vérifie pas que le niveau
 * est jouable (c'est le travail de {@code LevelValidator}). Seules deux règles
 * sont imposées ici, parce que sans elles la taille n'aurait pas de sens : la
 * grille n'est pas vide et toutes ses lignes ont la même longueur.
 *
 * <p>Caractères de la grille : {@code #} mur, {@code .} gomme, {@code o}
 * méga-gomme, espace case vide (accessible, sans gomme).
 *
 * @param name         nom du niveau, pour les messages d'erreur
 * @param rows         la grille, une chaîne par ligne (de haut en bas)
 * @param ladybugStart case de départ de Ladybug
 * @param ghostRegen   case de régénération des fantômes
 * @param teleports    paires de téléporteurs (écrites une seule fois)
 * @param slidingWalls murs glissants, par arête entre deux cases
 * @param hiddenZones  zones cachées (couloirs)
 * @param doors        portes (étape 7 bis.1) : cases écrites {@code #} dans la grille,
 *                     fermées au départ, qui s'ouvrent quand un personnage à pouvoir approche
 * @param randomMegaGums nombre de méga-gommes tirées au hasard à chaque partie, en plus
 *                     de celles écrites {@code o} dans la grille (0 si la clé
 *                     {@code megagums} est absente)
 */
public record LevelFile(String name, List<String> rows, Position ladybugStart, Position ghostRegen,
        List<TeleportPair> teleports, List<SlidingWall> slidingWalls, List<HiddenZone> hiddenZones,
        List<Position> doors, int randomMegaGums) {
	public static final char WALL = '#';
	public static final char GUM = '.';
	public static final char MEGA_GUM = 'o';
	public static final char EMPTY = ' ';

	public LevelFile {
		rows = List.copyOf(rows);
		teleports = List.copyOf(teleports);
		slidingWalls = List.copyOf(slidingWalls);
		hiddenZones = List.copyOf(hiddenZones);
		doors = List.copyOf(doors);
		if (randomMegaGums < 0) {
			throw new IllegalArgumentException("Le niveau " + name + " ne peut pas avoir " + randomMegaGums
			        + " méga-gommes au hasard");
		}
		if (rows.isEmpty()) {
			throw new IllegalArgumentException("Le niveau " + name + " n'a pas de grille");
		}
		var width = rows.get(0).length();
		for (var y = 0; y < rows.size(); y++) {
			if (rows.get(y).length() != width) {
				throw new IllegalArgumentException("Niveau " + name + " : la ligne " + (y + 1) + " fait "
				        + rows.get(y).length() + " caractères au lieu de " + width);
			}
		}
	}

	/** Nombre de colonnes de la grille. */
	public int width() {
		return rows.get(0).length();
	}

	/** Nombre de lignes de la grille. */
	public int height() {
		return rows.size();
	}

	/** Vrai si la position est dans la grille. */
	public boolean isInside(Position p) {
		return p.x() >= 0 && p.x() < width() && p.y() >= 0 && p.y() < height();
	}

	/** Le caractère de la grille à cette position (la position doit être dans la grille). */
	public char cellAt(Position p) {
		return rows.get(p.y()).charAt(p.x());
	}

	/** Vrai si la case est un mur. */
	public boolean isWall(Position p) {
		return cellAt(p) == WALL;
	}

	/** Les positions des méga-gommes, de haut en bas puis de gauche à droite. */
	public List<Position> megaGums() {
		var result = new ArrayList<Position>();
		for (var y = 0; y < height(); y++) {
			for (var x = 0; x < width(); x++) {
				if (rows.get(y).charAt(x) == MEGA_GUM) {
					result.add(new Position(x, y));
				}
			}
		}
		return result;
	}

	/** Nombre total de méga-gommes d'une partie : celles de la grille plus celles tirées au hasard. */
	public int totalMegaGums() {
		return megaGums().size() + randomMegaGums;
	}

	/**
	 * Les téléportations dans <b>les deux sens</b> : chaque paire donne deux
	 * entrées, ce qui est la forme attendue par le jeu.
	 */
	public Map<Position, Position> teleportMap() {
		var result = new HashMap<Position, Position>();
		for (var pair : teleports) {
			result.put(pair.first(), pair.second());
			result.put(pair.second(), pair.first());
		}
		return result;
	}
}
