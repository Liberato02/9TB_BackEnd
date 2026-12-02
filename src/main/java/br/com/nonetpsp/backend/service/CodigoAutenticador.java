package br.com.nonetpsp.backend.service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Locale;

public final class CodigoAutenticador {

    private static final String ALFABETO = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final long SEGUNDOS_POR_PASSO = 30;
    private static final int TAMANHO_SEGREDO = 20;

    private CodigoAutenticador() {
    }

    public static String gerarSegredo() {
        byte[] segredo = new byte[TAMANHO_SEGREDO];
        ALEATORIO.nextBytes(segredo);
        return codificar(segredo);
    }

    public static long passoValido(String segredo, String codigo, long segundos) {
        if (segredo == null || codigo == null || !codigo.matches("\\d{6}")) {
            return -1;
        }

        byte[] chave = decodificar(segredo);
        long atual = segundos / SEGUNDOS_POR_PASSO;

        for (long passo = atual - 1; passo <= atual + 1; passo++) {
            if (MessageDigest.isEqual(
                    calcular(chave, passo).getBytes(StandardCharsets.US_ASCII),
                    codigo.getBytes(StandardCharsets.US_ASCII))) {
                return passo;
            }
        }

        return -1;
    }

    public static String codigoDoPasso(String segredo, long passo) {
        return calcular(decodificar(segredo), passo);
    }

    static String calcular(byte[] chave, long passo) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(chave, "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(8).putLong(passo).array());

            int inicio = hash[hash.length - 1] & 0x0f;
            int numero = ((hash[inicio] & 0x7f) << 24)
                    | ((hash[inicio + 1] & 0xff) << 16)
                    | ((hash[inicio + 2] & 0xff) << 8)
                    | (hash[inicio + 3] & 0xff);

            return String.format(Locale.ROOT, "%06d", numero % 1_000_000);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Não foi possível calcular o código.", e);
        }
    }

    static String codificar(byte[] dados) {
        StringBuilder texto = new StringBuilder();
        int bits = 0;
        int acumulado = 0;

        for (byte dado : dados) {
            acumulado = (acumulado << 8) | (dado & 0xff);
            bits += 8;

            while (bits >= 5) {
                texto.append(ALFABETO.charAt((acumulado >> (bits - 5)) & 0x1f));
                bits -= 5;
            }
        }

        if (bits > 0) {
            texto.append(ALFABETO.charAt((acumulado << (5 - bits)) & 0x1f));
        }

        return texto.toString();
    }

    static byte[] decodificar(String texto) {
        ByteArrayOutputStream dados = new ByteArrayOutputStream();
        int bits = 0;
        int acumulado = 0;

        for (char letra : texto.toUpperCase(Locale.ROOT).toCharArray()) {
            int valor = ALFABETO.indexOf(letra);

            if (valor < 0) {
                continue;
            }

            acumulado = (acumulado << 5) | valor;
            bits += 5;

            if (bits >= 8) {
                dados.write((acumulado >> (bits - 8)) & 0xff);
                bits -= 8;
            }
        }

        return dados.toByteArray();
    }
}
