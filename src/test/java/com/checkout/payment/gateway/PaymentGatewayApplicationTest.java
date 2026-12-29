package com.checkout.payment.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.UseMainMethod;
import org.springframework.context.ApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(useMainMethod = UseMainMethod.ALWAYS)
class PaymentGatewayApplicationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void whenApplicationStartsThenContextIsLoaded() {
        assertThat(applicationContext.getBean(PaymentGatewayApplication.class)).isNotNull();
    }

}
