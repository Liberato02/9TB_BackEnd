package br.com.nonetpsp.backend.controller;

import br.com.nonetpsp.backend.config.security.SegundoFatorSessao;
import br.com.nonetpsp.backend.dto.AlteracaoSenhaDTO;
import br.com.nonetpsp.backend.dto.CodigoSegundoFatorDTO;
import br.com.nonetpsp.backend.dto.ConfiguracaoSegundoFatorDTO;
import br.com.nonetpsp.backend.dto.NovaSenhaDTO;
import br.com.nonetpsp.backend.dto.UsuarioConectadoDTO;
import br.com.nonetpsp.backend.service.CodigoAutenticador;
import br.com.nonetpsp.backend.service.SegundoFatorService;
import br.com.nonetpsp.backend.service.UsuarioService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
public class AutenticacaoController {

    private static final int LIMITE_TENTATIVAS = 5;

    private final UsuarioService usuarioService;
    private final SegundoFatorService segundoFatorService;

    public AutenticacaoController(
            UsuarioService usuarioService,
            SegundoFatorService segundoFatorService) {

        this.usuarioService = usuarioService;
        this.segundoFatorService = segundoFatorService;
    }

    @GetMapping("/api/auth/eu")
    public ResponseEntity<UsuarioConectadoDTO> eu(
            Authentication authentication,
            HttpServletRequest request) {

        boolean confirmado = SegundoFatorSessao.confirmado(request, authentication.getName());

        return usuarioService.buscarAtivoPorId(conectado(authentication))
                .map(usuario -> UsuarioConectadoDTO.de(usuario, confirmado))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .build());
    }

    @PostMapping("/api/auth/senha-provisoria")
    public ResponseEntity<Void> trocarSenhaProvisoria(
            Authentication authentication,
            @RequestBody NovaSenhaDTO dados) {

        usuarioService.trocarSenhaProvisoria(conectado(authentication), dados.senha());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/auth/alterar-senha")
    public ResponseEntity<Void> alterarSenha(
            Authentication authentication,
            @RequestBody AlteracaoSenhaDTO dados) {

        usuarioService.alterarSenha(
                conectado(authentication), dados.senhaAtual(), dados.novaSenha());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/auth/segundo-fator/configurar")
    public ConfiguracaoSegundoFatorDTO configurarSegundoFator(
            Authentication authentication,
            HttpServletRequest request) {

        String segredo = CodigoAutenticador.gerarSegredo();
        String endereco = segundoFatorService.endereco(conectado(authentication), segredo);
        request.getSession().setAttribute(SegundoFatorSessao.SEGREDO_PENDENTE, segredo);

        return new ConfiguracaoSegundoFatorDTO(segredo, endereco);
    }

    @PostMapping("/api/auth/segundo-fator/confirmar")
    public ResponseEntity<?> confirmarSegundoFator(
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response,
            @RequestBody CodigoSegundoFatorDTO dados) {

        Long id = conectado(authentication);
        HttpSession sessao = request.getSession();

        try {
            if (segundoFatorService.configurado(id)) {
                segundoFatorService.conferir(id, dados.codigo());
            } else {
                segundoFatorService.configurar(id,
                        (String) sessao.getAttribute(SegundoFatorSessao.SEGREDO_PENDENTE),
                        dados.codigo());
            }
        } catch (IllegalArgumentException erro) {
            Integer anteriores = (Integer) sessao.getAttribute(SegundoFatorSessao.TENTATIVAS);
            int tentativas = anteriores == null ? 1 : anteriores + 1;

            if (tentativas >= LIMITE_TENTATIVAS) {
                sessao.invalidate();
                SecurityContextHolder.clearContext();
                return resposta(HttpStatus.UNAUTHORIZED,
                        "Muitas tentativas. Entre de novo com sua senha.");
            }

            sessao.setAttribute(SegundoFatorSessao.TENTATIVAS, tentativas);
            throw erro;
        }

        SegundoFatorSessao.recomecar(sessao);
        sessao.setAttribute(SegundoFatorSessao.CONFIRMADO, id);

        if (dados.lembrar()) {
            response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie
                    .from(SegundoFatorSessao.COOKIE_COMPUTADOR,
                            segundoFatorService.lembrarComputador(id))
                    .httpOnly(true)
                    .secure(request.isSecure())
                    .sameSite("Strict")
                    .path("/")
                    .maxAge(Duration.ofDays(SegundoFatorService.DIAS_LEMBRADO))
                    .build()
                    .toString());
        }

        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> tratarDadoInvalido(
            IllegalArgumentException erro) {

        return resposta(HttpStatus.BAD_REQUEST, erro.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> tratarConflito(
            IllegalStateException erro) {

        return resposta(HttpStatus.CONFLICT, erro.getMessage());
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> tratarNaoEncontrado(
            NoSuchElementException erro) {

        return resposta(HttpStatus.UNAUTHORIZED, erro.getMessage());
    }

    private Long conectado(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }

    private ResponseEntity<Map<String, String>> resposta(HttpStatus status, String mensagem) {
        return ResponseEntity
                .status(status)
                .body(Map.of("erro", mensagem));
    }
}
