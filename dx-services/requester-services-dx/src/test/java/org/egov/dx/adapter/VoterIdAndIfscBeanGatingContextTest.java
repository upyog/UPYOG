package org.egov.dx.adapter;

import org.egov.dx.adapter.vendor.ifsc.impl.RazorpayIfscGatewayAdapter;
import org.egov.dx.adapter.vendor.voterid.impl.EciVoterIdGatewayAdapter;
import org.egov.dx.adapter.vendor.voterid.impl.MockVoterIdGatewayAdapter;
import org.egov.dx.util.Configurations;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Spring context test verifying conditional bean gating for Voter ID adapters and unconditional
 * registration of the live IFSC adapter.
 */
class VoterIdAndIfscBeanGatingContextTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(Configurations.class);

    /** Verifies MockVoterIdGatewayAdapter loads exclusively when mock mode is enabled. */
    @Test
    void testVoterIdAdapterGating_WhenMockEnabled_LoadsMockAdapterOnly() {
        contextRunner
                .withUserConfiguration(MockVoterIdGatewayAdapter.class, EciVoterIdGatewayAdapter.class)
                .withPropertyValues(
                        "voterid.verification.mock.enabled=true",
                        "voterid.verification.mock.records.path=mock/voterid-mock-records.json"
                )
                .run(context -> {
                    assertThat(context).hasSingleBean(MockVoterIdGatewayAdapter.class);
                    assertThat(context).doesNotHaveBean(EciVoterIdGatewayAdapter.class);
                });
    }

    /** Verifies EciVoterIdGatewayAdapter loads exclusively when mock mode is disabled. */
    @Test
    void testVoterIdAdapterGating_WhenMockDisabled_LoadsLiveAdapterOnly() {
        contextRunner
                .withUserConfiguration(MockVoterIdGatewayAdapter.class, EciVoterIdGatewayAdapter.class)
                .withPropertyValues(
                        "voterid.verification.mock.enabled=false",
                        "voterid.verification.connect.timeout=5000",
                        "voterid.verification.read.timeout=10000",
                        "voterid.verification.base.url=https://api.sandbox.co.in/"
                )
                .run(context -> {
                    assertThat(context).hasSingleBean(EciVoterIdGatewayAdapter.class);
                    assertThat(context).doesNotHaveBean(MockVoterIdGatewayAdapter.class);
                });
    }

    /** Verifies RazorpayIfscGatewayAdapter loads unconditionally without mock toggle flags. */
    @Test
    void testIfscAdapter_LoadsLiveAdapterUnconditionally() {
        contextRunner
                .withUserConfiguration(RazorpayIfscGatewayAdapter.class)
                .withPropertyValues(
                        "ifsc.verification.connect.timeout=5000",
                        "ifsc.verification.read.timeout=10000",
                        "ifsc.verification.base.url=https://ifsc.razorpay.com/"
                )
                .run(context -> assertThat(context).hasSingleBean(RazorpayIfscGatewayAdapter.class));
    }
}
