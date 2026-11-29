package br.com.sgpj;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

import java.util.TimeZone;

@EnableAsync
@EnableScheduling
@EnableMethodSecurity
@SpringBootApplication
public class SgpjApplication {

	@PostConstruct
	public void init() {
		// Define o timezone padrao da JVM como UTC para garantir integridade e consistencia de logs e historico
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
	}

	public static void main(String[] args) {
		SpringApplication.run(SgpjApplication.class, args);
	}

}
