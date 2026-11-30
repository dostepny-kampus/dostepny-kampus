/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.identity.web;

import java.net.InetAddress;
import java.util.HexFormat;

/**
 * Klucz puli limitu dla adresu klienta: adres IPv4 w całości, adres IPv6 jako prefiks /64, bo
 * jedno urządzenie dostaje cały prefiks /64 i może zmieniać adres w jego obrębie.
 *
 * <p>Wymagania: NFR-34</p>
 *
 * @since 0.1.0
 */
final class ClientKey {

    /**
     * Liczba bajtów prefiksu /64.
     */
    private static final int PREFIX = 8;

    /**
     * Adres klienta zapisany literałem, np. z {@code getRemoteAddr()}.
     */
    private final String address;

    ClientKey(final String address) {
        this.address = address;
    }

    /**
     * Klucz puli.
     *
     * @return Adres IPv4 albo prefiks /64 adresu IPv6, np. {@code 20010db8000000a1::/64}
     */
    String value() {
        String key = this.address;
        if (this.address.indexOf(':') >= 0) {
            try {
                final byte[] bytes = InetAddress.ofLiteral(this.address).getAddress();
                if (bytes.length > ClientKey.PREFIX) {
                    key = "%s::/64".formatted(HexFormat.of().formatHex(bytes, 0, ClientKey.PREFIX));
                }
            } catch (final IllegalArgumentException ignored) {
                key = this.address;
            }
        }
        return key;
    }
}
