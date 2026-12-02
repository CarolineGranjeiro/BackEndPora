
package com.inspecao.inspecao_dormentes.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "importacoes_csv")
public class ImportacaoCsv {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "nome_arquivo", nullable = false, length = 255)
    private String nomeArquivo;

    @Column(name = "data_importacao", nullable = false, updatable = false)
    private LocalDateTime dataImportacao;

    @Column(name = "hash_arquivo", nullable = false,
            unique = true, length = 64, columnDefinition = "CHAR(64)")
    private String hashArquivo;

    @Column(name = "origem", nullable = false, length = 50)
    private String origem;

    @Column(name = "total_registros", nullable = false)
    private Integer totalRegistros;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    public ImportacaoCsv() {
    }

    public ImportacaoCsv(
            String nomeArquivo,
            String hashArquivo,
            String origem,
            Integer totalRegistros,
            Usuario usuario) {

        this.nomeArquivo = nomeArquivo;
        this.hashArquivo = hashArquivo;
        this.origem = origem;
        this.totalRegistros = totalRegistros;
        this.usuario = usuario;
    }

    @PrePersist
    protected void onCreate() {

        if (dataImportacao == null) {
            dataImportacao = LocalDateTime.now();
        }

        if (origem == null || origem.isBlank()) {
            origem = "COREMOTION";
        }
    }

    public Integer getId() {
        return id;
    }

    public String getNomeArquivo() {
        return nomeArquivo;
    }

    public void setNomeArquivo(String nomeArquivo) {
        this.nomeArquivo = nomeArquivo;
    }

    public LocalDateTime getDataImportacao() {
        return dataImportacao;
    }

    public String getHashArquivo() {
        return hashArquivo;
    }

    public void setHashArquivo(String hashArquivo) {
        this.hashArquivo = hashArquivo;
    }

    public String getOrigem() {
        return origem;
    }

    public void setOrigem(String origem) {
        this.origem = origem;
    }

    public Integer getTotalRegistros() {
        return totalRegistros;
    }

    public void setTotalRegistros(Integer totalRegistros) {
        this.totalRegistros = totalRegistros;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }
}
