package br.com.oxtrend.api.security;

import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import br.com.oxtrend.api.modules.identidade.enums.RoleUsuario;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Getter
public class AuthenticatedUser implements UserDetails {

    private final UUID id;
    private final UUID empresaId;
    private final UUID setorId;
    private final String nome;
    private final String email;
    private final String senhaHash;
    private final RoleUsuario role;
    private final boolean precisaTrocarSenha;
    private final boolean ativo;
    private final boolean empresaAtiva;

    private AuthenticatedUser(
            UUID id,
            UUID empresaId,
            UUID setorId,
            String nome,
            String email,
            String senhaHash,
            RoleUsuario role,
            boolean precisaTrocarSenha,
            boolean ativo,
            boolean empresaAtiva
    ) {
        this.id = id;
        this.empresaId = empresaId;
        this.setorId = setorId;
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.role = role;
        this.precisaTrocarSenha = precisaTrocarSenha;
        this.ativo = ativo;
        this.empresaAtiva = empresaAtiva;
    }

    public static AuthenticatedUser from(Usuario usuario) {
        UUID empId = usuario.getEmpresa() != null ? usuario.getEmpresa().getId() : null;
        // SUPER_ADMIN não possui empresa vinculada, logo considera empresaAtiva = true
        boolean empAtiva = usuario.getEmpresa() == null || usuario.getEmpresa().isAtivo();
        UUID setId = usuario.getSetor() != null ? usuario.getSetor().getId() : null;

        return new AuthenticatedUser(
                usuario.getId(),
                empId,
                setId,
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getSenhaHash(),
                usuario.getRole(),
                usuario.isPrecisaTrocarSenha(),
                usuario.isAtivo(),
                empAtiva
        );
    }

    public boolean isSuperAdmin() {
        return this.role == RoleUsuario.SUPER_ADMIN;
    }

    public boolean isAdminEmpresa() {
        return this.role == RoleUsuario.ADMIN_EMPRESA;
    }

    public boolean isOperador() {
        return this.role == RoleUsuario.OPERADOR;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return senhaHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return ativo && empresaAtiva;
    }
}
