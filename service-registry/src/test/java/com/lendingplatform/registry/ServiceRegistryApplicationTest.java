package com.lendingplatform.registry;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ServiceRegistryApplicationTest {

    @Test
    void contextLoadsWithEurekaServerEnabled(ApplicationContext context) {
        assertThat(context.containsBean("eurekaServerContext")).isTrue();
    }
}
