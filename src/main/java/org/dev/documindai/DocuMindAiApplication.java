package org.dev.documindai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class DocuMindAiApplication {

    public static void main(String[] args) {
        SpringApplication.run(DocuMindAiApplication.class, args);
    }

}
