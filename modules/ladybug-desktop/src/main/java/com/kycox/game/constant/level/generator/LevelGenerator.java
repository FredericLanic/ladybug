package com.kycox.game.constant.level.generator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

import com.kycox.game.constant.level.file.HiddenZone;
import com.kycox.game.constant.level.file.LevelFile;
import com.kycox.game.constant.level.file.LevelValidator;
import com.kycox.game.constant.level.file.TeleportPair;
import com.kycox.game.tools.Position;

/**
 * Génère un labyrinthe à partir d'une graine (étape 7F-1).
 *
 * <p>Le labyrinthe est un <b>treillis</b> : les cases aux coordonnées paires
 * sont des <i>carrefours</i>, celles aux coordonnées impaires des <i>piliers</i>
 * (toujours des murs), et chaque case entre deux carrefours voisins est un
 * <i>couloir</i> ouvert ou fermé. Il n'y a donc jamais de zone ouverte de 2 × 2.
 *
 * <p>Déroulement (un seul {@link Random} tiré de la graine, donc la même graine
 * donne toujours le même niveau) :
 * <ol>
 * <li>quelques paires de carrefours bouchés font les gros blocs de mur ;</li>
 * <li>un arbre couvrant (algorithme de Prim) relie les carrefours de la moitié
 * gauche, puis on ajoute quelques boucles ;</li>
 * <li>la moitié gauche est recopiée en miroir à droite ;</li>
 * <li>l'axe de symétrie reçoit 2 à 4 passages (pour les largeurs 15 et 19, où
 * il tombe sur une colonne de couloirs) ;</li>
 * <li>les culs-de-sac en trop sont rouverts, il n'en reste que 0 à
 * {@link GeneratorSettings#maxDeadEnds()} ;</li>
 * <li>le départ et la régénération sont sur l'axe, les téléporteurs au bord, sur
 * des lignes paires ;</li>
 * <li>enfin, {@link GeneratorSettings#secretDoors()} couloirs fermés reçoivent une
 * porte (un raccourci secret), avec leur symétrique ;</li>
 * <li>puis {@link GeneratorSettings#hiddenPockets()} blocs de mur reçoivent en leur centre une
 * cachette : une case cachée, fermée par une porte, avec une gomme cachée.</li>
 * </ol>
 *
 * <p>Le {@link LevelValidator} contrôle le résultat ; s'il le refuse, on
 * recommence avec la suite du même tirage.
 */
public final class LevelGenerator {
	private static final int MAX_ATTEMPTS = 50;
	private static final int[][] DIRECTIONS = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

	private final GeneratorSettings settings;
	private final Random random;
	/** Nombre de carrefours par ligne et par colonne. */
	private final int columns;
	private final int rows;
	/** Nombre de colonnes de carrefours de la moitié gauche (l'axe y est compris s'il tombe sur des carrefours). */
	private final int halfColumns;
	private final boolean axisOnCrossings;
	private final int regenRow;
	private final int startRow;

	private final Set<Crossing> blocked = new LinkedHashSet<>();
	private final Set<Link> links = new LinkedHashSet<>();
	/** Les couloirs fermés par une porte : un raccourci secret entre deux couloirs. */
	private final Set<Link> doorLinks = new LinkedHashSet<>();
	/** Les carrefours bouchés creusés en cachette : une case cachée avec une gomme, fermée par une porte. */
	private final Set<Crossing> pockets = new LinkedHashSet<>();
	/** Lignes de carrefours (0, 1, 2…) qui portent un téléporteur à chaque bord. */
	private final Set<Integer> teleportRows = new TreeSet<>();

	private LevelGenerator(GeneratorSettings settings, long seed) {
		this.settings = settings;
		random = new Random(seed);
		columns = (settings.width() + 1) / 2;
		rows = (GeneratorSettings.HEIGHT + 1) / 2;
		axisOnCrossings = columns % 2 == 1;
		halfColumns = axisOnCrossings ? (columns + 1) / 2 : columns / 2;
		regenRow = 1;
		startRow = rows - 2;
	}

	/**
	 * Génère le niveau de cette graine.
	 *
	 * @throws IllegalStateException si aucun essai n'est accepté par le validateur
	 */
	public static LevelFile generate(long seed, GeneratorSettings settings) {
		return new LevelGenerator(settings, seed).generate(seed);
	}

	private LevelFile generate(long seed) {
		var lastErrors = List.<String>of();
		for (var attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
			var level = attempt(seed);
			if (level != null) {
				lastErrors = LevelValidator.validate(level);
				if (lastErrors.isEmpty()) {
					return level;
				}
			}
		}
		throw new IllegalStateException("Graine " + seed + " : aucun niveau valide après " + MAX_ATTEMPTS
		        + " essais. Dernières erreurs : " + lastErrors);
	}

	/** Un essai ; {@code null} si le tirage est inutilisable. */
	private LevelFile attempt(long seed) {
		blocked.clear();
		links.clear();
		doorLinks.clear();
		pockets.clear();
		chooseTeleportRows();
		chooseBlockedCrossings();
		if (!buildLeftHalf()) {
			return null;
		}
		mirrorLeftHalf();
		openAxisLinks();
		if (!removeSurplusDeadEnds()) {
			return null;
		}
		placeSecretDoors();
		placeHiddenPockets();
		return toLevel(seed);
	}

	// ---------------------------------------------------------------- portes

	/**
	 * Ferme par une porte des couloirs qui sont des murs : chaque tirage prend un couloir fermé entre deux
	 * carrefours libres, et son symétrique. Le tirage ne se fait que s'il y a des portes à poser : sans porte,
	 * le niveau est celui d'avant.
	 */
	private void placeSecretDoors() {
		var candidates = closedLinksForDoors();
		for (var n = 0; n < settings.secretDoors() && !candidates.isEmpty(); n++) {
			var chosen = removeRandom(candidates);
			doorLinks.add(chosen);
			doorLinks.add(mirror(chosen));
		}
	}

	/**
	 * Creuse des cachettes au centre de blocs de mur : la case du carrefour bouché devient une case cachée,
	 * fermée de trois côtés par des murs et du quatrième par une porte qui donne sur un couloir. La cachette
	 * est posée avec sa symétrique. Rien n'est tiré s'il n'y a pas de cachette demandée.
	 */
	private void placeHiddenPockets() {
		var candidates = new ArrayList<Crossing>(blocked.stream().filter(this::isLeft).toList());
		for (var n = 0; n < settings.hiddenPockets() && !candidates.isEmpty(); n++) {
			var block = removeRandom(candidates);
			var exits = new ArrayList<Crossing>(neighbours(block).stream()
			        .filter(next -> !blocked.contains(next) && isAllowed(block, next)).toList());
			if (exits.isEmpty()) {
				continue;
			}
			var door = Link.of(block, removeRandom(exits));
			pockets.add(block);
			pockets.add(mirror(block));
			doorLinks.add(door);
			doorLinks.add(mirror(door));
		}
	}

	/**
	 * Les couloirs fermés où une porte peut aller : entre deux carrefours libres, permis comme les autres
	 * couloirs (jamais vertical au bout d'un tunnel), et dans la moitié gauche (le symétrique est posé avec eux).
	 */
	private List<Link> closedLinksForDoors() {
		var result = new ArrayList<Link>();
		for (var i = 0; i < columns; i++) {
			for (var j = 0; j < rows; j++) {
				var from = new Crossing(i, j);
				for (var to : neighbours(from)) {
					var link = Link.of(from, to);
					if (link.a().equals(from) && isLeft(from) && !links.contains(link) && !blocked.contains(from)
					        && !blocked.contains(to) && isAllowed(from, to)) {
						result.add(link);
					}
				}
			}
		}
		return result;
	}

	// ---------------------------------------------------------------- téléporteurs

	/**
	 * Tire les lignes des téléporteurs. Chacun est au <b>bout d'un tunnel
	 * horizontal</b> : le carrefour du bord n'a de couloir que vers l'intérieur, comme
	 * aux niveaux faits main. Avec un couloir vertical, une touche maintenue dans le
	 * sens de la descente renvoyait Ladybug sur le téléporteur, en boucle (niveau 9, 02/12/2026).
	 */
	private void chooseTeleportRows() {
		teleportRows.clear();
		var rowChoices = new ArrayList<Integer>();
		for (var j = 0; j < rows; j++) {
			rowChoices.add(j);
		}
		for (var n = 0; n < Math.min(settings.teleportPairs(), rows); n++) {
			teleportRows.add(removeRandom(rowChoices));
		}
	}

	/** Vrai pour le carrefour d'un bord qui porte un téléporteur : il ne se relie qu'à l'intérieur. */
	private boolean isTunnelEnd(Crossing c) {
		return (c.i() == 0 || c.i() == columns - 1) && teleportRows.contains(c.j());
	}

	/** Un couloir est permis sauf s'il est vertical et touche le bout d'un tunnel. */
	private boolean isAllowed(Crossing a, Crossing b) {
		var vertical = a.i() == b.i();
		return !(vertical && (isTunnelEnd(a) || isTunnelEnd(b)));
	}

	// ---------------------------------------------------------------- carrefours bouchés

	private void chooseBlockedCrossings() {
		var pairs = random.nextInt(settings.maxBlockedPairs() + 1);
		var columnChoices = halfColumns - (axisOnCrossings ? 2 : 1);
		for (var n = 0; n < pairs; n++) {
			var candidate = new Crossing(1 + random.nextInt(columnChoices), 1 + random.nextInt(rows - 2));
			if (canBlock(candidate)) {
				blocked.add(candidate);
				blocked.add(mirror(candidate));
			}
		}
	}

	/** Un carrefour bouché ne doit pas toucher un autre bloc, ni couper l'axe aux lignes du départ et de la régénération. */
	private boolean canBlock(Crossing c) {
		if (blocked.contains(c)) {
			return false;
		}
		if (c.i() == halfColumns - 1 && (c.j() == regenRow || c.j() == startRow)) {
			return false;
		}
		if (c.i() == 1 && teleportRows.contains(c.j())) {
			return false;
		}
		for (var other : blocked) {
			if (areNeighbours(other, c) || areNeighbours(other, mirror(c))) {
				return false;
			}
		}
		return true;
	}

	// ---------------------------------------------------------------- arbre et boucles

	/** Arbre couvrant de Prim sur la moitié gauche, puis boucles. Faux si un carrefour reste isolé. */
	private boolean buildLeftHalf() {
		var visited = new HashSet<Crossing>();
		var frontier = new ArrayList<Link>();
		var origin = new Crossing(halfColumns - 1, regenRow);
		visited.add(origin);
		addToFrontier(origin, visited, frontier);
		while (!frontier.isEmpty()) {
			var link = removeRandom(frontier);
			if (visited.contains(link.a()) && visited.contains(link.b())) {
				continue;
			}
			var next = visited.contains(link.a()) ? link.b() : link.a();
			visited.add(next);
			links.add(link);
			addToFrontier(next, visited, frontier);
		}
		if (visited.size() != leftCrossingCount()) {
			return false;
		}
		addLoops();
		return true;
	}

	private void addToFrontier(Crossing from, Set<Crossing> visited, List<Link> frontier) {
		for (var n : neighbours(from)) {
			if (isLeft(n) && !blocked.contains(n) && !visited.contains(n) && isAllowed(from, n)) {
				frontier.add(Link.of(from, n));
			}
		}
	}

	private void addLoops() {
		for (var i = 0; i < halfColumns; i++) {
			for (var j = 0; j < rows; j++) {
				var c = new Crossing(i, j);
				if (blocked.contains(c)) {
					continue;
				}
				for (var n : neighbours(c)) {
					var candidate = Link.of(c, n);
					var rightOrDown = n.i() > c.i() || n.j() > c.j();
					if (rightOrDown && isLeft(n) && !blocked.contains(n) && isAllowed(c, n) && !links.contains(candidate)
					        && random.nextDouble() < settings.loopDensity()) {
						links.add(candidate);
					}
				}
			}
		}
	}

	private int leftCrossingCount() {
		var count = 0;
		for (var i = 0; i < halfColumns; i++) {
			for (var j = 0; j < rows; j++) {
				if (!blocked.contains(new Crossing(i, j))) {
					count++;
				}
			}
		}
		return count;
	}

	private void mirrorLeftHalf() {
		for (var link : new ArrayList<>(links)) {
			links.add(mirror(link));
		}
	}

	// ---------------------------------------------------------------- axe

	/**
	 * Quand l'axe tombe sur une colonne de couloirs (largeurs 15 et 19), ouvre 2 à 4
	 * passages, dont ceux du départ et de la régénération.
	 */
	private void openAxisLinks() {
		if (axisOnCrossings) {
			return;
		}
		var axisRows = new TreeSet<Integer>();
		axisRows.add(regenRow);
		axisRows.add(startRow);
		var wanted = 2 + random.nextInt(3);
		var candidates = new ArrayList<Integer>();
		for (var j = 0; j < rows; j++) {
			if (!axisRows.contains(j) && !blocked.contains(new Crossing(halfColumns - 1, j))) {
				candidates.add(j);
			}
		}
		while (axisRows.size() < wanted && !candidates.isEmpty()) {
			axisRows.add(removeRandom(candidates));
		}
		for (var j : axisRows) {
			links.add(Link.of(new Crossing(halfColumns - 1, j), new Crossing(halfColumns, j)));
		}
	}

	private boolean isAxisLink(Link link) {
		return !axisOnCrossings && link.a().i() == halfColumns - 1 && link.b().i() == halfColumns;
	}

	// ---------------------------------------------------------------- culs-de-sac

	/** Garde au plus un nombre de culs-de-sac tiré au hasard ; rouvre les autres. Faux si c'est impossible. */
	private boolean removeSurplusDeadEnds() {
		var allowed = random.nextInt(settings.maxDeadEnds() + 1);
		var orbits = deadEndOrbits();
		Collections.shuffle(orbits, random);
		var budget = allowed;
		for (var orbit : orbits) {
			if (orbit.size() <= budget) {
				budget -= orbit.size();
				continue;
			}
			for (var c : orbit) {
				if (degree(c) == 1 && !connectMore(c)) {
					return false;
				}
			}
		}
		return true;
	}

	/** Les culs-de-sac par groupes symétriques : un carrefour sur l'axe seul, sinon lui et son miroir. */
	private List<List<Crossing>> deadEndOrbits() {
		var orbits = new ArrayList<List<Crossing>>();
		for (var i = 0; i < halfColumns; i++) {
			for (var j = 0; j < rows; j++) {
				var c = new Crossing(i, j);
				if (blocked.contains(c) || isTunnelEnd(c) || degree(c) != 1) {
					continue;
				}
				orbits.add(mirror(c).equals(c) ? List.of(c) : List.of(c, mirror(c)));
			}
		}
		return orbits;
	}

	private int degree(Crossing c) {
		var count = 0;
		for (var n : neighbours(c)) {
			if (links.contains(Link.of(c, n))) {
				count++;
			}
		}
		return count;
	}

	/** Ouvre un couloir de plus depuis ce carrefour (et son miroir). Faux s'il n'y en a aucun à ouvrir. */
	private boolean connectMore(Crossing c) {
		var candidates = new ArrayList<Link>();
		for (var n : neighbours(c)) {
			var link = Link.of(c, n);
			if (!blocked.contains(n) && !links.contains(link) && !isAxisLink(link) && isAllowed(c, n)) {
				candidates.add(link);
			}
		}
		if (candidates.isEmpty()) {
			return false;
		}
		var chosen = removeRandom(candidates);
		links.add(chosen);
		links.add(mirror(chosen));
		return true;
	}

	// ---------------------------------------------------------------- fichier de niveau

	private LevelFile toLevel(long seed) {
		var width = settings.width();
		var grid = new char[GeneratorSettings.HEIGHT][width];
		for (var row : grid) {
			Arrays.fill(row, LevelFile.WALL);
		}
		for (var i = 0; i < columns; i++) {
			for (var j = 0; j < rows; j++) {
				if (!blocked.contains(new Crossing(i, j))) {
					grid[2 * j][2 * i] = LevelFile.GUM;
				}
			}
		}
		for (var link : links) {
			grid[link.a().j() + link.b().j()][link.a().i() + link.b().i()] = LevelFile.GUM;
		}
		for (var pocket : pockets) {
			grid[2 * pocket.j()][2 * pocket.i()] = LevelFile.GUM;
		}
		var lines = new ArrayList<String>();
		for (var row : grid) {
			lines.add(new String(row));
		}
		var axisX = (width - 1) / 2;
		return new LevelFile("Niveau généré " + seed, lines, new Position(axisX, 2 * startRow),
		        new Position(axisX, 2 * regenRow), teleports(), List.of(), hiddenZones(), doors(), settings.randomMegaGums());
	}

	/** Les zones cachées : une par cachette, d'une case. */
	private List<HiddenZone> hiddenZones() {
		return pockets.stream().map(pocket -> {
			var cell = new Position(2 * pocket.i(), 2 * pocket.j());
			return new HiddenZone(cell, cell);
		}).toList();
	}

	/** Les cases des portes : le couloir fermé entre deux carrefours, écrit {@code #} dans la grille. */
	private List<Position> doors() {
		return doorLinks.stream().map(link -> new Position(link.a().i() + link.b().i(), link.a().j() + link.b().j()))
		        .toList();
	}

	/** Une paire de téléporteurs par ligne tirée, sur les bords gauche et droit. */
	private List<TeleportPair> teleports() {
		var pairs = new ArrayList<TeleportPair>();
		for (var j : teleportRows) {
			pairs.add(new TeleportPair(new Position(0, 2 * j), new Position(settings.width() - 1, 2 * j)));
		}
		return pairs;
	}

	// ---------------------------------------------------------------- outils

	private boolean isLeft(Crossing c) {
		return c.i() < halfColumns;
	}

	private Crossing mirror(Crossing c) {
		return new Crossing(columns - 1 - c.i(), c.j());
	}

	private Link mirror(Link link) {
		return Link.of(mirror(link.a()), mirror(link.b()));
	}

	private static boolean areNeighbours(Crossing a, Crossing b) {
		return Math.abs(a.i() - b.i()) + Math.abs(a.j() - b.j()) == 1;
	}

	/** Les carrefours voisins (en haut, en bas, à gauche, à droite) qui sont dans la grille. */
	private List<Crossing> neighbours(Crossing c) {
		var result = new ArrayList<Crossing>(4);
		for (var d : DIRECTIONS) {
			var i = c.i() + d[0];
			var j = c.j() + d[1];
			if (i >= 0 && i < columns && j >= 0 && j < rows) {
				result.add(new Crossing(i, j));
			}
		}
		return result;
	}

	private <T> T removeRandom(List<T> list) {
		var index = random.nextInt(list.size());
		var last = list.size() - 1;
		var chosen = list.get(index);
		list.set(index, list.get(last));
		list.remove(last);
		return chosen;
	}

	/** Un carrefour : colonne {@code i}, ligne {@code j} (la case de la grille est en {@code 2i, 2j}). */
	private record Crossing(int i, int j) {
	}

	/** Un couloir entre deux carrefours voisins ; {@code a} précède toujours {@code b}. */
	private record Link(Crossing a, Crossing b) {
		static Link of(Crossing x, Crossing y) {
			var xFirst = x.i() < y.i() || (x.i() == y.i() && x.j() <= y.j());
			return xFirst ? new Link(x, y) : new Link(y, x);
		}
	}
}
