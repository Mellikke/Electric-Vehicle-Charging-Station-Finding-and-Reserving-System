package com.example.backend.controller.api;

import com.example.backend.dto.operator.UpdateUnitRequest;
import com.example.backend.dto.reservation.ReservationResponse;
import com.example.backend.dto.station.StationDetailResponse;
import com.example.backend.dto.station.UnitResponse;
import com.example.backend.entity.User;
import com.example.backend.service.OperatorService;
import com.example.backend.service.ReservationService;
import com.example.backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/operator")
public class OperatorApiController {

    private final OperatorService operatorService;
    private final ReservationService reservationService;
    private final UserService userService;

    public OperatorApiController(OperatorService operatorService,
                                 ReservationService reservationService,
                                 UserService userService) {
        this.operatorService = operatorService;
        this.reservationService = reservationService;
        this.userService = userService;
    }

    @GetMapping("/stations")
    public List<StationDetailResponse> myStations(@AuthenticationPrincipal UserDetails principal) {
        return operatorService.getOperatorStations(currentUser(principal));
    }

    @PutMapping("/units/{id}")
    public UnitResponse updateUnit(@AuthenticationPrincipal UserDetails principal,
                                   @PathVariable Long id,
                                   @Valid @RequestBody UpdateUnitRequest request) {
        return operatorService.updateUnit(currentUser(principal), id, request);
    }

    @GetMapping("/reservations")
    public List<ReservationResponse> reservations(@AuthenticationPrincipal UserDetails principal) {
        return reservationService.getOperatorReservations(currentUser(principal));
    }

    @PostMapping("/reservations/{id}/approve")
    public ReservationResponse approve(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id) {
        return reservationService.approve(currentUser(principal), id);
    }

    @PostMapping("/reservations/{id}/reject")
    public ReservationResponse reject(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id) {
        return reservationService.reject(currentUser(principal), id);
    }

    private User currentUser(UserDetails principal) {
        return userService.getByEmail(principal.getUsername());
    }
}
