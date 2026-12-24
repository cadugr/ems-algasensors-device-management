package com.cadugr.algasensors.device.management.api.client.impl;

import com.cadugr.algasensors.device.management.api.client.RestClientFactory;
import com.cadugr.algasensors.device.management.api.client.SensorMonitoringClient;
import com.cadugr.algasensors.device.management.api.client.SensorMonitoringClientBadGatewayException;
import io.hypersistence.tsid.TSID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class SensorMonitoringClientImplTest {

    private static final TSID SENSOR_ID = TSID.from("0SMA7Z97FMWMZ");
    private static final String ENABLE_URL = "http://localhost:8082/api/sensors/0SMA7Z97FMWMZ/monitoring/enable";

    private SensorMonitoringClient sensorMonitoringClient;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = spy(RestClient.builder());
        server = MockRestServiceServer.bindTo(builder).build();

        // Mantém o servidor simulado quando a RestClientFactory define a própria request factory
        doReturn(builder).when(builder).requestFactory(any(ClientHttpRequestFactory.class));
        sensorMonitoringClient = new SensorMonitoringClientImpl(new RestClientFactory(builder));
    }

    @Test
    void shouldEnableMonitoring() {
        server.expect(requestTo(ENABLE_URL))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withNoContent());

        sensorMonitoringClient.enableMonitoring(SENSOR_ID);

        server.verify();
    }

    @Test
    void shouldDisableMonitoring() {
        server.expect(requestTo(ENABLE_URL))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());

        sensorMonitoringClient.disableMonitoring(SENSOR_ID);

        server.verify();
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"UNPROCESSABLE_ENTITY", "INTERNAL_SERVER_ERROR"})
    void shouldThrowBadGatewayWhenEnablingFails(HttpStatus monitoringStatus) {
        server.expect(requestTo(ENABLE_URL)).andRespond(withStatus(monitoringStatus));

        assertThatThrownBy(() -> sensorMonitoringClient.enableMonitoring(SENSOR_ID))
                .isInstanceOf(SensorMonitoringClientBadGatewayException.class);
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"UNPROCESSABLE_ENTITY", "INTERNAL_SERVER_ERROR"})
    void shouldThrowBadGatewayWhenDisablingFails(HttpStatus monitoringStatus) {
        server.expect(requestTo(ENABLE_URL)).andRespond(withStatus(monitoringStatus));

        assertThatThrownBy(() -> sensorMonitoringClient.disableMonitoring(SENSOR_ID))
                .isInstanceOf(SensorMonitoringClientBadGatewayException.class);
    }
}
