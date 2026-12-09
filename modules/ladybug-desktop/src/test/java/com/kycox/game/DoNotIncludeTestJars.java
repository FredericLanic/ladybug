package com.kycox.game;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;

/**
 * Écarte des analyses ArchUnit les tests arrivés par un « test-jar » (8.5d-2) : les outils et
 * tests du cœur sont partagés avec le desktop par {@code ladybug-core-<version>-tests.jar}, que
 * {@link ImportOption.DoNotIncludeTests} ne reconnaît pas (il ne voit que les dossiers
 * {@code test-classes}). Sans cela, les tests du cœur seraient jugés comme du code du jeu.
 */
public class DoNotIncludeTestJars implements ImportOption {

	@Override
	public boolean includes(Location location) {
		return !location.contains("-tests.jar");
	}
}
