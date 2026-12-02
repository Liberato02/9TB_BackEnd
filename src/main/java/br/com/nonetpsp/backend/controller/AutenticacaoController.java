package br.com.nonetpsp.backend.controller;

import br.com.nonetpsp.backend.dto.AlteracaoSenhaDTO;
import br.com.nonetpsp.backend.dto.NovaSenhaDTO;
import br.com.nonetpsp.backend.dto.UsuarioConectadoDTO;
import br.com.nonetpsp.backend.service.UsuarioService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.NoSuchElementException;

@RestController
public class AutenticacaoController {

    private final UsuarioService usuarioService;

    public AutenticacaoController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/api/auth/eu")
    public ResponseEntity<UsuarioConectadoDTO> eu(Authentication authentication) {

        return usuarioService.buscarAtivoPorId(conectado(authentication))
                .map(UsuarioConectadoDTO::de)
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
