package br.com.nonetpsp.backend.config.security;

import br.com.nonetpsp.backend.repository.UsuarioRepository;
import br.com.nonetpsp.backend.service.SegundoFatorService;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.savedrequest.NullRequestCache;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            UsuarioRepository usuarioRepository,
            SegundoFatorService segundoFatorService) throws Exception {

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

                            if (segundoFatorService.computadorLembrado(
                                    id, SegundoFatorSessao.tokenDoComputador(request))) {
                                sessao.setAttribute(SegundoFatorSessao.CONFIRMADO, id);
                            }

                            response.setStatus(HttpStatus.NO_CONTENT.value());
                        })
                        .failureHandler((request, response, exception) ->
                                response.setStatus(exception instanceof AccountStatusException
                                        ? HttpStatus.LOCKED.value()
                                        : HttpStatus.UNAUTHORIZED.value()))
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
        provider.setPreAuthenticationChecks(usuario -> {
        });
        provider.setPostAuthenticationChecks(new AccountStatusUserDetailsChecker());

        return provider;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
