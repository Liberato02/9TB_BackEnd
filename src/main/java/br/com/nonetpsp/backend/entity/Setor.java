package br.com.nonetpsp.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "setores")
public class Setor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", nullable = false)
    private String nome;

    public Setor() {
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }
}
