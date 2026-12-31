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
package com.kycox.game.libgdx;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

/** Les images, chargées à leur première utilisation, retournées pour l'axe vertical vers le bas. */
final class Images implements Disposable {
	private final Function<String, Texture> loader;
	private final Map<String, TextureRegion> regions = new HashMap<>();

	Images() {
		this(path -> new Texture(Gdx.files.classpath(path)));
	}

	Images(Function<String, Texture> loader) {
		this.loader = loader;
	}

	TextureRegion of(String path) {
		return regions.computeIfAbsent(path, this::load);
	}

	private TextureRegion load(String path) {
		var texture = loader.apply(path);
		texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
		var region = new TextureRegion(texture);
		region.flip(false, true);
		return region;
	}

	@Override
	public void dispose() {
		regions.values().forEach(region -> region.getTexture().dispose());
		regions.clear();
	}
}
