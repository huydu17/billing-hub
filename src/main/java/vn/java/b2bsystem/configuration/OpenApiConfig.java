package vn.java.b2bsystem.configuration;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        scheme = "bearer",
        description = "Nhập Access Token (JWT) lấy từ API /auth/login để xác thực các request được bảo vệ."
)
public class OpenApiConfig {

    @Value("${server.port:8081}")
    private String serverPort;

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("BillingHub - Enterprise B2B Billing & Invoicing SaaS API")
                        .version("1.0.0")
                        .description("Tài liệu đặc tả toàn diện hệ thống Quản lý Cước & Hóa đơn Doanh nghiệp B2B (Billing, Invoicing, Payment, Aging Debt, Dynamic RBAC Matrix & CRM Activity).")
                        .contact(new Contact()
                                .name("BillingHub Engineering Team")
                                .email("dev@billinghub.vn")
                                .url("https://billinghub.vn"))
                        .license(new License()
                                .name("Enterprise Proprietary License")
                                .url("https://billinghub.vn/terms")))
                .servers(List.of(
                        new Server().url("http://localhost:" + serverPort).description("Local Development Server")
                ))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}

