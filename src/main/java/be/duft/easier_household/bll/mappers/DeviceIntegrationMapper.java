package be.duft.easier_household.bll.mappers;

import be.duft.easier_household.api.dtos.response.DeviceIntegrationResponse;
import be.duft.easier_household.dl.entities.DeviceIntegration;
import org.springframework.stereotype.Component;

@Component
public class DeviceIntegrationMapper {

    public DeviceIntegrationResponse toResponse(DeviceIntegration integration) {
        DeviceIntegrationResponse response = new DeviceIntegrationResponse();
        response.setId(integration.getId());
        response.setDeviceId(integration.getDevice().getId());
        response.setDeviceName(integration.getDevice().getName());
        response.setProvider(integration.getProvider());
        response.setExternalDeviceId(integration.getExternalDeviceId());
        response.setCreatedAt(integration.getCreatedAt());
        response.setUpdatedAt(integration.getUpdatedAt());
        return response;
    }
}
