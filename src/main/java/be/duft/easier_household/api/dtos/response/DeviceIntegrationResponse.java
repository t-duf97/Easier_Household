package be.duft.easier_household.api.dtos.response;

import be.duft.easier_household.dl.enums.IntegrationProvider;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter @Setter
public class DeviceIntegrationResponse {

    private Long id;
    private Long deviceId;
    private String deviceName;
    private IntegrationProvider provider;
    private String externalDeviceId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
