package com.example.equipment.maintenance;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.example.equipment.events.EquipmentOffboardedEvent;
import com.example.equipment.events.EquipmentPoolOffboardedEvent;
import com.example.equipment.events.MaintenanceScheduledEvent;
import com.example.equipment.reservation.ReservationImpactService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class MaintenanceEventListener {

    private final ReservationImpactService impactService;

    @Async("taskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleMaintenance(MaintenanceScheduledEvent event) {

        impactService.assessMaintenanceImpact(event);
    }

    @Async("taskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOffboarding(EquipmentOffboardedEvent event) {

        impactService.assessOffboardingImpact(event);
    }

    @Async("taskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePoolOffboarding(EquipmentPoolOffboardedEvent event) {

        impactService.assessPoolOffboardingImpact(event);
    }

}
