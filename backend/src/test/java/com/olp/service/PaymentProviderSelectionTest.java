package com.olp.service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.web.client.RestTemplateAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentProviderSelectionTest {
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(RestTemplateAutoConfiguration.class))
            .withUserConfiguration(RazorpayGatewayClient.class, PaymentWebhookSignature.class,
                    RazorpayApiGateway.class, RazorpayWebhookSignature.class);

    @Test
    void simulatorIsTheDefault() {
        context.run(c -> {
            assertThat(c).hasSingleBean(PaymentGateway.class).hasSingleBean(PaymentWebhookAuthenticator.class);
            assertThat(c.getBean(PaymentGateway.class).isLive()).isFalse();
        });
    }

    @Test
    void razorpayReplacesTheSimulator() {
        context.withPropertyValues("payments.provider=razorpay", "payments.razorpay.key-id=rzp_test_unit",
                "payments.razorpay.key-secret=unit", "payments.razorpay.webhook-secret=unit").run(c -> {
            assertThat(c).hasSingleBean(PaymentGateway.class).hasSingleBean(PaymentWebhookAuthenticator.class);
            assertThat(c.getBean(PaymentGateway.class).isLive()).isTrue();
        });
    }

    @Test
    void razorpayWithoutKeysFailsToStart() {
        context.withPropertyValues("payments.provider=razorpay").run(c -> assertThat(c).hasFailed());
    }
}
