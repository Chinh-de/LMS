package com.lms;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.function.Supplier;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgresContainer() {
		return new PostgreSQLContainer(DockerImageName.parse("postgres:17.11-alpine"));
	}

	@Bean
	GenericContainer<?> minioContainer() {
		return new GenericContainer<>(DockerImageName.parse(
				"elestio/minio@sha256:25348a257f1ece1b192f25f6cd9854618fa86422ac87b494b5d4e629c556d4bd"))
				.withEnv("MINIO_ROOT_USER", "test-user")
				.withEnv("MINIO_ROOT_PASSWORD", "test-password")
				.withCommand("server", "/data")
				.withExposedPorts(9000)
				.waitingFor(Wait.forHttp("/minio/health/live").forPort(9000));
	}

	@Bean
	DynamicPropertyRegistrar storageProperties(
			@Qualifier("minioContainer") GenericContainer<?> minio) {
		return registry -> {
			Supplier<Object> url = () -> "http://" + minio.getHost() + ":" + minio.getMappedPort(9000);
			registry.add("lms.storage.endpoint", url);
			registry.add("lms.storage.public-endpoint", url);
			registry.add("lms.storage.access-key", () -> "test-user");
			registry.add("lms.storage.secret-key", () -> "test-password");
		};
	}

	@Bean
	@ServiceConnection(name = "redis")
	GenericContainer<?> redisContainer() {
		return new GenericContainer<>(DockerImageName.parse("redis:7.4.10-alpine")).withExposedPorts(6379);
	}

}
