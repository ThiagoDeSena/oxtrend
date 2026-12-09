package br.com.oxtrend.api.modules.identidade.service;

import br.com.oxtrend.api.modules.identidade.dto.LoginRequest;
import br.com.oxtrend.api.modules.identidade.dto.LoginResponse;
import br.com.oxtrend.api.modules.identidade.dto.TrocarSenhaRequest;
import br.com.oxtrend.api.modules.identidade.dto.UsuarioAutenticadoResponse;
import br.com.oxtrend.api.modules.identidade.entity.Usuario;
import br.com.oxtrend.api.modules.identidade.repository.UsuarioRepository;
import br.com.oxtrend.api.security.AuthenticatedUser;
import br.com.oxtrend.api.security.JwtService;
import br.com.oxtrend.api.security.TenantContext;
import br.com.oxtrend.api.shared.exception.BusinessRuleException;
import br.com.oxtrend.api.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public LoginResponse login(LoginRequest request) {
        String emailNormalizado = request.email().trim().toLowerCase();

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(emailNormalizado, request.senha())
        );

        AuthenticatedUser user = (AuthenticatedUser) authentication.getPrincipal();
        String token = jwtService.generateToken(user);

        return LoginResponse.bearer(
                token,
                jwtService.getExpirationSeconds(),
                UsuarioAutenticadoResponse.from(user)
        );
    }

    @Transactional
    public LoginResponse trocarSenha(TrocarSenhaRequest request) {
        AuthenticatedUser currentUser = TenantContext.getCurrentUser();

        Usuario usuario = usuarioRepository.findByEmail(currentUser.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário autenticado não encontrado."));

        if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenhaHash())) {
            throw new BusinessRuleException("A senha atual informada está incorreta.");
        }

        if (request.novaSenha().equals(request.senhaAtual())) {
            throw new BusinessRuleException("A nova senha deve ser diferente da senha atual.");
        }

        usuario.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
        usuario.setPrecisaTrocarSenha(false);
        usuarioRepository.save(usuario);

        AuthenticatedUser updatedUser = AuthenticatedUser.from(usuario);
        String newToken = jwtService.generateToken(updatedUser);

        return LoginResponse.bearer(
                newToken,
                jwtService.getExpirationSeconds(),
                UsuarioAutenticadoResponse.from(updatedUser)
        );
    }

    public UsuarioAutenticadoResponse me() {
        return UsuarioAutenticadoResponse.from(TenantContext.getCurrentUser());
    }
}
