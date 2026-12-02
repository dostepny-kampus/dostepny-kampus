/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.specs;

import io.cucumber.junit.platform.engine.Constants;
import org.junit.jupiter.api.Tag;
import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectFile;
import org.junit.platform.suite.api.Suite;

/**
 * Scenariusze serwera wykonywane wprost z plików {@code specs/*.feature}.
 *
 * <p>Wykonują się scenariusze z tagiem {@code @serwer} bez tagu
 * {@code @do-zrobienia}; krok bez definicji daje czerwony test.</p>
 *
 * @since 0.1.0
 */
@Suite
@Tag("kontekst-springa")
@IncludeEngines("cucumber")
@SelectFile("../specs/budynki-bez-szczegolow.feature")
@SelectFile("../specs/eksport.feature")
@SelectFile("../specs/glos-zgloszenie-szybkie.feature")
@SelectFile("../specs/oznaczenie-wejscia.feature")
@SelectFile("../specs/postep-inwentaryzacji.feature")
@SelectFile("../specs/przegladanie-mapy.feature")
@SelectFile("../specs/szukanie-sali.feature")
@SelectFile("../specs/uprawnienia.feature")
@SelectFile("../specs/weryfikacja.feature")
@SelectFile("../specs/zgloszenia-zbierajacego.feature")
@SelectFile("../specs/zgloszenie-szybkie.feature")
@ConfigurationParameter(
    key = Constants.GLUE_PROPERTY_NAME, value = "io.github.dostepnykampus.specs"
)
@ConfigurationParameter(
    key = Constants.FILTER_TAGS_PROPERTY_NAME,
    value = "@serwer and not @do-zrobienia and not @usluga-logowania"
)
public final class ServerSpecs {

    /**
     * Zestaw bez własnego stanu.
     */
    public ServerSpecs() {
        // Scenariusze wykonuje silnik Cucumber wskazany w adnotacjach.
    }
}
