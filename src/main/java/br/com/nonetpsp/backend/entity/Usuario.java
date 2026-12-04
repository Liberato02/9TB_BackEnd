package br.com.nonetpsp.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", nullable = false)
    private String nome;

    @Column(name = "email")
    private String email;

    @Column(name = "nome_usuario")
    private String nomeUsuario;

    @Column(name = "senha_hash", nullable = false)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "nivel_acesso", nullable = false)
    private NivelAcesso nivelAcesso;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "cargo_id")
    private Cargo cargo;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "usuario_setores",
            joinColumns = @JoinColumn(name = "usuario_id"),
            inverseJoinColumns = @JoinColumn(name = "setor_id"))
    private Set<Setor> setores = new HashSet<>();

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @Column(name = "bloqueado", nullable = false)
    private boolean bloqueado = false;

    @Column(name = "senhas_erradas", nullable = false)
    private int senhasErradas = 0;

    @Column(name = "senha_provisoria", nullable = false)
    private boolean senhaProvisoria = false;

    @Column(name = "segredo_autenticador")
    private String segredoAutenticador;

    @Column(name = "ultimo_passo_autenticador")
    private Long ultimoPassoAutenticador;

    @Column(name = "data_criacao", nullable = false, insertable = false, updatable = false)
    private LocalDateTime dataCriacao;

    public Usuario() {
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getNomeUsuario() {
        return nomeUsuario;
    }

    public void setNomeUsuario(String nomeUsuario) {
        this.nomeUsuario = nomeUsuario;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public void setSenhaHash(String senhaHash) {
        this.senhaHash = senhaHash;
    }

    public NivelAcesso getNivelAcesso() {
        return nivelAcesso;
    }

    public void setNivelAcesso(NivelAcesso nivelAcesso) {
        this.nivelAcesso = nivelAcesso;
    }

    public Cargo getCargo() {
        return cargo;
    }

    public void setCargo(Cargo cargo) {
        this.cargo = cargo;
    }

    public Set<Setor> getSetores() {
        return setores;
    }

    public void setSetores(Set<Setor> setores) {
        this.setores.clear();
        this.setores.addAll(setores);
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public boolean isBloqueado() {
        return bloqueado;
    }

    public void setBloqueado(boolean bloqueado) {
        this.bloqueado = bloqueado;
    }

    public int getSenhasErradas() {
        return senhasErradas;
    }

    public void setSenhasErradas(int senhasErradas) {
        this.senhasErradas = senhasErradas;
    }

    public boolean isSenhaProvisoria() {
        return senhaProvisoria;
    }

    public void setSenhaProvisoria(boolean senhaProvisoria) {
        this.senhaProvisoria = senhaProvisoria;
    }

    public String getSegredoAutenticador() {
        return segredoAutenticador;
    }

    public void setSegredoAutenticador(String segredoAutenticador) {
        this.segredoAutenticador = segredoAutenticador;
    }

    public Long getUltimoPassoAutenticador() {
        return ultimoPassoAutenticador;
    }

    public void setUltimoPassoAutenticador(Long ultimoPassoAutenticador) {
        this.ultimoPassoAutenticador = ultimoPassoAutenticador;
    }

    public boolean isSegundoFatorConfigurado() {
        return segredoAutenticador != null;
    }

    public boolean isLiberado() {
        return ativo && !bloqueado;
    }

    public LocalDateTime getDataCriacao() {
        return dataCriacao;
    }
}
