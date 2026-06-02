package com.sri;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableCaching
@EnableAsync
public class SriVerificadorApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(SriVerificadorApplication.class, args);

        String port = context.getEnvironment().getProperty("server.port", "8080");
        String contextPath = context.getEnvironment().getProperty("server.servlet.context-path", "");
        String baseUrl = "http://localhost:" + port + contextPath;

        System.out.println("\n====================================================");
        System.out.println(" SRI Verificador iniciado correctamente");
        System.out.println("====================================================");
        System.out.println(" Backend/API: " + baseUrl);
        System.out.println(" Health:      " + baseUrl + "/verificador/health");
        System.out.println(" Ejemplo RUC: " + baseUrl + "/verificador/contribuyente/existe?ruc=0102030405001");
        System.out.println(" Ejemplo vehículo: " + baseUrl + "/verificador/vehiculo?placa=ABC1234");
        System.out.println("====================================================\n");
    }
}
