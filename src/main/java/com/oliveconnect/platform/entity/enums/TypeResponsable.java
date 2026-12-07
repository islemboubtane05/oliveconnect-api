// TypeResponsable.java
package com.oliveconnect.platform.entity.enums;
// Spécialisation métier (4 valeurs) servant de discriminant MongoDB pour instancier la bonne sous-classe via le Motif Polymorphe
public enum TypeResponsable {
    RESPONSABLE_COLLECTE,
    CHEF_EQUIPE,
    RESPONSABLE_LOGISTIQUE,
    RESPONSABLE_PRESSOIR
}