package br.com.nonetpsp.backend.service;

import br.com.nonetpsp.backend.entity.ComputadorLembrado;
import br.com.nonetpsp.backend.entity.Usuario;
import br.com.nonetpsp.backend.repository.ComputadorLembradoRepository;
import br.com.nonetpsp.backend.repository.UsuarioRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.NoSuchElementException;

@Service
public class SegundoFatorService {

    public static final int DIAS_LEMBRADO = 7;

    private static final String EMISSOR = "ÁRIA";
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final ComputadorLembradoRepository computadorLembradoRepository;

    public SegundoFatorService(
            UsuarioRepository usuarioRepository,
            ComputadorLembradoRepository computadorLembradoRepository) {

        this.usuarioRepository = usuarioRepository;
        this.computadorLembradoRepository = computadorLembradoRepository;
    }

    @Transactional(readOnly = true)
    public boolean configurado(Long id) {
        return buscar(id).isSegundoFatorConfigurado();
    }

    @Transactional(readOnly = true)
    public String endereco(Long id, String segredo) {
        Usuario usuario = buscar(id);

        if (usuario.isSegundoFatorConfigurado()) {
            throw new IllegalStateException(
                    "O segundo fator já está configurado.");
        }

        String conta = usuario.getEmail() != null
                ? usuario.getEmail()
                : usuario.getNomeUsuario();

        return "otpauth://totp/" + codificar(EMISSOR) + ":" + codificar(conta)
                + "?secret=" + segredo
                + "&issuer=" + codificar(EMISSOR)
                + "&algorithm=SHA1&digits=6&period=30";
    }

    @Transactional
    public void configurar(Long id, String segredoPendente, String codigo) {
        Usuario usuario = buscar(id);

        if (usuario.isSegundoFatorConfigurado()) {
            throw new IllegalStateException(
                    "O segundo fator já está configurado.");
        }

        if (segredoPendente == null) {
            throw new IllegalStateException(
                    "Gere o QR code antes de confirmar.");
        }

        long passo = CodigoAutenticador.passoValido(segredoPendente, codigo, agora());

        if (passo < 0) {
            throw new IllegalArgumentException("Código incorreto.");
        }

        usuario.setSegredoAutenticador(segredoPendente);
        usuario.setUltimoPassoAutenticador(passo);
        usuarioRepository.save(usuario);
    }

    @Transactional
    public void conferir(Long id, String codigo) {
        Usuario usuario = buscar(id);

        if (!usuario.isSegundoFatorConfigurado()) {
            throw new IllegalStateException(
                    "Configure o segundo fator primeiro.");
        }

        long passo = CodigoAutenticador.passoValido(
                usuario.getSegredoAutenticador(), codigo, agora());
        Long ultimoPasso = usuario.getUltimoPassoAutenticador();

        if (passo < 0 || (ultimoPasso != null && passo <= ultimoPasso)) {
            throw new IllegalArgumentException("Código incorreto.");
        }

        usuario.setUltimoPassoAutenticador(passo);
        usuarioRepository.save(usuario);
    }

    @Transactional
    public String lembrarComputador(Long id) {
        LocalDateTime agora = LocalDateTime.now();
        computadorLembradoRepository.deleteByExpiraEmBefore(agora);

        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        computadorLembradoRepository.save(new ComputadorLembrado(
                id, resumo(token), agora.plusDays(DIAS_LEMBRADO)));

        return token;
    }

    @Transactional(readOnly = true)
    public boolean computadorLembrado(Long id, String token) {
        if (token == null || token.isBlank()) {
            return false;
        }

        return usuarioRepository.findById(id)
                .filter(Usuario::isSegundoFatorConfigurado)
                .isPresent()
                && computadorLembradoRepository.existsByUsuarioIdAndTokenHashAndExpiraEmAfter(
                        id, resumo(token), LocalDateTime.now());
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException(
                        "Usuário não encontrado."));
    }

    private long agora() {
        return System.currentTimeMillis() / 1000;
    }

    private String codificar(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private String resumo(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Não foi possível guardar o computador.", e);
        }
    }
}
