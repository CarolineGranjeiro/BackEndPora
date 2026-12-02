package com.inspecao.inspecao_dormentes.service;

import com.inspecao.inspecao_dormentes.dto.UsuarioRequestDTO;
import com.inspecao.inspecao_dormentes.dto.UsuarioResponseDTO;
import com.inspecao.inspecao_dormentes.dto.LoginRequestDTO;
import com.inspecao.inspecao_dormentes.dto.LoginResponseDTO;
import com.inspecao.inspecao_dormentes.enums.PerfilUsuario;
import com.inspecao.inspecao_dormentes.model.Usuario;
import com.inspecao.inspecao_dormentes.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            org.springframework.security.crypto.password.PasswordEncoder passwordEncoder,
            TokenService tokenService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    public UsuarioResponseDTO cadastrar(UsuarioRequestDTO dto) {
        if (usuarioRepository.existsByEmail(dto.email())) {
            throw new IllegalArgumentException("E-mail já cadastrado.");
        }

        String senhaCriptografada = passwordEncoder.encode(dto.senha());

        // Cadastro público sempre cria como COMUM (impede auto-cadastro como ADMIN)
        Usuario novoUsuario = new Usuario(
                dto.nome(),
                dto.email(),
                senhaCriptografada,
                PerfilUsuario.COMUM
        );

        Usuario usuarioSalvo = usuarioRepository.save(novoUsuario);
        return new UsuarioResponseDTO(usuarioSalvo);
    }

    public List<UsuarioResponseDTO> listarTodos() {
        return usuarioRepository.findAll().stream()
                .map(UsuarioResponseDTO::new)
                .toList();
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public UsuarioResponseDTO buscarPorId(Integer id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado para o ID: " + id));
        return new UsuarioResponseDTO(usuario);
    }

    @org.springframework.transaction.annotation.Transactional
    public UsuarioResponseDTO atualizar(Integer id, com.inspecao.inspecao_dormentes.dto.UsuarioAtualizacaoDTO dto) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado para o ID: " + id));

        usuario.setNome(dto.nome());
        usuario.setPerfil(dto.perfil());

        return new UsuarioResponseDTO(usuarioRepository.save(usuario));
    }

    @org.springframework.transaction.annotation.Transactional
    public void eliminar(Integer id) {
        if (!usuarioRepository.existsById(id)) {
            throw new IllegalArgumentException("Usuário não encontrado para o ID: " + id);
        }
        usuarioRepository.deleteById(id);
    }

    // ==================== MÉTODOS DE RECUPERAÇÃO DE SENHA ====================

    @org.springframework.transaction.annotation.Transactional
    public String solicitarRecuperacao(String email) {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("E-mail não encontrado no sistema."));

        String token = java.util.UUID.randomUUID().toString();
        usuario.setTokenRecuperacao(token);
        usuario.setExpiracaoToken(java.time.LocalDateTime.now().plusMinutes(15));

        usuarioRepository.save(usuario);
        return token;
    }

    @org.springframework.transaction.annotation.Transactional
    public void redefinirSenha(String token, String novaSenha) {
        Usuario usuario = usuarioRepository.findByTokenRecuperacao(token)
                .orElseThrow(() -> new IllegalArgumentException("Token inválido ou não encontrado."));

        if (usuario.getExpiracaoToken() == null || java.time.LocalDateTime.now().isAfter(usuario.getExpiracaoToken())) {
            throw new IllegalArgumentException("Token expirado. Solicite uma nova recuperação.");
        }

        usuario.setSenha(passwordEncoder.encode(novaSenha));
        usuario.setTokenRecuperacao(null);
        usuario.setExpiracaoToken(null);

        usuarioRepository.save(usuario);
    }

    // ==================== MÉTODO DE AUTENTICAÇÃO / LOGIN ====================

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public LoginResponseDTO autenticar(LoginRequestDTO dto) {
        Usuario usuario = usuarioRepository.findByEmail(dto.email())
                .orElseThrow(() -> new IllegalArgumentException("E-mail ou senha inválidos."));

        if (!passwordEncoder.matches(dto.senha(), usuario.getSenha())) {
            throw new IllegalArgumentException("E-mail ou senha inválidos.");
        }

        String token = tokenService.gerarToken(usuario);

        return new LoginResponseDTO(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getPerfil(),
                token
        );
    }
}