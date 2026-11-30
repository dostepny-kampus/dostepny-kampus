/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.path.application;

import io.github.dostepnykampus.building.application.CampusMapSettings;
import io.github.dostepnykampus.building.application.PwrImportStep;
import io.github.dostepnykampus.building.path.AccessiblePath;
import io.github.dostepnykampus.building.path.PathSource;
import io.github.dostepnykampus.building.path.PathStore;
import io.github.dostepnykampus.building.path.Ramp;
import io.github.dostepnykampus.building.path.RampSource;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Drugi krok importu PWr (ADR-0012): ścieżki dostosowane i pochylnie z warstw mapy kampusu
 * zastępują zapisane odcinki i pochylnie. Błąd usługi przy którejkolwiek warstwie przerywa
 * import przed zapisem, więc zostają odcinki i pochylnie z poprzedniego importu.
 *
 * <p>Wymagania: US1.4, NFR-40, NFR-47</p>
 *
 * @since 0.1.0
 */
@Component
@Profile("import-pwr")
@Order(2)
final class PathImport implements PwrImportStep {

    /**
     * Dziennik importu.
     */
    private static final Logger LOG = LoggerFactory.getLogger(PathImport.class);

    /**
     * Usługa mapy kampusu z warstwami ścieżek i pochylni.
     */
    private final CampusMapSettings campus;

    /**
     * Usługa z odcinkami.
     */
    private final PathSource source;

    /**
     * Usługa z pochylniami.
     */
    private final RampSource ramps;

    /**
     * Zapis odcinków i pochylni.
     */
    private final PathStore store;

    PathImport(
        final CampusMapSettings campus, final PathSource source, final RampSource ramps,
        final PathStore store
    ) {
        this.campus = campus;
        this.source = source;
        this.ramps = ramps;
        this.store = store;
    }

    @Override
    public void run(final ApplicationArguments args) {
        final String service = this.campus.service().toString();
        final List<AccessiblePath> paths = this.source.paths(
            service, this.campus.layers().paths()
        );
        final List<Ramp> found = this.ramps.ramps(service, this.campus.layers().ramps());
        this.store.replace(paths, found);
        PathImport.LOG.info(
            "Ścieżki dostosowane: {} odcinków i {} pochylni z usługi",
            paths.size(), found.size()
        );
    }
}
