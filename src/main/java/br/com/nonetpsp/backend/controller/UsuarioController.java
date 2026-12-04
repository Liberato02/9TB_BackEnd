package br.com.nonetpsp.backend.controller;

import br.com.nonetpsp.backend.dto.CargoDTO;
import br.com.nonetpsp.backend.dto.NovaSenhaDTO;
import br.com.nonetpsp.backend.dto.SetorDTO;
import br.com.nonetpsp.backend.dto.UsuarioCadastroDTO;
import br.com.nonetpsp.backend.dto.UsuarioDTO;
import br.com.nonetpsp.backend.dto.UsuarioEdicaoDTO;
import br.com.nonetpsp.backend.service.UsuarioService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<UsuarioDTO> listar(Authentication authentication) {
        return usuarioService.listar(operador(authentication))
                .stream()
                .map(UsuarioDTO::de)
                .toList();
    }

    @GetMapping("/cargos")
    public List<CargoDTO> listarCargos(Authentication authentication) {
        return usuarioService.listarCargos(operador(authentication))
                .stream()
                .map(CargoDTO::de)
                .toList();
    }

    @GetMapping("/setores")
    public List<SetorDTO> listarSetores(Authentication authentication) {
        return usuarioService.listarSetores(operador(authentication))
                .stream()
                .map(SetorDTO::de)
                .toList();
    }

    @PostMapping
    public ResponseEntity<UsuarioDTO> cadastrar(
            Authentication authentication,
            @RequestBody UsuarioCadastroDTO dados) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(UsuarioDTO.de(usuarioService.cadastrar(
                        operador(authentication), dados)));
    }

    @PutMapping("/{id}")
    public UsuarioDTO editar(
            Authentication authentication,
            @PathVariable("id") Long id,
            @RequestBody UsuarioEdicaoDTO dados) {

        return UsuarioDTO.de(usuarioService.editar(
                operador(authentication), id, dados));
    }

    @PostMapping("/{id}/bloquear")
    public UsuarioDTO bloquear(
            Authentication authentication,
            @PathVariable("id") Long id) {

        return UsuarioDTO.de(usuarioService.bloquear(operador(authentication), id));
    }

    @PostMapping("/{id}/desbloquear")
    public UsuarioDTO desbloquear(
            Authentication authentication,
            @PathVariable("id") Long id) {

        return UsuarioDTO.de(usuarioService.desbloquear(operador(authentication), id));
    }

    @PostMapping("/{id}/desativar")
    public UsuarioDTO desativar(
            Authentication authentication,
            @PathVariable("id") Long id) {

        return UsuarioDTO.de(usuarioService.desativar(operador(authentication), id));
    }

    @PostMapping("/{id}/reativar")
    public UsuarioDTO reativar(
            Authentication authentication,
            @PathVariable("id") Long id) {

        return UsuarioDTO.de(usuarioService.reativar(operador(authentication), id));
    }

    @PostMapping("/{id}/redefinir-senha")
    public UsuarioDTO redefinirSenha(
            Authentication authentication,
            @PathVariable("id") Long id,
            @RequestBody NovaSenhaDTO dados) {

        return UsuarioDTO.de(usuarioService.redefinirSenha(
                operador(authentication), id, dados.senha()));
    }

    @PostMapping("/{id}/zerar-segundo-fator")
    public UsuarioDTO zerarSegundoFator(
            Authentication authentication,
            @PathVariable("id") Long id) {

        return UsuarioDTO.de(usuarioService.zerarSegundoFator(operador(authentication), id));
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

        return resposta(HttpStatus.NOT_FOUND, erro.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> tratarAcessoNegado(
            AccessDeniedException erro) {

        return resposta(HttpStatus.FORBIDDEN, erro.getMessage());
    }

    private Long operador(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }

    private ResponseEntity<Map<String, String>> resposta(HttpStatus status, String mensagem) {
        return ResponseEntity
                .status(status)
                .body(Map.of("erro", mensagem));
    }
}
