package com.kycox.game.constant.level.file;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.kycox.game.tools.Position;

/**
 * Vérifie qu'un niveau est <b>jouable</b> (étape 7.3). Il sert aux niveaux
 * écrits à la main comme, plus tard, à ceux du générateur (7F).
 *
 * <p>Il ne s'arrête pas à la première erreur : il renvoie la liste de toutes,
 * en français, pour qu'on les corrige d'un coup. Une liste vide veut dire que le
 * niveau est bon.
 *
 * <p>Règles contrôlées :
 * <ul>
 * <li><b>départs</b> : Ladybug et la régénération des fantômes sont dans la
 * grille, sur une case qui n'est pas un mur, et hors zone cachée ;</li>
 * <li><b>téléportations</b> : chaque extrémité est au bord de la grille, sur une
 * case libre, hors zone cachée, et n'est utilisée qu'une fois ;</li>
 * <li><b>zones cachées</b> : ce sont des couloirs (une case de large), sans
 * mur à l'intérieur ;</li>
 * <li><b>murs glissants</b> : ils séparent deux cases libres, dont l'une au
 * moins est dans une zone cachée ;</li>
 * <li><b>gommes</b> : il y en a au moins une hors zone cachée, et toutes
 * celles-là sont atteignables depuis le départ <b>murs glissants fermés</b>,
 * donc un mur glissant n'est jamais obligatoire pour finir le niveau (les
 * gommes cachées sont un bonus) ;</li>
 * <li><b>méga-gommes au hasard</b> : il y a assez de cases à gomme simple, hors
 * zone cachée, pour les placer ;</li>
 * <li><b>fantômes</b> : ils rejoignent Ladybug depuis leur point de
 * régénération, murs fermés ;</li>
 * <li><b>cachettes</b> : aucune case cachée n'est atteignable murs fermés (sinon
 * elle n'est pas cachée), et toutes le sont murs ouverts (sinon la zone ne sert
 * à rien).</li>
 * </ul>
 */
public final class LevelValidator {
	private static final int[][] DIRECTIONS = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

	private final LevelFile level;
	private final List<String> errors = new ArrayList<>();
	private final Set<Position> hiddenCells = new HashSet<>();
	/** Cases des zones fermées derrière une porte (7 bis.1) : leurs gommes sont un bonus, comme celles des zones cachées. */
	private final Set<Position> doorZoneCells = new HashSet<>();

	private LevelValidator(LevelFile level) {
		this.level = level;
	}

	/**
	 * Contrôle un niveau.
	 *
	 * @return la liste des erreurs, vide si le niveau est jouable
	 */
	public static List<String> validate(LevelFile level) {
		var validator = new LevelValidator(level);
		validator.run();
		return List.copyOf(validator.errors);
	}

	private void run() {
		checkHiddenZones();
		var startOk = checkSpawn("départ de Ladybug", level.ladybugStart());
		var regenOk = checkSpawn("régénération des fantômes", level.ghostRegen());
		checkTeleports();
		checkSlidingWalls();
		checkDoors();
		if (startOk) {
			checkReachability(regenOk);
		}
	}

	private void error(String message) {
		errors.add("Niveau " + level.name() + " : " + message);
	}

	private boolean isFree(Position p) {
		return level.isInside(p) && !level.isWall(p);
	}

	private void checkHiddenZones() {
		for (var zone : level.hiddenZones()) {
			if (!level.isInside(zone.from()) || !level.isInside(zone.to())) {
				error("la zone cachée " + zone.from() + " à " + zone.to() + " sort de la grille");
				continue;
			}
			if (zone.from().x() != zone.to().x() && zone.from().y() != zone.to().y()) {
				error("la zone cachée " + zone.from() + " à " + zone.to() + " n'est pas un couloir (une case de large)");
			}
			for (var y = zone.from().y(); y <= zone.to().y(); y++) {
				for (var x = zone.from().x(); x <= zone.to().x(); x++) {
					var cell = new Position(x, y);
					if (level.isWall(cell)) {
						error("la zone cachée " + zone.from() + " à " + zone.to() + " contient un mur en " + cell);
					} else {
						hiddenCells.add(cell);
					}
				}
			}
		}
	}

	private boolean checkSpawn(String label, Position p) {
		if (!isFree(p)) {
			error(label + " " + p + " n'est pas sur une case libre de la grille (mur ou hors grille)");
			return false;
		}
		if (hiddenCells.contains(p)) {
			error(label + " " + p + " est dans une zone cachée");
			return false;
		}
		return true;
	}

	private void checkTeleports() {
		Set<Position> used = new HashSet<>();
		for (var pair : level.teleports()) {
			if (pair.first().equals(pair.second())) {
				error("le téléporteur " + pair.first() + " est relié à lui-même");
			}
			for (var end : List.of(pair.first(), pair.second())) {
				checkTeleportEnd(end);
				if (!used.add(end)) {
					error("le téléporteur " + end + " est déjà utilisé par une autre paire");
				}
			}
		}
	}

	private void checkTeleportEnd(Position end) {
		if (!isFree(end)) {
			error("le téléporteur " + end + " n'est pas sur une case libre de la grille (mur ou hors grille)");
			return;
		}
		var onEdge = end.x() == 0 || end.y() == 0 || end.x() == level.width() - 1 || end.y() == level.height() - 1;
		if (!onEdge) {
			error("le téléporteur " + end + " n'est pas au bord de la grille");
		}
		if (hiddenCells.contains(end)) {
			error("le téléporteur " + end + " est dans une zone cachée");
		}
	}

	/**
	 * Une porte est un mur de la grille (fermée au départ), unique, qui sépare deux
	 * cases libres : un raccourci secret dans un mur, ou l'entrée d'une zone fermée.
	 * Une zone fermée derrière une porte (coupée de la zone du départ par des murs)
	 * doit être un labyrinthe : des couloirs d'une case de large, sans carré de 2×2
	 * cases libres.
	 */
	private void checkDoors() {
		Set<Position> seen = new HashSet<>();
		var main = isFree(level.ladybugStart()) ? freeArea(level.ladybugStart()) : Set.<Position>of();
		for (var door : level.doors()) {
			if (!level.isInside(door)) {
				error("la porte " + door + " est hors de la grille");
			} else if (!level.isWall(door)) {
				error("la porte " + door + " doit être écrite # dans la grille (elle est fermée au départ)");
			} else if (!seen.add(door)) {
				error("la porte " + door + " est donnée deux fois");
			} else if (!connectsTwoFreeCells(door)) {
				error("la porte " + door + " ne sépare pas deux cases libres (elle ne relie rien)");
			} else {
				checkZonesBehind(door, main);
			}
		}
	}

	private void checkZonesBehind(Position door, Set<Position> main) {
		for (var d : DIRECTIONS) {
			var side = door.translate(d[0], d[1]);
			if (isFree(side) && !main.contains(side)) {
				var zone = freeArea(side);
				if (doorZoneCells.addAll(zone)) {
					checkLabyrinth(zone, door);
				}
			}
		}
	}

	/** Une zone fermée n'est un labyrinthe que sans carré de 2×2 cases libres. */
	private void checkLabyrinth(Set<Position> zone, Position door) {
		for (var cell : zone) {
			if (zone.contains(cell.translate(1, 0)) && zone.contains(cell.translate(0, 1))
			        && zone.contains(cell.translate(1, 1))) {
				error("la zone derrière la porte " + door + " n'est pas un labyrinthe : carré de 4 cases libres en "
				        + cell + " (des couloirs d'une case de large, entourés de cases pleines)");
				return;
			}
		}
	}

	/** Les cases libres reliées à {@code from} par les quatre directions, sans téléportation. */
	private Set<Position> freeArea(Position from) {
		Set<Position> area = new HashSet<>();
		var queue = new ArrayDeque<Position>();
		area.add(from);
		queue.add(from);
		while (!queue.isEmpty()) {
			var current = queue.poll();
			for (var d : DIRECTIONS) {
				var next = current.translate(d[0], d[1]);
				if (isFree(next) && area.add(next)) {
					queue.add(next);
				}
			}
		}
		return area;
	}

	private boolean connectsTwoFreeCells(Position door) {
		var horizontal = isFree(new Position(door.x() - 1, door.y())) && isFree(new Position(door.x() + 1, door.y()));
		var vertical = isFree(new Position(door.x(), door.y() - 1)) && isFree(new Position(door.x(), door.y() + 1));
		return horizontal || vertical;
	}

	private void checkSlidingWalls() {
		for (var wall : level.slidingWalls()) {
			var a = wall.first();
			var b = wall.second();
			if (!isFree(a) || !isFree(b)) {
				error("le mur glissant " + a + "|" + b + " doit séparer deux cases libres, pas un mur ni hors de la grille");
			} else if (!hiddenCells.contains(a) && !hiddenCells.contains(b)) {
				error("le mur glissant " + a + "|" + b + " ne touche aucune zone cachée");
			}
		}
	}

	private void checkReachability(boolean regenOk) {
		var closed = reachable(level.ladybugStart(), false);
		if (regenOk && !closed.contains(level.ghostRegen())) {
			error("les fantômes ne peuvent pas rejoindre Ladybug depuis leur point de régénération "
			        + level.ghostRegen() + " (murs glissants fermés)");
		}
		var visibleGums = 0;
		var freeGumCells = 0;
		var unreachable = new ArrayList<Position>();
		for (var y = 0; y < level.height(); y++) {
			for (var x = 0; x < level.width(); x++) {
				var p = new Position(x, y);
				if (isGum(p) && !hiddenCells.contains(p) && !doorZoneCells.contains(p)) {
					visibleGums++;
					if (level.cellAt(p) == LevelFile.GUM) {
						freeGumCells++;
					}
					if (!closed.contains(p)) {
						unreachable.add(p);
					}
				}
			}
		}
		if (visibleGums == 0) {
			error("aucune gomme hors zone cachée : le niveau serait fini avant d'avoir commencé");
		}
		if (level.randomMegaGums() > freeGumCells) {
			error(level.randomMegaGums() + " méga-gommes au hasard demandées, mais seulement " + freeGumCells
			        + " cases à gomme simple hors zone cachée pour les placer");
		}
		if (!unreachable.isEmpty()) {
			error("gommes inatteignables depuis le départ de Ladybug, murs glissants fermés : " + unreachable);
		}
		var open = reachable(level.ladybugStart(), true);
		for (var cell : hiddenCells) {
			if (closed.contains(cell)) {
				error("la case cachée " + cell + " est atteignable sans mur glissant : elle n'est pas cachée");
			} else if (!open.contains(cell)) {
				error("la case cachée " + cell + " est inatteignable même avec les murs glissants ouverts");
			}
		}
	}

	private boolean isGum(Position p) {
		var c = level.cellAt(p);
		return c == LevelFile.GUM || c == LevelFile.MEGA_GUM;
	}

	/**
	 * Les cases atteignables depuis {@code from}, par les quatre directions et les
	 * téléportations.
	 *
	 * @param slidingWallsOpen si vrai, les murs glissants sont traversables
	 */
	/** Cases atteignables ; « ouvert » veut dire murs glissants ouverts et portes franchissables. */
	private Set<Position> reachable(Position from, boolean slidingWallsOpen) {
		var teleports = level.teleportMap();
		Set<Position> seen = new HashSet<>();
		var queue = new ArrayDeque<Position>();
		seen.add(from);
		queue.add(from);
		while (!queue.isEmpty()) {
			var current = queue.poll();
			var next = new ArrayList<Position>();
			for (var d : DIRECTIONS) {
				next.add(current.translate(d[0], d[1]));
			}
			if (teleports.containsKey(current)) {
				next.add(teleports.get(current));
			}
			for (var n : next) {
				var passable = isFree(n) || (slidingWallsOpen && level.doors().contains(n));
				if (passable && !seen.contains(n) && (slidingWallsOpen || !blockedBySlidingWall(current, n))) {
					seen.add(n);
					queue.add(n);
				}
			}
		}
		return seen;
	}

	private boolean blockedBySlidingWall(Position a, Position b) {
		return level.slidingWalls().stream().anyMatch(w -> w.separates(a, b));
	}
}
