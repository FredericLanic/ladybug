package com.kycox.game.spring;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;

import com.kycox.game.engine.model.strategy.IGameModelAction;
import com.kycox.game.engine.model.strategy.actions.GameModelNoAction;

/**
 * Les états du jeu (étape 8.5c-5) : Spring retrouve tout seul chaque classe du paquet
 * {@code engine.model.strategy.actions} qui est un {@link IGameModelAction}, sans que ces
 * classes portent d'annotation Spring. Un nouvel état n'a donc rien à déclarer.
 */
@Configuration
@ComponentScan(basePackageClasses = GameModelNoAction.class, useDefaultFilters = false, includeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = IGameModelAction.class))
public class GameStatesConfiguration {
}
