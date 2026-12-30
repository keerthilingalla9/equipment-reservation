package com.example.equipment.maintenance;

import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;

import com.example.equipment.events.EquipmentOffboardedEvent;
import com.example.equipment.events.MaintenanceScheduledEvent;
import com.example.equipment.reservation.ReservationImpactService;

class MaintenanceEventListenerTest {
    private final ReservationImpactService impactService = mock(ReservationImpactService.class);
    private final MaintenanceEventListener listener = new MaintenanceEventListener(impactService);

    @Test
    void maintenanceEventIsDelegatedToImpactAssessment() {
        var event = new MaintenanceScheduledEvent(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), Instant.now(), Instant.now().plusSeconds(3600));
        listener.handleMaintenance(event);
        verify(impactService).assessMaintenanceImpact(event);
    }

    @Test
    void offboardingEventIsDelegatedToImpactAssessment() {
        var event = new EquipmentOffboardedEvent(UUID.randomUUID(), UUID.randomUUID(), Instant.now());
        listener.handleOffboarding(event);
        verify(impactService).assessOffboardingImpact(event);
    }

    @Test
    void handlersAreAsyncAndRunOnlyAfterTransactionCommit() throws Exception {
        var maintenance = MaintenanceEventListener.class.getMethod(
                "handleMaintenance", MaintenanceScheduledEvent.class);
        var offboarding = MaintenanceEventListener.class.getMethod(
                "handleOffboarding", EquipmentOffboardedEvent.class);

        assert maintenance.isAnnotationPresent(Async.class);
        assert offboarding.isAnnotationPresent(Async.class);
        assert maintenance.getAnnotation(TransactionalEventListener.class).phase()
                == TransactionPhase.AFTER_COMMIT;
        assert offboarding.getAnnotation(TransactionalEventListener.class).phase()
                == TransactionPhase.AFTER_COMMIT;
    }
}
