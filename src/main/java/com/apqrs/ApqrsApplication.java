package com.apqrs;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada. @SpringBootApplication activa tres cosas:
 *  - @Configuration: esta clase puede declarar beans.
 *  - @EnableAutoConfiguration: Spring configura Tomcat, JPA, Security... según las dependencias del pom.
 *  - @ComponentScan: busca @Controller, @Service, @Repository... en este paquete y los hijos.
 */
@SpringBootApplication
public class ApqrsApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApqrsApplication.class, args);
    }
}
