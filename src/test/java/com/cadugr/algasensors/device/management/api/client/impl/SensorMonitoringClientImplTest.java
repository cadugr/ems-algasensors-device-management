package com.cadugr.algasensors.device.management.api.client.impl;

import com.cadugr.algasensors.device.management.api.client.SensorMonitoringClient;
import io.hypersistence.tsid.TSID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;

@RestClientTest(SensorMonitoringClientImpl.class)
class SensorMonitoringClientImplTest {

    private static final TSID SENSOR_ID = TSID.from("0SMA7Z97FMWMZ");
    private static final String ENABLE_URL = "http://localhost:8082/api/sensors/0SMA7Z97FMWMZ/monitoring/enable";

    @Autowired
    private SensorMonitoringClient sensorMonitoringClient;

    @Autowired
    private MockRestServiceServer server;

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

    @Test
    void shouldPropagateErrorFromMonitoringService() {
        server.expect(requestTo(ENABLE_URL)).andRespond(withServerError());

        assertThatThrownBy(() -> sensorMonitoringClient.enableMonitoring(SENSOR_ID))
                .isInstanceOf(HttpServerErrorException.class);
    }
}
