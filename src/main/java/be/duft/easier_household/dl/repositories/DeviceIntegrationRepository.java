package be.duft.easier_household.dl.repositories;

import be.duft.easier_household.dl.entities.DeviceIntegration;
import be.duft.easier_household.dl.enums.IntegrationProvider;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;

@Repository
public interface DeviceIntegrationRepository extends BaseRepository<DeviceIntegration, Long> {

    Optional<DeviceIntegration> findByDevice_Id(Long deviceId);

    Optional<DeviceIntegration> findByProviderAndExternalDeviceId(IntegrationProvider provider, String externalDeviceId);

    void deleteByDevice_AssignedRoom_Household_Id(Long householdId);

    void deleteByDeviceIdIn(Collection<Long> deviceIds);
}
