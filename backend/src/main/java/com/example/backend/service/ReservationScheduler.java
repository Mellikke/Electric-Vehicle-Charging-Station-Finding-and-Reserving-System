package com.example.backend.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ReservationScheduler {

    private final ReservationService reservationService;

    public ReservationScheduler(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @Scheduled(fixedRate = 60_000)
    public void updateReservationStatuses() {
        int noShows = reservationService.markNoShows();
        int expired = reservationService.expirePendingRequests();
        int completed = reservationService.autoCompleteFinished();

        if (noShows + expired + completed > 0) {
            log.info("Rezervasyon durumları güncellendi: {} gelinmedi, {} süresi dolan talep, {} otomatik tamamlandı.",
                    noShows, expired, completed);
        }
    }
}
