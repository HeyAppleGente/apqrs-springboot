package com.apqrs.config;

import com.apqrs.security.LegacyPasswordEncoder;
import com.apqrs.security.LoginFailureHandler;
import com.apqrs.security.UsuarioDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Reglas de seguridad de TODA la aplicación en un solo lugar.
 * Reemplaza las comprobaciones "if (usuario == null) redirect..." que había repetidas en cada servlet y JSP.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new LegacyPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(UsuarioDetailsService usuarios, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(usuarios);
        provider.setPasswordEncoder(encoder);
        provider.setUserDetailsPasswordService(usuarios); // migra contraseñas viejas a BCrypt
        return provider;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, DaoAuthenticationProvider provider,
                                           LoginFailureHandler failureHandler) throws Exception {
        http
            .authenticationProvider(provider)
            .authorizeHttpRequests(auth -> auth
                // Páginas públicas
                .requestMatchers("/css/**", "/js/**", "/images/**", "/favicon.ico", "/error", "/login", "/registro", "/recuperar/**").permitAll()
                // Por rol
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/residente/**").hasRole("RESIDENTE")
                // Todo lo demás exige haber iniciado sesión
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler((request, response, authentication) -> {
                    boolean admin = authentication.getAuthorities().stream()
                            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
                    response.sendRedirect(request.getContextPath() + (admin ? "/admin" : "/residente"));
                })
                .failureHandler(failureHandler)
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")               // se llama con POST (protegido con CSRF)
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll());
        return http.build();
    }
}
