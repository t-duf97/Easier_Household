package be.duft.easier_household.api.dtos.request;

import be.duft.easier_household.dl.enums.IntegrationProvider;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class DeviceIntegrationRequest {

    private IntegrationProvider provider;
    private String externalDeviceId;
}
