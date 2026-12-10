package br.com.oxtrend.api.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

public final class TenantContext {

    private TenantContext() {
    }

    public static AuthenticatedUser getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            throw new AccessDeniedException("Usuário autenticado não encontrado no contexto de segurança.");
        }
        return user;
    }

    public static UUID getUsuarioId() {
        return getCurrentUser().getId();
    }

    public static UUID getEmpresaId() {
        return getCurrentUser().getEmpresaId();
    }

    public static UUID requireEmpresaId() {
        UUID empresaId = getCurrentUser().getEmpresaId();
        if (empresaId == null) {
            throw new AccessDeniedException("Esta operação requer vínculo com uma empresa (tenant).");
        }
        return empresaId;
    }

    public static UUID getSetorId() {
        return getCurrentUser().getSetorId();
    }

    public static boolean isSuperAdmin() {
        return getCurrentUser().isSuperAdmin();
    }
}
