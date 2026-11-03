package be.duft.easier_household.bll.services;

import be.duft.easier_household.api.dtos.request.DeviceIntegrationRequest;
import be.duft.easier_household.api.dtos.response.DeviceIntegrationResponse;
import be.duft.easier_household.bll.exceptions.InvalidRequestException;
import be.duft.easier_household.bll.exceptions.ResourceAlreadyExistsException;
import be.duft.easier_household.bll.exceptions.ResourceNotFoundException;
import be.duft.easier_household.bll.exceptions.UnauthorizedAccessException;
import be.duft.easier_household.bll.mappers.DeviceIntegrationMapper;
import be.duft.easier_household.dl.entities.Device;
import be.duft.easier_household.dl.entities.DeviceIntegration;
import be.duft.easier_household.dl.entities.HouseholdMember;
import be.duft.easier_household.dl.enums.IntegrationProvider;
import be.duft.easier_household.dl.enums.Role;
import be.duft.easier_household.dl.repositories.DeviceIntegrationRepository;
import be.duft.easier_household.dl.repositories.DeviceRepository;
import be.duft.easier_household.dl.repositories.HouseholdMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Lien entre un device de l'application et l'appareil réel qui le matérialise (un device a au plus un lien,
 * un appareil réel n'est lié qu'à un seul device). Lire le lien : membre du foyer ; le modifier : OWNER.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class DeviceIntegrationService {

    private static final Pattern IEEE_ADDRESS = Pattern.compile("0x[0-9a-f]{16}");
    private static final Pattern IPV4 = Pattern.compile(
            "((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)");

    private final DeviceRepository deviceRepository;
    private final DeviceIntegrationRepository deviceIntegrationRepository;
    private final HouseholdMemberRepository householdMemberRepository;
    private final DeviceIntegrationMapper deviceIntegrationMapper;

    @Transactional(readOnly = true)
    public DeviceIntegrationResponse findByDeviceId(Long deviceId, Long userId) {
        Device device = device(deviceId);
        member(device, userId);
        return deviceIntegrationRepository.findByDevice_Id(deviceId)
                .map(deviceIntegrationMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Device " + deviceId + " is not linked to a real device"));
    }

    /**
     * Crée le lien, ou le remplace si le device en avait déjà un.
     *
     * @throws InvalidRequestException si le fournisseur manque ou si l'identifiant n'a pas son format
     * @throws ResourceAlreadyExistsException si l'appareil réel est déjà lié à un autre device
     */
    public DeviceIntegrationResponse link(Long deviceId, DeviceIntegrationRequest request, Long userId) {
        Device device = device(deviceId);
        checkOwnership(device, userId);
        if (request.getProvider() == null) {
            throw new InvalidRequestException("provider is required");
        }
        String externalDeviceId = normalizedExternalId(request.getProvider(), request.getExternalDeviceId());

        deviceIntegrationRepository.findByProviderAndExternalDeviceId(request.getProvider(), externalDeviceId)
                .filter(existing -> !existing.getDevice().getId().equals(deviceId))
                .ifPresent(existing -> {
                    throw new ResourceAlreadyExistsException(
                            request.getProvider() + " device " + externalDeviceId + " is already linked to another device");
                });

        DeviceIntegration integration = deviceIntegrationRepository.findByDevice_Id(deviceId).orElseGet(() -> {
            DeviceIntegration created = new DeviceIntegration();
            created.setDevice(device);
            return created;
        });
        if (integration.getProvider() != request.getProvider()) {
            integration.setExtraConfig(null);
        }
        integration.setProvider(request.getProvider());
        integration.setExternalDeviceId(externalDeviceId);
        return deviceIntegrationMapper.toResponse(deviceIntegrationRepository.save(integration));
    }

    /** Retire le lien s'il existe : le device redevient purement logiciel. */
    public void unlink(Long deviceId, Long userId) {
        Device device = device(deviceId);
        checkOwnership(device, userId);
        deviceIntegrationRepository.findByDevice_Id(deviceId).ifPresent(deviceIntegrationRepository::delete);
    }

    private static String normalizedExternalId(IntegrationProvider provider, String raw) {
        String value = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        boolean valid = switch (provider) {
            case ZIGBEE2MQTT -> IEEE_ADDRESS.matcher(value).matches();
            case WIZ -> IPV4.matcher(value).matches();
        };
        if (!valid) {
            throw new InvalidRequestException(switch (provider) {
                case ZIGBEE2MQTT -> "externalDeviceId must be an IEEE address (0x followed by 16 hexadecimal digits)";
                case WIZ -> "externalDeviceId must be an IPv4 address";
            });
        }
        return value;
    }

    private Device device(Long deviceId) {
        return deviceRepository.findById(deviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Device not found: " + deviceId));
    }

    private HouseholdMember member(Device device, Long userId) {
        return householdMemberRepository
                .findByHouseholdIdAndUserId(device.getAssignedRoom().getHousehold().getId(), userId)
                .orElseThrow(() -> new UnauthorizedAccessException("User is not a member of this household"));
    }

    private void checkOwnership(Device device, Long userId) {
        if (member(device, userId).getRole() != Role.OWNER) {
            throw new UnauthorizedAccessException("You need to be the owner to do that.");
        }
    }
}
