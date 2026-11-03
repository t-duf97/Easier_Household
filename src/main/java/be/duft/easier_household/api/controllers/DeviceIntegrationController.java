package be.duft.easier_household.api.controllers;

import be.duft.easier_household.api.dtos.request.DeviceIntegrationRequest;
import be.duft.easier_household.api.dtos.response.DeviceIntegrationResponse;
import be.duft.easier_household.bll.services.DeviceIntegrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class DeviceIntegrationController extends BaseController {

    private final DeviceIntegrationService deviceIntegrationService;

    @GetMapping("/devices/{deviceId}/integration")
    public ResponseEntity<DeviceIntegrationResponse> getIntegration(@PathVariable Long deviceId) {
        return ResponseEntity.ok(deviceIntegrationService.findByDeviceId(deviceId, getCurrentUserId()));
    }

    @PutMapping("/devices/{deviceId}/integration")
    public ResponseEntity<DeviceIntegrationResponse> linkIntegration(
            @PathVariable Long deviceId,
            @RequestBody DeviceIntegrationRequest request) {
        return ResponseEntity.ok(deviceIntegrationService.link(deviceId, request, getCurrentUserId()));
    }

    @DeleteMapping("/devices/{deviceId}/integration")
    public ResponseEntity<Void> unlinkIntegration(@PathVariable Long deviceId) {
        deviceIntegrationService.unlink(deviceId, getCurrentUserId());
        return ResponseEntity.noContent().build();
    }
}
