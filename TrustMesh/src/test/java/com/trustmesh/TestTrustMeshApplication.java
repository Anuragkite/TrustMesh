package com.trustmesh;

import org.springframework.boot.SpringApplication;

public class TestTrustMeshApplication {

	public static void main(String[] args) {
		SpringApplication.from(TrustMeshApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
