package com.cadugr.algasensors.device.management.api.client.impl;

import com.cadugr.algasensors.device.management.api.client.RestClientFactory;
import com.cadugr.algasensors.device.management.api.client.SensorMonitoringClient;
import com.cadugr.algasensors.device.management.api.client.SensorMonitoringClientBadGatewayException;
import com.cadugr.algasensors.device.management.api.config.jackson.TSIDJacksonConfig;
import com.cadugr.algasensors.device.management.api.model.SensorMonitoringOutput;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.hypersistence.tsid.TSID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@JsonTest
@Import(TSIDJacksonConfig.class)
class SensorMonitoringClientImplTest {

    private static final TSID SENSOR_ID = TSID.from("0SMA7Z97FMWMZ");
    private static final String MONITORING_URL = "http://localhost:8082/api/sensors/0SMA7Z97FMWMZ/monitoring";
    private static final String ENABLE_URL = MONITORING_URL + "/enable";

    @Autowired
    private ObjectMapper objectMapper;

    private SensorMonitoringClient sensorMonitoringClient;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = spy(RestClient.builder()
                .messageConverters(converters -> converters.addFirst(new MappingJackson2HttpMessageConverter(objectMapper))));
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

    @Test
    void shouldGetMonitoringDetail() {
        server.expect(requestTo(MONITORING_URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "id": "0SMA7Z97FMWMZ",
                          "lastTemperature": 23.5,
                          "updatedAt": "2026-01-15T10:30:00Z",
                          "enabled": true
                        }
                        """, MediaType.APPLICATION_JSON));

        SensorMonitoringOutput detail = sensorMonitoringClient.getDetail(SENSOR_ID);

        assertThat(detail).isEqualTo(SensorMonitoringOutput.builder()
                .id(SENSOR_ID)
                .lastTemperature(23.5)
                .updatedAt(OffsetDateTime.parse("2026-01-15T10:30:00Z"))
                .enabled(true)
                .build());
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"NOT_FOUND", "INTERNAL_SERVER_ERROR"})
    void shouldThrowBadGatewayWhenGettingDetailFails(HttpStatus monitoringStatus) {
        server.expect(requestTo(MONITORING_URL)).andRespond(withStatus(monitoringStatus));

        assertThatThrownBy(() -> sensorMonitoringClient.getDetail(SENSOR_ID))
                .isInstanceOf(SensorMonitoringClientBadGatewayException.class);
    }
}
