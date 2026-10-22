package com.trustmesh.alert;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class AlertScheduler {

    private final AlertService alertService;
    private final Clock clock;

    @Scheduled(cron = "${trustmesh.alerts.cron}", zone = "${trustmesh.timezone}")
    public void run() {
        alertService.generateInvoiceAlerts(LocalDate.now(clock));
    }
}
