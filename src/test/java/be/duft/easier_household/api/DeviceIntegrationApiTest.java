package be.duft.easier_household.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DeviceIntegrationApiTest extends ApiIntegrationTest {

    private Account owner;
    private Account stranger;
    private Long householdId;
    private Long roomId;
    private Long plugId;
    private String ieee;

    @BeforeEach
    void setUp() throws Exception {
        owner = register();
        stranger = register();
        householdId = createdId(mockMvc.perform(as(owner, post("/households"), """
                {"name": "Maison", "timeZone": "Europe/Brussels"}
                """)).andReturn());
        roomId = createdId(mockMvc.perform(as(owner, post("/households/" + householdId + "/rooms"), """
                {"name": "Salon", "floor": 0, "type": "LIVING_ROOM"}
                """)).andReturn());
        plugId = device("Prise salon");
        ieee = "0x00124b00" + "%08x".formatted(plugId);
    }

    @Test
    void link_normalizesTheIeeeAddressAndCanBeReadBack() throws Exception {
        mockMvc.perform(as(owner, put("/devices/" + plugId + "/integration"), """
                        {"provider": "ZIGBEE2MQTT", "externalDeviceId": "  %s  "}
                        """.formatted(ieee.toUpperCase().replace("0X", "0x"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.deviceId").value(plugId))
                .andExpect(jsonPath("$.deviceName").value("Prise salon"))
                .andExpect(jsonPath("$.provider").value("ZIGBEE2MQTT"))
                .andExpect(jsonPath("$.externalDeviceId").value(ieee));

        mockMvc.perform(as(owner, get("/devices/" + plugId + "/integration")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.externalDeviceId").value(ieee));
    }

    @Test
    void relink_replacesTheExistingLink() throws Exception {
        Long linkId = createdId(mockMvc.perform(as(owner, put("/devices/" + plugId + "/integration"), zigbee(ieee)))
                .andExpect(status().isOk()).andReturn());

        mockMvc.perform(as(owner, put("/devices/" + plugId + "/integration"), zigbee(ieee)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(linkId));
        mockMvc.perform(as(owner, put("/devices/" + plugId + "/integration"), """
                        {"provider": "WIZ", "externalDeviceId": "192.168.1.42"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(linkId))
                .andExpect(jsonPath("$.provider").value("WIZ"))
                .andExpect(jsonPath("$.externalDeviceId").value("192.168.1.42"));
    }

    @Test
    void link_refusesInvalidBodies() throws Exception {
        for (String body : new String[]{
                "{\"externalDeviceId\": \"" + ieee + "\"}",
                "{\"provider\": \"ZIGBEE2MQTT\"}",
                "{\"provider\": \"ZIGBEE2MQTT\", \"externalDeviceId\": \"prise_salon\"}",
                "{\"provider\": \"ZIGBEE2MQTT\", \"externalDeviceId\": \"0x00124b00\"}",
                "{\"provider\": \"WIZ\", \"externalDeviceId\": \"192.168.1.300\"}",
                "{\"provider\": \"WIZ\", \"externalDeviceId\": \"" + ieee + "\"}",
                "{\"provider\": \"HUE\", \"externalDeviceId\": \"" + ieee + "\"}"}) {
            mockMvc.perform(as(owner, put("/devices/" + plugId + "/integration"), body))
                    .andExpect(status().isBadRequest());
        }
        mockMvc.perform(as(owner, get("/devices/" + plugId + "/integration")))
                .andExpect(status().isNotFound());
    }

    @Test
    void aRealDevice_canOnlyBeLinkedToOneDevice() throws Exception {
        Long otherPlugId = device("Prise cuisine");
        mockMvc.perform(as(owner, put("/devices/" + plugId + "/integration"), zigbee(ieee)))
                .andExpect(status().isOk());

        mockMvc.perform(as(owner, put("/devices/" + otherPlugId + "/integration"), zigbee(ieee)))
                .andExpect(status().isConflict());

        mockMvc.perform(as(owner, delete("/devices/" + plugId))).andExpect(status().isNoContent());
        mockMvc.perform(as(owner, put("/devices/" + otherPlugId + "/integration"), zigbee(ieee)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deviceId").value(otherPlugId));
    }

    @Test
    void unlink_isIdempotent() throws Exception {
        mockMvc.perform(as(owner, put("/devices/" + plugId + "/integration"), zigbee(ieee)))
                .andExpect(status().isOk());

        mockMvc.perform(as(owner, delete("/devices/" + plugId + "/integration"))).andExpect(status().isNoContent());
        mockMvc.perform(as(owner, get("/devices/" + plugId + "/integration"))).andExpect(status().isNotFound());
        mockMvc.perform(as(owner, delete("/devices/" + plugId + "/integration"))).andExpect(status().isNoContent());
        mockMvc.perform(as(owner, get("/devices/" + plugId))).andExpect(status().isOk());
    }

    @Test
    void stranger_cannotReadNorChangeTheLink() throws Exception {
        mockMvc.perform(as(owner, put("/devices/" + plugId + "/integration"), zigbee(ieee)))
                .andExpect(status().isOk());

        mockMvc.perform(as(stranger, get("/devices/" + plugId + "/integration"))).andExpect(status().isForbidden());
        mockMvc.perform(as(stranger, put("/devices/" + plugId + "/integration"), """
                {"provider": "WIZ", "externalDeviceId": "10.0.0.66"}
                """)).andExpect(status().isForbidden());
        mockMvc.perform(as(stranger, delete("/devices/" + plugId + "/integration"))).andExpect(status().isForbidden());
        mockMvc.perform(as(owner, get("/devices/999999999/integration"))).andExpect(status().isNotFound());

        mockMvc.perform(as(owner, get("/devices/" + plugId + "/integration")))
                .andExpect(jsonPath("$.provider").value("ZIGBEE2MQTT"))
                .andExpect(jsonPath("$.externalDeviceId").value(ieee));
    }

    @Test
    void deletingTheHousehold_removesItsLinks() throws Exception {
        mockMvc.perform(as(owner, put("/devices/" + plugId + "/integration"), zigbee(ieee)))
                .andExpect(status().isOk());

        mockMvc.perform(as(owner, delete("/households/" + householdId))).andExpect(status().isNoContent());
        mockMvc.perform(as(owner, get("/devices/" + plugId + "/integration"))).andExpect(status().isNotFound());
    }

    private Long device(String name) throws Exception {
        return createdId(mockMvc.perform(as(owner, post("/rooms/" + roomId + "/devices"), """
                {"name": "%s", "type": "SWITCH"}
                """.formatted(name))).andReturn());
    }

    private static String zigbee(String ieee) {
        return """
                {"provider": "ZIGBEE2MQTT", "externalDeviceId": "%s"}
                """.formatted(ieee);
    }
}
