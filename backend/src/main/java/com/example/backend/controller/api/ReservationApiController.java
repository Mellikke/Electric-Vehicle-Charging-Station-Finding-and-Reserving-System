package com.example.backend.controller.api;

import com.example.backend.dto.reservation.ChargingLogResponse;
import com.example.backend.dto.reservation.CreateReservationRequest;
import com.example.backend.dto.reservation.ReservationResponse;
import com.example.backend.entity.User;
import com.example.backend.service.ReservationService;
import com.example.backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ReservationApiController {

    private final ReservationService reservationService;
    private final UserService userService;

    public ReservationApiController(ReservationService reservationService, UserService userService) {
        this.reservationService = reservationService;
        this.userService = userService;
    }

    @PostMapping("/reservations")
    public ResponseEntity<ReservationResponse> create(@AuthenticationPrincipal UserDetails principal,
                                                      @Valid @RequestBody CreateReservationRequest request) {
        ReservationResponse response = reservationService.create(currentUser(principal), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/reservations/my")
    public List<ReservationResponse> myReservations(@AuthenticationPrincipal UserDetails principal) {
        return reservationService.getUserReservations(currentUser(principal));
    }

    @PostMapping("/reservations/{id}/cancel")
    public ReservationResponse cancel(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id) {
        return reservationService.cancel(currentUser(principal), id);
    }

    @PostMapping("/reservations/{id}/check-in")
    public ReservationResponse checkIn(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id) {
        return reservationService.checkIn(currentUser(principal), id);
    }

    @PostMapping("/reservations/{id}/finish")
    public ReservationResponse finish(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id) {
        return reservationService.finish(currentUser(principal), id);
    }

    @GetMapping("/charging-logs/my")
    public List<ChargingLogResponse> myChargingLogs(@AuthenticationPrincipal UserDetails principal) {
        return reservationService.getUserChargingLogs(currentUser(principal));
    }

    private User currentUser(UserDetails principal) {
        return userService.getByEmail(principal.getUsername());
    }
}
