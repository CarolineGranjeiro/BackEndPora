
package com.inspecao.inspecao_dormentes.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

@Entity
@Table(
        name = "registros_leitura",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_importacao_ordem",
                        columnNames = {"importacao_id", "ordem"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_leitura_codigo",
                        columnList = "codigo_barras"
                )
        }
)
public class RegistroLeitura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "importacao_id", nullable = false)
    private ImportacaoCsv importacao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dormente_id")
    private Dormente dormente;

    @Column(name = "ordem", nullable = false)
    private Integer ordem;

    @Column(name = "codigo_barras", nullable = false, length = 13)
    private String codigoBarras;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "dados_adicionais", columnDefinition = "JSON")
    private Map<String, String> dadosAdicionais;

    public RegistroLeitura() {
    }

    public RegistroLeitura(
            ImportacaoCsv importacao,
            Dormente dormente,
            Integer ordem,
            String codigoBarras,
            Map<String, String> dadosAdicionais) {

        this.importacao = importacao;
        this.dormente = dormente;
        this.ordem = ordem;
        this.codigoBarras = codigoBarras;
        this.dadosAdicionais = dadosAdicionais;
    }

    public Integer getId() {
        return id;
    }

    public ImportacaoCsv getImportacao() {
        return importacao;
    }

    public void setImportacao(ImportacaoCsv importacao) {
        this.importacao = importacao;
    }

    public Dormente getDormente() {
        return dormente;
    }

    public void setDormente(Dormente dormente) {
        this.dormente = dormente;
    }

    public Integer getOrdem() {
        return ordem;
    }

    public void setOrdem(Integer ordem) {
        this.ordem = ordem;
    }

    public String getCodigoBarras() {
        return codigoBarras;
    }

    public void setCodigoBarras(String codigoBarras) {
        this.codigoBarras = codigoBarras;
    }

    public Map<String, String> getDadosAdicionais() {
        return dadosAdicionais;
    }

    public void setDadosAdicionais(
            Map<String, String> dadosAdicionais) {

        this.dadosAdicionais = dadosAdicionais;
    }
}
