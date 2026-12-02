package br.com.nonetpsp.backend.service;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class CodigoAutenticadorTest {

    private static final String SEGREDO_RFC = CodigoAutenticador.codificar(
            "12345678901234567890".getBytes(StandardCharsets.US_ASCII));

    @Test
    void deveCodificarComoOPadrao() {
        assertEquals("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", SEGREDO_RFC);
    }

    @Test
    void deveAceitarOsCodigosDeExemploDoPadrao() {
        assertEquals(1, CodigoAutenticador.passoValido(SEGREDO_RFC, "287082", 59));
        assertEquals(37037036, CodigoAutenticador.passoValido(SEGREDO_RFC, "081804", 1111111109L));
        assertEquals(41152263, CodigoAutenticador.passoValido(SEGREDO_RFC, "005924", 1234567890L));
    }

    @Test
    void deveRecusarCodigoErradoOuMalFormado() {
        assertEquals(-1, CodigoAutenticador.passoValido(SEGREDO_RFC, "000000", 59));
        assertEquals(-1, CodigoAutenticador.passoValido(SEGREDO_RFC, "28708", 59));
        assertEquals(-1, CodigoAutenticador.passoValido(SEGREDO_RFC, null, 59));
    }

    @Test
    void deveGerarSegredoQueFunciona() {
        String segredo = CodigoAutenticador.gerarSegredo();

        assertEquals(32, segredo.length());
        assertEquals(1000, CodigoAutenticador.passoValido(
                segredo, CodigoAutenticador.codigoDoPasso(segredo, 1000), 30_000));
    }
}
