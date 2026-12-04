package br.com.nonetpsp.backend.config.security;

import br.com.nonetpsp.backend.repository.UsuarioRepository;
import br.com.nonetpsp.backend.service.SegundoFatorService;
import br.com.nonetpsp.backend.service.TentativasSenhaService;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.savedrequest.NullRequestCache;

import java.io.IOException;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            UsuarioRepository usuarioRepository,
            SegundoFatorService segundoFatorService,
            TentativasSenhaService tentativasSenhaService) throws Exception {

        http
                .csrf(csrf -> csrf.spa())
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/api/auth/entrar")
                        .usernameParameter("identificador")
                        .passwordParameter("senha")
                        .successHandler((request, response, authentication) -> {
                            HttpSession sessao = request.getSession();
                            SegundoFatorSessao.recomecar(sessao);
                            Long id = Long.valueOf(authentication.getName());
                            tentativasSenhaService.zerar(id);

                            if (segundoFatorService.computadorLembrado(
                                    id, SegundoFatorSessao.tokenDoComputador(request))) {
                                sessao.setAttribute(SegundoFatorSessao.CONFIRMADO, id);
                            }

                            response.setStatus(HttpStatus.NO_CONTENT.value());
                        })
                        .failureHandler((request, response, exception) -> {
                            if (exception instanceof AccountStatusException) {
                                response.setStatus(HttpStatus.LOCKED.value());
                                return;
                            }

                            if (exception instanceof UsernameNotFoundException) {
                                responderErro(response, "Usuário não encontrado.");
                                return;
                            }

                            if (!(exception instanceof BadCredentialsException)) {
                                response.setStatus(HttpStatus.UNAUTHORIZED.value());
                                return;
                            }

                            TentativasSenhaService.SenhaErrada resultado =
                                    tentativasSenhaService.registrarSenhaErrada(
                                            request.getParameter("identificador"));

                            if (resultado.contaBloqueada()) {
                                response.setStatus(HttpStatus.LOCKED.value());
                                return;
                            }

                            responderErro(response, resultado.mensagem());
                        })
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/api/auth/sair")
                        .logoutSuccessHandler(
                                new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .requestCache(cache -> cache
                        .requestCache(new NullRequestCache()))
                .addFilterAfter(
                        new ContaAtivaFilter(usuarioRepository),
                        AnonymousAuthenticationFilter.class)
                .addFilterAfter(
                        new SenhaProvisoriaFilter(usuarioRepository),
                        ContaAtivaFilter.class)
                .addFilterAfter(
                        new SegundoFatorFilter(),
                        SenhaProvisoriaFilter.class);

        return http.build();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(
            UsuarioDetailsService usuarioDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(usuarioDetailsService);

        provider.setPasswordEncoder(passwordEncoder);
        provider.setHideUserNotFoundExceptions(false);
        provider.setPreAuthenticationChecks(usuario -> {
        });
        provider.setPostAuthenticationChecks(new AccountStatusUserDetailsChecker());

        return provider;
    }

    private static void responderErro(HttpServletResponse response, String mensagem)
            throws IOException {

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"erro\": \"" + mensagem + "\"}");
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
