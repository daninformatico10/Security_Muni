package cl.duoc.dsy1105.securitymuni.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ApiInfraConfig implements WebMvcConfigurer {

    @Bean
    public PasswordEncoder codificadorBcrypt() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public OpenAPI fichaOpenApiMuni() {
        return new OpenAPI().info(
                new Info()
                        .title("Security Muni — API REST Seguridad Comunal")
                        .version("1.0.0 — Hito 3 DSY1105")
                        .description("Backend externo en Docker con PostgreSQL para gestion CRUD de reportes vecinales y autenticacion cifrada con BCrypt (datos sinteticos/anonimizados).")
                        .contact(new Contact().name("Equipo Security Muni · Duoc UC"))
        );
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("*")
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }
}
