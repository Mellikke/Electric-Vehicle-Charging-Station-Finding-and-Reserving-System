package com.example.backend.controller.web;

import com.example.backend.entity.Reservation;
import com.example.backend.entity.Role;
import com.example.backend.entity.Status;
import com.example.backend.repository.ChargingLogRepository;
import com.example.backend.repository.ReservationRepository;
import com.example.backend.repository.StationRepository;
import com.example.backend.repository.UserRepository;
import com.example.backend.service.StationImportService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final Map<String, double[]> CITIES = new LinkedHashMap<>();

    static {
        CITIES.put("İstanbul", new double[]{41.0082, 28.9784});
        CITIES.put("Ankara", new double[]{39.9334, 32.8597});
        CITIES.put("İzmir", new double[]{38.4237, 27.1428});
        CITIES.put("Bursa", new double[]{40.1828, 29.0665});
        CITIES.put("Antalya", new double[]{36.8969, 30.7133});
    }

    private final UserRepository userRepository;
    private final StationRepository stationRepository;
    private final StationImportService stationImportService;
    private final ChargingLogRepository chargingLogRepository;
    private final ReservationRepository reservationRepository;

    public AdminController(UserRepository userRepository,
                           StationRepository stationRepository,
                           StationImportService stationImportService,
                           ChargingLogRepository chargingLogRepository,
                           ReservationRepository reservationRepository) {
        this.userRepository = userRepository;
        this.stationRepository = stationRepository;
        this.stationImportService = stationImportService;
        this.chargingLogRepository = chargingLogRepository;
        this.reservationRepository = reservationRepository;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "admin/login";
    }

    @GetMapping
    public String dashboard(Model model, Authentication authentication) {
        model.addAttribute("adminEmail", authentication.getName());
        model.addAttribute("userCount", userRepository.countByRole(Role.USER));
        model.addAttribute("operatorCount", userRepository.countByRole(Role.OPERATOR));
        model.addAttribute("stationCount", stationRepository.count());
        model.addAttribute("cities", CITIES.keySet());
        return "admin/dashboard";
    }

    @GetMapping("/reservations")
    public String reservations(Model model) {
        List<Reservation> reservations = reservationRepository.findAllDetailed();

        Map<Status, Long> statusCounts = new LinkedHashMap<>();
        for (Status status : Status.values()) {
            statusCounts.put(status, 0L);
        }
        for (Reservation reservation : reservations) {
            statusCounts.merge(reservation.getStatus(), 1L, Long::sum);
        }

        model.addAttribute("reservations", reservations);
        model.addAttribute("statusCounts", statusCounts);
        model.addAttribute("statuses", Status.values());
        return "admin/reservations";
    }

    @GetMapping("/logs")
    public String logs(Model model) {
        model.addAttribute("logs", chargingLogRepository.findAllDetailed());
        return "admin/logs";
    }

    @PostMapping("/import")
    public String importStations(@RequestParam String city, RedirectAttributes redirectAttributes) {
        double[] coords = CITIES.get(city);
        if (coords == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Geçersiz şehir seçildi.");
            return "redirect:/admin";
        }

        try {
            StationImportService.ImportResult result =
                    stationImportService.importStations(city, coords[0], coords[1], 25, 100);
            redirectAttributes.addFlashAttribute("successMessage",
                    city + ": " + result.added() + " istasyon eklendi, "
                            + result.duplicates() + " tekrar kayıt elendi, "
                            + result.skipped() + " kayıt atlandı.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Open Charge Map'ten veri alınamadı: " + e.getMessage());
        }

        return "redirect:/admin";
    }
}