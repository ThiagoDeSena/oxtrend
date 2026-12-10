package br.com.oxtrend.api.modules.identidade.service;

import br.com.oxtrend.api.modules.identidade.dto.UsuarioCreateRequest;
import br.com.oxtrend.api.modules.identidade.dto.UsuarioResponse;
import br.com.oxtrend.api.modules.identidade.entity.Empresa;
import br.com.oxtrend.api.modules.identidade.entity.Setor;
import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import br.com.oxtrend.api.modules.identidade.enums.RoleUsuario;
import br.com.oxtrend.api.modules.identidade.repository.EmpresaRepository;
import br.com.oxtrend.api.modules.identidade.repository.SetorRepository;
import br.com.oxtrend.api.modules.identidade.repository.UsuarioRepository;
import br.com.oxtrend.api.security.TenantContext;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
import br.com.oxtrend.api.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final EmpresaRepository empresaRepository;
    private final SetorRepository setorRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UsuarioResponse criar(UsuarioCreateRequest request) {
        boolean callerIsSuperAdmin = TenantContext.isSuperAdmin();

        if (!callerIsSuperAdmin && request.role() == RoleUsuario.SUPER_ADMIN) {
            throw new AccessDeniedException("Apenas SUPER_ADMIN pode criar outro SUPER_ADMIN.");
        }

        String emailNormalizado = request.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new BusinessRuleException("Já existe um usuário cadastrado com este e-mail.");
        }

        Empresa empresa = null;
        Setor setor = null;

        if (request.role() == RoleUsuario.SUPER_ADMIN) {
            if (request.empresaId() != null || request.setorId() != null) {
                throw new BusinessRuleException("Usuário SUPER_ADMIN não deve possuir empresa ou setor vinculado.");
            }
        } else {
            UUID empresaId = resolverEmpresaId(request.empresaId());
            empresa = empresaRepository.findById(empresaId)
                    .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada."));

            if (!empresa.isAtivo()) {
                throw new BusinessRuleException("Não é possível criar usuário em uma empresa inativa.");
            }

            if (request.setorId() != null) {
                setor = setorRepository.findByIdAndEmpresaId(request.setorId(), empresaId)
                        .orElseThrow(() -> new BusinessRuleException("Setor não encontrado para a empresa informada."));
                if (!setor.isAtivo()) {
                    throw new BusinessRuleException("Não é possível vincular usuário a um setor inativo.");
                }
            }
        }

        Usuario usuario = Usuario.builder()
                .empresa(empresa)
                .setor(setor)
                .nome(request.nome().trim())
                .email(emailNormalizado)
                .telefoneE164(request.telefoneE164() != null && !request.telefoneE164().isBlank()
                        ? request.telefoneE164().trim()
                        : null)
                .senhaHash(passwordEncoder.encode(request.senhaTemporaria()))
                .role(request.role())
                .recebeAlertas(request.recebeAlertas())
                .precisaTrocarSenha(true)
                .ativo(true)
                .build();

        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarAtivos(UUID empresaIdParam) {
        UUID empresaId = resolverEmpresaId(empresaIdParam);
        return usuarioRepository.findAllByEmpresaIdAndAtivoTrue(empresaId)
                .stream()
                .map(UsuarioResponse::from)
                .toList();
    }

    @Transactional
    public void desativar(UUID id) {
        if (TenantContext.getUsuarioId().equals(id)) {
            throw new BusinessRuleException("Você não pode desativar o seu próprio usuário.");
        }

        Usuario usuario = TenantContext.isSuperAdmin()
                ? usuarioRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."))
                : usuarioRepository.findByIdAndEmpresaId(id, TenantContext.requireEmpresaId())
                        .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));

        usuario.setAtivo(false);
        usuarioRepository.save(usuario);
    }

    private UUID resolverEmpresaId(UUID empresaIdInformado) {
        if (TenantContext.isSuperAdmin()) {
            if (empresaIdInformado == null) {
                throw new BusinessRuleException("SUPER_ADMIN deve informar o empresaId para esta operação.");
            }
            return empresaIdInformado;
        }
        return TenantContext.requireEmpresaId();
    }
}
