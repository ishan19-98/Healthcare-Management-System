package com;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableDiscoveryClient
public class HealthcareApiGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(HealthcareApiGatewayApplication.class, args);
		System.err.println("Healthcare Api Gateway Service Up at port 8080");
	}

	@Bean
	public RouteLocator myCustomerLocator(RouteLocatorBuilder builder,
			@Value("${gateway.patient.url:http://localhost:8181}") String patientUrl,
			@Value("${gateway.doctor.url:http://localhost:8282}") String doctorUrl,
			@Value("${gateway.appointment.url:http://localhost:8383}") String appointmentUrl,
			@Value("${gateway.billing.url:http://localhost:8484}") String billingUrl) {
		return builder.
				routes().route(r->r.path("/patients/**").and().method("GET","PUT","DELETE","POST").
						filters(f->f.addRequestParameter("msg", "Welcome")).uri(patientUrl)).
				route(r->r.path("/doctors/**").and().method("GET","POST","PUT","DELETE").filters(f->f.addResponseHeader("res-key", "res-value")).
										uri(doctorUrl)).
				route(r->r.path("/appointments/**").and().method("GET","POST","PUT","DELETE").filters(f->f.addResponseHeader("res-key", "res-value")).
						uri(appointmentUrl)).route(r->r.path("/slots/**").and().method("GET","POST","PUT","DELETE").filters(f->f.addResponseHeader("res-key", "res-value")).
								uri(appointmentUrl)).route(r->r.path("/billing/**").and().method("GET","POST","PUT","DELETE").filters(f->f.addResponseHeader("res-key", "res-value")).
								uri(billingUrl)).
				build();
	}
}
