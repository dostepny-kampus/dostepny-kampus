/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.identity.web;

import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

/**
 * Klucz puli limitu: adres IPv4 w całości, adres IPv6 jako prefiks /64.
 *
 * <p>Wymagania: NFR-34</p>
 *
 * @since 0.1.0
 */
final class ClientKeyTest {

    @Test
    void keepsWholeShortAddress() {
        MatcherAssert.assertThat(
            "Adres IPv4 nie jest kluczem w całości",
            new ClientKey("198.51.100.7").value(),
            Matchers.equalTo("198.51.100.7")
        );
    }

    @Test
    void groupsLongAddressesByPrefix() {
        MatcherAssert.assertThat(
            "Adresy z jednego /64 mają różne klucze albo różne /64 ten sam",
            new String[] {
                new ClientKey("2001:db8:0:a::1").value(),
                new ClientKey("2001:db8:0:a:ffff::2").value(),
                new ClientKey("2001:db8:0:b::1").value(),
            },
            Matchers.arrayContaining(
                "20010db80000000a::/64", "20010db80000000a::/64", "20010db80000000b::/64"
            )
        );
    }
}
