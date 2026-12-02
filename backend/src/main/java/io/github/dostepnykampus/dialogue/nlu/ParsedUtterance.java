/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

/**
 * Wynik deterministycznego parsowania pojedynczej wypowiedzi: sklasyfikowana intencja,
 * wyodrębnione sloty oraz tekst po normalizacji.
 *
 * <p>Wymagania: US4.2, US4.3</p>
 *
 * @param intent Sklasyfikowana intencja wypowiedzi
 * @param slots Wyodrębnione sloty encji bez wartości pustych
 * @param normalized Tekst po normalizacji polskiej
 * @since 0.1.0
 */
public record ParsedUtterance(Intent intent, ExtractedSlots slots, String normalized) {
}
