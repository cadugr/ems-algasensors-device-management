package com.cadugr.algasensors.device.management.api.controller;

import com.cadugr.algasensors.device.management.api.client.SensorMonitoringClient;
import com.cadugr.algasensors.device.management.api.client.SensorMonitoringClientBadGatewayException;
import com.cadugr.algasensors.device.management.api.model.SensorMonitoringOutput;
import com.cadugr.algasensors.device.management.common.IdGenerator;
import com.cadugr.algasensors.device.management.domain.model.Sensor;
import com.cadugr.algasensors.device.management.domain.model.SensorId;
import com.cadugr.algasensors.device.management.domain.repository.SensorRepository;
import io.hypersistence.tsid.TSID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.nio.channels.ClosedChannelException;
import java.time.OffsetDateTime;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:sensor-controller-test;CASE_INSENSITIVE_IDENTIFIERS=TRUE")
@AutoConfigureMockMvc
class SensorControllerTest {

    private static final String VALID_INPUT = """
            {
              "name": "Sensor novo",
              "ip": "10.0.0.2",
              "location": "Cozinha",
              "protocol": "MQTT",
              "model": "X2"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SensorRepository sensorRepository;

    @MockitoBean
    private SensorMonitoringClient sensorMonitoringClient;

    private Sensor existing;

    @BeforeEach
    void setUp() {
        sensorRepository.deleteAll();
        existing = sensorRepository.saveAndFlush(Sensor.builder()
                .id(new SensorId(IdGenerator.generateTSID()))
                .name("Sensor antigo")
                .ip("10.0.0.1")
                .location("Sala")
                .protocol("HTTP")
                .model("X1")
                .enabled(true)
                .build());
    }

    @Test
    void shouldUpdateSensor() throws Exception {
        mockMvc.perform(put("/api/sensors/{id}", existing.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_INPUT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(existing.getId().toString()))
                .andExpect(jsonPath("$.name").value("Sensor novo"))
                .andExpect(jsonPath("$.enabled").value(true));

        Sensor expected = Sensor.builder()
                .id(existing.getId())
                .name("Sensor novo")
                .ip("10.0.0.2")
                .location("Cozinha")
                .protocol("MQTT")
                .model("X2")
                .enabled(true)
                .build();
        assertThat(sensorRepository.findAll()).containsExactly(expected);
        verifyNoInteractions(sensorMonitoringClient);
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingMissingSensor() throws Exception {
        mockMvc.perform(put("/api/sensors/{id}", IdGenerator.generateTSID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_INPUT))
                .andExpect(status().isNotFound());

        assertThat(sensorRepository.findAll()).containsExactly(existing);
    }

    @ParameterizedTest
    @ValueSource(strings = {"name", "ip", "location", "protocol", "model"})
    void shouldRejectUpdateWithoutRequiredField(String field) throws Exception {
        String input = VALID_INPUT.replaceFirst("\"" + field + "\": \"[^\"]*\"", "\"" + field + "\": null");

        mockMvc.perform(put("/api/sensors/{id}", existing.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(input))
                .andExpect(status().isBadRequest());

        assertThat(sensorRepository.findAll()).containsExactly(existing);
    }

    @Test
    void shouldDeleteSensor() throws Exception {
        mockMvc.perform(delete("/api/sensors/{id}", existing.getId()))
                .andExpect(status().isNoContent());

        assertThat(sensorRepository.findAll()).isEmpty();
        verify(sensorMonitoringClient).disableMonitoring(existing.getId().getValue());
        verifyNoMoreInteractions(sensorMonitoringClient);
    }

    @Test
    void shouldReturnNotFoundWhenDeletingMissingSensor() throws Exception {
        mockMvc.perform(delete("/api/sensors/{id}", IdGenerator.generateTSID()))
                .andExpect(status().isNotFound());

        assertThat(sensorRepository.findAll()).containsExactly(existing);
        verifyNoInteractions(sensorMonitoringClient);
    }

    @Test
    void shouldEnableSensor() throws Exception {
        existing.setEnabled(false);
        sensorRepository.saveAndFlush(existing);

        mockMvc.perform(put("/api/sensors/{id}/enable", existing.getId()))
                .andExpect(status().isNoContent());

        existing.setEnabled(true);
        assertThat(sensorRepository.findAll()).containsExactly(existing);
        verify(sensorMonitoringClient).enableMonitoring(existing.getId().getValue());
        verifyNoMoreInteractions(sensorMonitoringClient);
    }

    @Test
    void shouldDisableSensor() throws Exception {
        mockMvc.perform(delete("/api/sensors/{id}/enable", existing.getId()))
                .andExpect(status().isNoContent());

        existing.setEnabled(false);
        assertThat(sensorRepository.findAll()).containsExactly(existing);
        verify(sensorMonitoringClient).disableMonitoring(existing.getId().getValue());
        verifyNoMoreInteractions(sensorMonitoringClient);
    }

    @Test
    void shouldReturnNotFoundWhenEnablingMissingSensor() throws Exception {
        mockMvc.perform(put("/api/sensors/{id}/enable", IdGenerator.generateTSID()))
                .andExpect(status().isNotFound());
        verifyNoInteractions(sensorMonitoringClient);
    }

    @Test
    void shouldReturnNotFoundWhenDisablingMissingSensor() throws Exception {
        mockMvc.perform(delete("/api/sensors/{id}/enable", IdGenerator.generateTSID()))
                .andExpect(status().isNotFound());

        assertThat(sensorRepository.findAll()).containsExactly(existing);
        verifyNoInteractions(sensorMonitoringClient);
    }

    @Test
    void shouldReturnBadGatewayWhenMonitoringServiceFails() throws Exception {
        TSID sensorId = existing.getId().getValue();
        doThrow(new SensorMonitoringClientBadGatewayException()).when(sensorMonitoringClient).enableMonitoring(sensorId);
        doThrow(new SensorMonitoringClientBadGatewayException()).when(sensorMonitoringClient).disableMonitoring(sensorId);

        mockMvc.perform(put("/api/sensors/{id}/enable", sensorId)).andExpect(status().isBadGateway());
        mockMvc.perform(delete("/api/sensors/{id}/enable", sensorId)).andExpect(status().isBadGateway());
        mockMvc.perform(delete("/api/sensors/{id}", sensorId)).andExpect(status().isBadGateway());
    }

    @Test
    void shouldDescribeBadGatewayError() throws Exception {
        TSID sensorId = existing.getId().getValue();
        doThrow(new SensorMonitoringClientBadGatewayException()).when(sensorMonitoringClient).enableMonitoring(sensorId);

        mockMvc.perform(put("/api/sensors/{id}/enable", sensorId))
                .andExpect(status().isBadGateway())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Bad gateway"))
                .andExpect(jsonPath("$.type").value("/errors/bad-gateway"));
    }

    @ParameterizedTest
    @MethodSource("connectionFailures")
    void shouldReturnGatewayTimeoutWhenMonitoringServiceIsUnreachable(IOException cause) throws Exception {
        TSID sensorId = existing.getId().getValue();
        doThrow(new ResourceAccessException("I/O error", cause)).when(sensorMonitoringClient).enableMonitoring(sensorId);

        mockMvc.perform(put("/api/sensors/{id}/enable", sensorId))
                .andExpect(status().isGatewayTimeout())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Gateway timeout"))
                .andExpect(jsonPath("$.type").value("/errors/gateway-timeout"));
    }

    @Test
    void shouldReturnSensorWithMonitoringDetail() throws Exception {
        TSID sensorId = existing.getId().getValue();
        when(sensorMonitoringClient.getDetail(sensorId)).thenReturn(SensorMonitoringOutput.builder()
                .id(sensorId)
                .lastTemperature(23.5)
                .updatedAt(OffsetDateTime.parse("2026-01-15T10:30:00Z"))
                .enabled(true)
                .build());

        mockMvc.perform(get("/api/sensors/{id}/detail", sensorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sensor.id").value(sensorId.toString()))
                .andExpect(jsonPath("$.sensor.name").value("Sensor antigo"))
                .andExpect(jsonPath("$.monitoring.id").value(sensorId.toString()))
                .andExpect(jsonPath("$.monitoring.lastTemperature").value(23.5))
                .andExpect(jsonPath("$.monitoring.updatedAt").value("2026-01-15T10:30:00Z"))
                .andExpect(jsonPath("$.monitoring.enabled").value(true));
    }

    @Test
    void shouldReturnNotFoundWhenDetailingMissingSensor() throws Exception {
        mockMvc.perform(get("/api/sensors/{id}/detail", IdGenerator.generateTSID()))
                .andExpect(status().isNotFound());

        verifyNoInteractions(sensorMonitoringClient);
    }

    @Test
    void shouldReturnBadGatewayWhenMonitoringDetailFails() throws Exception {
        TSID sensorId = existing.getId().getValue();
        when(sensorMonitoringClient.getDetail(sensorId)).thenThrow(new SensorMonitoringClientBadGatewayException());

        mockMvc.perform(get("/api/sensors/{id}/detail", sensorId))
                .andExpect(status().isBadGateway());
    }

    private static Stream<IOException> connectionFailures() {
        return Stream.of(
                new SocketTimeoutException("Read timed out"),
                new ConnectException("Connection refused"),
                new ClosedChannelException());
    }
}
