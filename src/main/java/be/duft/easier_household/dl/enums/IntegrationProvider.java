package be.duft.easier_household.dl.enums;

/**
 * Écosystème externe qui pilote un appareil réel.
 * <ul>
 *   <li>{@code ZIGBEE2MQTT} : identifiant = adresse IEEE ({@code 0x} + 16 chiffres hexadécimaux)</li>
 *   <li>{@code WIZ} : identifiant = adresse IPv4 de l'ampoule sur le réseau local</li>
 * </ul>
 */
public enum IntegrationProvider {
    ZIGBEE2MQTT,
    WIZ
}
