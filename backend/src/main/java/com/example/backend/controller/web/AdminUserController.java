package com.example.backend.controller.web;

import com.example.backend.entity.Role;
import com.example.backend.entity.Station;
import com.example.backend.entity.User;
import com.example.backend.repository.StationRepository;
import com.example.backend.service.UserService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserService userService;
    private final StationRepository stationRepository;

    public AdminUserController(UserService userService, StationRepository stationRepository) {
        this.userService = userService;
        this.stationRepository = stationRepository;
    }

    @GetMapping
    public String list(Model model) {
        List<Station> freeStations = stationRepository.findByOperatorIsNullOrderByCityAscNameAsc();

        List<String> freeCities = freeStations.stream()
                .map(Station::getCity)
                .filter(city -> city != null && !city.isBlank())
                .distinct()
                .sorted()
                .toList();

        Map<Long, String> operatorStations = new HashMap<>();
        for (Station station : stationRepository.findAll()) {
            User operator = station.getOperator();
            if (operator != null) {
                String label = station.getName()
                        + (station.getCity() != null && !station.getCity().isBlank() ? " (" + station.getCity() + ")" : "");
                operatorStations.merge(operator.getId(), label, (a, b) -> a + ", " + b);
            }
        }

        model.addAttribute("users", userService.findAll());
        model.addAttribute("assignableRoles", List.of(Role.USER, Role.OPERATOR));
        model.addAttribute("freeStations", freeStations);
        model.addAttribute("freeCities", freeCities);
        model.addAttribute("operatorStations", operatorStations);
        return "admin/users";
    }

    @PostMapping
    public String create(@RequestParam String name,
                         @RequestParam String surname,
                         @RequestParam String email,
                         @RequestParam String password,
                         @RequestParam Role role,
                         @RequestParam(required = false) Long stationId,
                         RedirectAttributes redirectAttributes) {
        try {
            userService.createUser(name, surname, email, password, role, stationId);
            redirectAttributes.addFlashAttribute("successMessage", email + " eklendi.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable Long id,
                             @RequestParam Role role,
                             RedirectAttributes redirectAttributes) {
        try {
            userService.changeRole(id, role);
            redirectAttributes.addFlashAttribute("successMessage", "Rol güncellendi.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            userService.deleteUser(id);
            redirectAttributes.addFlashAttribute("successMessage", "Kullanıcı silindi.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Bu kullanıcının rezervasyon, yorum ya da istasyon kaydı olduğu için silinemiyor.");
        }
        return "redirect:/admin/users";
    }
}