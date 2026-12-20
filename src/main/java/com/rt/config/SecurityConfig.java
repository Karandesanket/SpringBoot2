package com.rt.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.rt.SpringBoot2.user.repository.UserRepository;
import com.rt.security.JwtAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {
        http
                .csrf().disable()
                .httpBasic().disable()
                .formLogin().disable()
                .sessionManagement()
                    .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                .and()
                .authorizeRequests()
                    .antMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                    .antMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                    .antMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                    .antMatchers(HttpMethod.POST,
                            "/EmployeeRecord", "/MongoEmployee", "/send-message")
                        .hasAuthority("ROLE_ADMIN")
                    .antMatchers(HttpMethod.PUT,
                            "/EmployeeRecordUpdate", "/MongoEmployee/**")
                        .hasAuthority("ROLE_ADMIN")
                    .antMatchers(HttpMethod.DELETE,
                            "/EmployeeRecordDelete/**", "/MongoEmployee/**")
                        .hasAuthority("ROLE_ADMIN")
                    .antMatchers(HttpMethod.GET,
                            "/EmployeeRecordGetAll", "/EmployeeRecordGet/**",
                            "/EmployeeRecord/salary-range", "/MongoEmployee",
                            "/MongoEmployee/**")
                        .hasAnyAuthority("ROLE_USER", "ROLE_ADMIN")
                    .anyRequest().hasAnyAuthority("ROLE_USER", "ROLE_ADMIN")
                .and()
                .exceptionHandling()
                    .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                .and()
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterServletRegistration(
            JwtAuthenticationFilter jwtAuthenticationFilter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                new FilterRegistrationBean<>(jwtAuthenticationFilter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public UserDetailsService userDetailsService(
            UserRepository userRepository) {
        return username -> userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase(username, username)
                .map(user -> toUserDetails(user))
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }

    private UserDetails toUserDetails(com.rt.SpringBoot2.user.entity.User user) {
        return User.withUsername(user.getUsername())
                .password(user.getPassword())
                .authorities(user.getRole())
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}