package com.kycox.game.constant.level.file;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import com.kycox.game.tools.Position;

/**
 * Lit le texte d'un fichier de niveau et en fait un {@link LevelFile}
 * (étape 7.2).
 *
 * <p>Le fichier a deux parties séparées par une ligne {@code ---} :
 * <pre>
 * name: Niveau 3
 * start: 9,15
 * regen: 9,9
 * teleport: 0,10 &lt;-&gt; 18,10
 * slide: 5,3|5,4
 * hidden: 7,2-11,2
 * ---
 * #####
 * #.o.#
 * #####
 * </pre>
 * <ul>
 * <li>{@code start} et {@code regen} sont obligatoires, une seule fois ;</li>
 * <li>{@code name} est facultatif (sinon on garde le nom de la source) ;</li>
 * <li>{@code megagums: N} (facultatif, une seule fois) donne le nombre de
 * méga-gommes tirées au hasard à chaque partie, en plus des {@code o} de la
 * grille ;</li>
 * <li>{@code teleport}, {@code slide} et {@code hidden} se répètent, une
 * ligne par élément ;</li>
 * <li>les lignes vides de l'en-tête sont ignorées, ainsi que celles qui suivent
 * la grille ;</li>
 * <li>les coordonnées commencent à 0, comme {@link Position}.</li>
 * </ul>
 *
 * <p>L'analyseur vérifie seulement que le texte est bien écrit (clés connues,
 * nombres, caractères de la grille, lignes de même longueur). Savoir si le
 * niveau est <b>jouable</b> est le travail de {@code LevelValidator}.
 */
public final class LevelParser {
	private static final String SEPARATOR = "---";
	private static final Pattern POSITION = Pattern.compile("\\s*(\\d+)\\s*,\\s*(\\d+)\\s*");
	private static final String GRID_CHARS = "" + LevelFile.WALL + LevelFile.GUM + LevelFile.MEGA_GUM
	        + LevelFile.EMPTY;

	private LevelParser() {
	}

	/**
	 * Analyse le texte d'un niveau.
	 *
	 * @param sourceName nom de la source (fichier), utilisé dans les messages
	 *                   et comme nom du niveau si {@code name:} est absent
	 * @param text       le contenu du fichier
	 * @throws LevelFormatException si le texte est mal écrit
	 */
	public static LevelFile parse(String sourceName, String text) {
		var lines = text.lines().toList();
		var separatorIndex = lines.indexOf(SEPARATOR);
		if (separatorIndex < 0) {
			throw new LevelFormatException(sourceName, "il manque la ligne « " + SEPARATOR + " » entre l'en-tête et la grille");
		}
		var header = new Header(sourceName);
		for (var i = 0; i < separatorIndex; i++) {
			header.read(i + 1, lines.get(i));
		}
		var rows = readGrid(sourceName, lines, separatorIndex);
		return header.build(rows);
	}

	private static List<String> readGrid(String sourceName, List<String> lines, int separatorIndex) {
		var end = lines.size();
		while (end > separatorIndex + 1 && lines.get(end - 1).isBlank()) {
			end--;
		}
		var rows = new ArrayList<String>();
		for (var i = separatorIndex + 1; i < end; i++) {
			var row = lines.get(i);
			var lineNumber = i + 1;
			for (var c : row.toCharArray()) {
				if (GRID_CHARS.indexOf(c) < 0) {
					throw new LevelFormatException(sourceName, lineNumber, "caractère « " + c
					        + " » inconnu dans la grille (permis : # . o et espace)");
				}
			}
			if (!rows.isEmpty() && row.length() != rows.get(0).length()) {
				throw new LevelFormatException(sourceName, lineNumber, "la ligne fait " + row.length()
				        + " caractères au lieu de " + rows.get(0).length());
			}
			rows.add(row);
		}
		if (rows.isEmpty()) {
			throw new LevelFormatException(sourceName, "la grille est vide");
		}
		return rows;
	}

	private static Position parsePosition(String sourceName, int lineNumber, String text) {
		var matcher = POSITION.matcher(text);
		if (!matcher.matches()) {
			throw new LevelFormatException(sourceName, lineNumber,
			        "position illisible « " + text.trim() + " » (attendu : x,y avec des nombres entiers)");
		}
		return new Position(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)));
	}

	/** Les valeurs lues dans l'en-tête, au fil des lignes. */
	private static final class Header {
		private final String sourceName;
		private String name;
		private Position start;
		private Position regen;
		private Integer megaGums;
		private final List<TeleportPair> teleports = new ArrayList<>();
		private final List<SlidingWall> slidingWalls = new ArrayList<>();
		private final List<HiddenZone> hiddenZones = new ArrayList<>();
		private final List<Position> doors = new ArrayList<>();

		Header(String sourceName) {
			this.sourceName = sourceName;
		}

		void read(int lineNumber, String line) {
			if (line.isBlank()) {
				return;
			}
			var colon = line.indexOf(':');
			if (colon < 0) {
				throw new LevelFormatException(sourceName, lineNumber, "attendu « clé: valeur », trouvé « " + line + " »");
			}
			var key = line.substring(0, colon).trim();
			var value = line.substring(colon + 1).trim();
			switch (key) {
				case "name" -> name = value;
				case "start" -> start = single(lineNumber, key, start, value);
				case "regen" -> regen = single(lineNumber, key, regen, value);
				case "megagums" -> megaGums = count(lineNumber, value);
				case "teleport" -> teleports.add(new TeleportPair(position(lineNumber, firstPart(lineNumber, value, "<->")),
				        position(lineNumber, secondPart(lineNumber, value, "<->"))));
				case "door" -> doors.add(position(lineNumber, value));
				case "slide" -> slidingWalls.add(slide(lineNumber, value));
				case "hidden" -> hiddenZones.add(new HiddenZone(position(lineNumber, firstPart(lineNumber, value, "-")),
				        position(lineNumber, secondPart(lineNumber, value, "-"))));
				default -> throw new LevelFormatException(sourceName, lineNumber, "clé inconnue « " + key
				        + " » (permises : name, start, regen, megagums, teleport, slide, hidden, door)");
			}
		}

		LevelFile build(List<String> rows) {
			if (start == null) {
				throw new LevelFormatException(sourceName, "il manque « start: x,y » (départ de Ladybug)");
			}
			if (regen == null) {
				throw new LevelFormatException(sourceName, "il manque « regen: x,y » (régénération des fantômes)");
			}
			return new LevelFile(name == null ? sourceName : name, rows, start, regen, teleports, slidingWalls,
			        hiddenZones, doors, megaGums == null ? 0 : megaGums);
		}

		private Position single(int lineNumber, String key, Position already, String value) {
			if (already != null) {
				throw new LevelFormatException(sourceName, lineNumber, "« " + key + " » est donné deux fois");
			}
			return position(lineNumber, value);
		}

		private int count(int lineNumber, String value) {
			if (megaGums != null) {
				throw new LevelFormatException(sourceName, lineNumber, "« megagums » est donné deux fois");
			}
			if (!value.matches("\\d+")) {
				throw new LevelFormatException(sourceName, lineNumber,
				        "nombre illisible « " + value + " » (attendu : un entier positif ou nul)");
			}
			return Integer.parseInt(value);
		}

		private Position position(int lineNumber, String text) {
			return parsePosition(sourceName, lineNumber, text);
		}

		private SlidingWall slide(int lineNumber, String value) {
			var first = position(lineNumber, firstPart(lineNumber, value, "|"));
			var second = position(lineNumber, secondPart(lineNumber, value, "|"));
			try {
				return new SlidingWall(first, second);
			} catch (IllegalArgumentException e) {
				throw new LevelFormatException(sourceName, lineNumber, e.getMessage());
			}
		}

		private String firstPart(int lineNumber, String value, String separator) {
			return split(lineNumber, value, separator)[0];
		}

		private String secondPart(int lineNumber, String value, String separator) {
			return split(lineNumber, value, separator)[1];
		}

		private String[] split(int lineNumber, String value, String separator) {
			var parts = value.split(Pattern.quote(separator), -1);
			if (parts.length != 2) {
				throw new LevelFormatException(sourceName, lineNumber,
				        "attendu deux positions séparées par « " + separator + " », trouvé « " + value + " »");
			}
			return parts;
		}
	}
}
