package ma.upf.helpdesk.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI helpDeskOpenApi() {
        return new OpenAPI().info(new Info()
                .title("HelpDesk API")
                .description("Gestion des incidents informatiques : tickets, techniciens, commentaires et historique")
                .version("v1"));
    }
}
