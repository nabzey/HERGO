package com.hergo.backend.util;

import com.hergo.backend.entity.enums.*;
import com.hergo.backend.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnumParserTest {

    @Test
    @DisplayName("Les libellés français du front sont convertis en statuts")
    void parsesFrenchLabels() {
        assertThat(EnumParser.logementStatus("publié")).isEqualTo(LogementStatus.PUBLIE);
        assertThat(EnumParser.logementStatus("en attente")).isEqualTo(LogementStatus.EN_ATTENTE);
        assertThat(EnumParser.reservationStatus("confirmée")).isEqualTo(ReservationStatus.CONFIRME);
        assertThat(EnumParser.reservationStatus("ANNULE")).isEqualTo(ReservationStatus.ANNULE);
        assertThat(EnumParser.role("Hôte")).isEqualTo(Role.HOTE);
        assertThat(EnumParser.userStatus("suspendu")).isEqualTo(UserStatus.SUSPENDU);
    }

    @Test
    @DisplayName("Une valeur inconnue provoque une erreur métier (400)")
    void rejectsUnknownValues() {
        assertThatThrownBy(() -> EnumParser.reservationStatus("PAYE")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> EnumParser.role(null)).isInstanceOf(BusinessException.class);
    }
}
