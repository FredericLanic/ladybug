/**
  Copyright (C) 2026  Frédéric Lanic frederic.lanic@outlook.fr

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.kycox.game.libgdx.scene;

import static com.kycox.game.tools.GameMainConstants.POINT_DOWN;
import static com.kycox.game.tools.GameMainConstants.POINT_LEFT;
import static com.kycox.game.tools.GameMainConstants.POINT_RIGHT;
import static com.kycox.game.tools.GameMainConstants.POINT_UP;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import com.kycox.game.tools.Position;

/** La croix : la direction vient de la place du doigt autour de son centre. */
final class DirectionCross implements TouchControl {
	/** En deçà, le doigt est au centre et ne demande rien. */
	static final float DEAD_ZONE = 25;
	/** Au-delà, il n'est plus sur la croix. */
	static final float REACH = 250;
	/** La place occupée autour du centre par le dessin. */
	static final float RADIUS = 197;
	private static final float ARM_START = 108;
	private static final float ARM_END = 140;
	private static final float ARM_WIDTH = 110;
	private static final float TIP = 24;
	private static final float TIP_WIDTH = 10;
	private static final int ARM_COLOR = 0x24305c;
	private static final int PRESSED_COLOR = 0x4a90d9;
	private static final int TIP_COLOR = 0xffffff;

	private final Point centre;
	private Position pressed;

	DirectionCross(Point centre) {
		this.centre = centre;
	}

	@Override
	public Optional<Position> press(Point at) {
		var dx = at.x() - centre.x();
		var dy = at.y() - centre.y();
		var far = Math.max(Math.abs(dx), Math.abs(dy));
		if (far <= DEAD_ZONE || far > REACH) {
			return Optional.empty();
		}
		pressed = Directions.of(dx, dy);
		return Optional.of(pressed);
	}

	@Override
	public Optional<Position> drag(Point at) {
		return press(at);
	}

	@Override
	public void release() {
		pressed = null;
	}

	@Override
	public List<Stroke> drawing() {
		return Stream.of(POINT_UP, POINT_DOWN, POINT_LEFT, POINT_RIGHT).flatMap(this::arm).toList();
	}

	/** Un bras et sa pointe de flèche. */
	private Stream<Stroke> arm(Position direction) {
		var body = new Stroke(new Segment(along(direction, ARM_START, 0), alongY(direction, ARM_START, 0),
		        along(direction, ARM_END, 0), alongY(direction, ARM_END, 0)), ARM_WIDTH,
		        direction.equals(pressed) ? PRESSED_COLOR : ARM_COLOR);
		return Stream.of(body, tipSide(direction, TIP), tipSide(direction, -TIP));
	}

	private Stroke tipSide(Position direction, float aside) {
		var point = ARM_END + TIP / 2;
		var base = point - TIP;
		return new Stroke(new Segment(along(direction, base, aside), alongY(direction, base, aside),
		        along(direction, point, 0), alongY(direction, point, 0)), TIP_WIDTH, TIP_COLOR);
	}

	/** L'abscisse d'un point à cette distance vers la direction, décalé de côté. */
	private float along(Position direction, float distance, float aside) {
		return centre.x() + direction.x() * distance - direction.y() * aside;
	}

	private float alongY(Position direction, float distance, float aside) {
		return centre.y() + direction.y() * distance + direction.x() * aside;
	}
}
