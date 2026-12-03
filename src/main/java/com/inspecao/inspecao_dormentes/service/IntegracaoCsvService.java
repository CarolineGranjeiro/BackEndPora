package com.inspecao.inspecao_dormentes.service;

import com.inspecao.inspecao_dormentes.dto.ImportacaoCsvResponseDTO;
import com.inspecao.inspecao_dormentes.model.Dormente;
import com.inspecao.inspecao_dormentes.model.ImportacaoCsv;
import com.inspecao.inspecao_dormentes.model.RegistroLeitura;
import com.inspecao.inspecao_dormentes.model.Usuario;
import com.inspecao.inspecao_dormentes.repository.DormenteRepository;
import com.inspecao.inspecao_dormentes.repository.ImportacaoCsvRepository;
import com.inspecao.inspecao_dormentes.repository.RegistroLeituraRepository;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.csv.DuplicateHeaderMode;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

@Service
public class IntegracaoCsvService {

    private static final String ORIGEM = "COREMOTION";

    private static final long TAMANHO_MAXIMO =
            5 * 1024 * 1024;

    private static final int LIMITE_REGISTROS = 50000;

    private final ImportacaoCsvRepository importacaoRepository;
    private final RegistroLeituraRepository registroRepository;
    private final DormenteRepository dormenteRepository;
    private final CodigoBarrasService codigoBarrasService;

    public IntegracaoCsvService(
            ImportacaoCsvRepository importacaoRepository,
            RegistroLeituraRepository registroRepository,
            DormenteRepository dormenteRepository,
            CodigoBarrasService codigoBarrasService
    ) {
        this.importacaoRepository = importacaoRepository;
        this.registroRepository = registroRepository;
        this.dormenteRepository = dormenteRepository;
        this.codigoBarrasService = codigoBarrasService;
    }

    @Transactional
    public ImportacaoCsvResponseDTO importar(
            MultipartFile arquivo,
            Usuario usuario
    ) {

        validarArquivo(arquivo);

        String nomeArquivo = obterNomeArquivo(arquivo);

        byte[] conteudo = lerArquivo(arquivo);

        String hashArquivo = calcularHash(conteudo);

        // Verifica se o arquivo já foi importado.
        Optional<ImportacaoCsv> existente =
                importacaoRepository.findByHashArquivo(hashArquivo);

        if (existente.isPresent()) {

            return montarResposta(
                    existente.get(),
                    true,
                    "Este arquivo já foi importado anteriormente."
            );
        }

        // Valida todo o CSV antes de salvar.
        List<RegistroCsv> registros = interpretarCsv(conteudo);

        ImportacaoCsv importacao = new ImportacaoCsv(
                nomeArquivo,
                hashArquivo,
                ORIGEM,
                registros.size(),
                usuario
        );

        importacao = importacaoRepository.save(importacao);

        List<RegistroLeitura> leituras = new ArrayList<>();

        // Evita consultar repetidamente o mesmo código no banco.
        Map<String, Optional<Dormente>> cacheDormentes =
                new HashMap<>();

        for (RegistroCsv registro : registros) {

            Optional<Dormente> dormenteEncontrado =
                    cacheDormentes.computeIfAbsent(
                            registro.codigoBarras(),
                            dormenteRepository::findByCodigoBarras
                    );

            Dormente dormente = dormenteEncontrado.orElse(null);

            RegistroLeitura leitura = new RegistroLeitura(
                    importacao,
                    dormente,
                    registro.ordem(),
                    registro.codigoBarras(),
                    registro.dadosAdicionais()
            );

            leituras.add(leitura);
        }

        registroRepository.saveAll(leituras);

        return montarResposta(
                importacao,
                false,
                "Arquivo CSV importado com sucesso."
        );
    }

    private void validarArquivo(MultipartFile arquivo) {

        if (arquivo == null || arquivo.isEmpty()) {

            throw new IllegalArgumentException(
                    "O arquivo CSV não pode estar vazio."
            );
        }

        if (arquivo.getSize() > TAMANHO_MAXIMO) {

            throw new IllegalArgumentException(
                    "O arquivo ultrapassa o limite de 5 MB."
            );
        }
    }

    private String obterNomeArquivo(MultipartFile arquivo) {

        String nome = arquivo.getOriginalFilename();

        if (nome == null || nome.isBlank()) {

            throw new IllegalArgumentException(
                    "O arquivo deve possuir um nome."
            );
        }

        // Remove possíveis caminhos enviados junto ao nome.
        nome = nome.replace('\\', '/');

        nome = nome.substring(nome.lastIndexOf('/') + 1);

        if (!nome.toLowerCase(Locale.ROOT).endsWith(".csv")) {

            throw new IllegalArgumentException(
                    "Somente arquivos CSV são permitidos."
            );
        }

        if (nome.length() > 255) {

            throw new IllegalArgumentException(
                    "O nome do arquivo ultrapassa 255 caracteres."
            );
        }

        return nome;
    }

    private byte[] lerArquivo(MultipartFile arquivo) {

        try {

            byte[] conteudo = arquivo.getBytes();

            if (conteudo.length > TAMANHO_MAXIMO) {

                throw new IllegalArgumentException(
                        "O arquivo ultrapassa o limite de 5 MB."
                );
            }

            return conteudo;

        } catch (IOException e) {

            throw new IllegalArgumentException(
                    "Não foi possível ler o arquivo CSV.", e
            );
        }
    }

    private String calcularHash(byte[] conteudo) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(conteudo);

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(
                    "Não foi possível calcular o hash do arquivo.", e
            );
        }
    }

    private String decodificarConteudo(byte[] conteudo) {

        try {

            String texto = StandardCharsets.UTF_8
                    .newDecoder()
                    .decode(ByteBuffer.wrap(conteudo))
                    .toString();

            // Remove BOM presente em alguns arquivos UTF-8.
            if (texto.startsWith("\uFEFF")) {

                texto = texto.substring(1);
            }

            return texto;

        } catch (IOException e) {

            throw new IllegalArgumentException(
                    "O CSV deve estar na codificação UTF-8.", e
            );
        }
    }

    private List<RegistroCsv> interpretarCsv(byte[] conteudo) {

        String texto = decodificarConteudo(conteudo);

        if (texto.isBlank()) {

            throw new IllegalArgumentException(
                    "O arquivo CSV não possui conteúdo."
            );
        }

        char separador = detectarSeparador(texto);

        CSVFormat formato = CSVFormat.DEFAULT.builder()
                .setDelimiter(separador)
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true)
                .setTrim(true)
                .setAllowMissingColumnNames(false)
                .setDuplicateHeaderMode(DuplicateHeaderMode.DISALLOW)
                .get();

        List<RegistroCsv> registros = new ArrayList<>();

        Set<Integer> ordensUtilizadas = new HashSet<>();

        try (
                StringReader reader = new StringReader(texto);
                CSVParser parser = formato.parse(reader)
        ) {

            Map<String, Integer> cabecalhos =
                    parser.getHeaderMap();

            if (!cabecalhos.containsKey("ordem")
                    || !cabecalhos.containsKey("codigo_barras")) {

                throw new IllegalArgumentException(
                        "O CSV deve possuir as colunas "
                                + "'ordem' e 'codigo_barras'."
                );
            }

            for (CSVRecord linha : parser) {

                if (registros.size() >= LIMITE_REGISTROS) {

                    throw new IllegalArgumentException(
                            "O arquivo ultrapassa o limite de "
                                    + LIMITE_REGISTROS + " registros."
                    );
                }

                long numeroRegistro = linha.getRecordNumber();

                if (!linha.isConsistent()) {

                    throw new IllegalArgumentException(
                            "Quantidade de colunas inválida no registro "
                                    + numeroRegistro + "."
                    );
                }

                Integer ordem = validarOrdem(
                        linha.get("ordem"),
                        numeroRegistro
                );

                if (!ordensUtilizadas.add(ordem)) {

                    throw new IllegalArgumentException(
                            "Ordem duplicada no CSV: " + ordem
                    );
                }

                String codigoBarras;

                try {

                    codigoBarras =
                            codigoBarrasService.validarCodigoBarras(
                                    linha.get("codigo_barras")
                            );

                } catch (IllegalArgumentException e) {

                    throw new IllegalArgumentException(
                            "Código de barras inválido no registro "
                                    + numeroRegistro + ": "
                                    + e.getMessage(), e
                    );
                }

                Map<String, String> dadosAdicionais =
                        new LinkedHashMap<>();

                for (String coluna : cabecalhos.keySet()) {

                    if (!coluna.equals("ordem")
                            && !coluna.equals("codigo_barras")) {

                        dadosAdicionais.put(
                                coluna,
                                linha.get(coluna)
                        );
                    }
                }

                registros.add(
                        new RegistroCsv(
                                ordem,
                                codigoBarras,
                                dadosAdicionais
                        )
                );
            }

        } catch (IOException | UncheckedIOException e) {

            throw new IllegalArgumentException(
                    "Não foi possível interpretar o arquivo CSV.", e
            );
        }

        return registros;
    }

    private char detectarSeparador(String texto) {

        String cabecalho = texto.lines()
                .filter(linha -> !linha.isBlank())
                .findFirst()
                .orElse("");

        if (cabecalho.contains(";")
                && !cabecalho.contains(",")) {

            return ';';
        }

        return ',';
    }

    private Integer validarOrdem(
            String valor,
            long numeroRegistro
    ) {

        try {

            int ordem = Integer.parseInt(valor);

            if (ordem <= 0) {

                throw new IllegalArgumentException(
                        "A ordem deve ser maior que zero no registro "
                                + numeroRegistro + "."
                );
            }

            return ordem;

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Ordem inválida no registro "
                            + numeroRegistro + ".", e
            );
        }
    }

    private ImportacaoCsvResponseDTO montarResposta(
            ImportacaoCsv importacao,
            boolean duplicada,
            String mensagem
    ) {

        long identificados =
                registroRepository
                        .countByImportacao_IdAndDormenteIsNotNull(
                                importacao.getId()
                        );

        long naoIdentificados =
                registroRepository
                        .countByImportacao_IdAndDormenteIsNull(
                                importacao.getId()
                        );

        return new ImportacaoCsvResponseDTO(
                importacao.getId(),
                importacao.getNomeArquivo(),
                importacao.getDataImportacao(),
                importacao.getOrigem(),
                importacao.getTotalRegistros(),
                identificados,
                naoIdentificados,
                duplicada,
                mensagem
        );
    }

    // Representação interna de um registro do CSV.
    private record RegistroCsv(
            Integer ordem,
            String codigoBarras,
            Map<String, String> dadosAdicionais
    ) {
    }
}