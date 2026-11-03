package be.duft.easier_household.dl.entities;

import be.duft.easier_household.dl.enums.IntegrationProvider;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@NoArgsConstructor
@EqualsAndHashCode(exclude = {"device"}, callSuper = false)
@ToString(exclude = {"device"})
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_integration_provider_external_id", columnNames = {"provider", "external_device_id"}))
public class DeviceIntegration extends BaseEntity {

    @Getter @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private IntegrationProvider provider;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="device_id", nullable = false, unique = true)
    @Getter @Setter
    private Device device;

    @Getter @Setter
    @Column(nullable = false)
    private String externalDeviceId;

    @Getter @Setter
    @Column(nullable = true)
    private String credentialsRef;
    // Pareil. ici c'est plutot les login/token pour utiliser l'api mais aucune idée de comment procéder.

    @Getter @Setter
    @Column(nullable = true)
    private String extraConfig;

    //Configuration nécessaire supplémentaire selon l'appareil. A voir selon l'intégration

}
