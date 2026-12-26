package com.example.backend.service;

import com.example.backend.entity.ChargingType;
import com.example.backend.entity.ChargingUnits;
import com.example.backend.entity.Role;
import com.example.backend.entity.Station;
import com.example.backend.entity.UnitStatus;
import com.example.backend.entity.User;
import com.example.backend.repository.ChargingUnitsRepository;
import com.example.backend.repository.StationRepository;
import com.example.backend.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Collator;
import java.util.List;
import java.util.Locale;

@Service
public class UserService {

    private static final BigDecimal DEFAULT_PRICE_AC = new BigDecimal("8.00");
    private static final BigDecimal DEFAULT_PRICE_DC = new BigDecimal("12.00");

    private static final Collator TR_COLLATOR = Collator.getInstance(Locale.forLanguageTag("tr"));

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final StationRepository stationRepository;
    private final ChargingUnitsRepository chargingUnitsRepository;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       StationRepository stationRepository,
                       ChargingUnitsRepository chargingUnitsRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.stationRepository = stationRepository;
        this.chargingUnitsRepository = chargingUnitsRepository;
    }

    public List<User> findAll() {
        List<User> users = userRepository.findAll();
        users.sort((a, b) -> TR_COLLATOR.compare(
                a.getName() + " " + a.getSurname(),
                b.getName() + " " + b.getSurname()));
        return users;
    }

    @Transactional
    public User createUser(String name, String surname, String email, String rawPassword,
                           Role role, Long stationId) {
        if (role == Role.ADMIN) {
            throw new IllegalArgumentException("Admin rolü atanamaz.");
        }
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Bu e-posta adresi zaten kayıtlı.");
        }

        Station station = null;
        if (role == Role.OPERATOR) {
            if (stationId == null) {
                throw new IllegalArgumentException("İşletmeci için bir istasyon seçilmelidir.");
            }
            station = stationRepository.findById(stationId)
                    .orElseThrow(() -> new IllegalArgumentException("İstasyon bulunamadı."));
            if (station.getOperator() != null) {
                throw new IllegalArgumentException("Bu istasyonun zaten bir işletmecisi var.");
            }
        }

        User user = new User();
        user.setName(name);
        user.setSurname(surname);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        userRepository.save(user);

        if (station != null) {
            station.setOperator(user);
            for (ChargingUnits unit : chargingUnitsRepository.findByStation(station)) {
                if (unit.getPricePerKwh() == null) {
                    unit.setPricePerKwh(defaultPrice(unit));
                }
                unit.setStatus(UnitStatus.AVAILABLE);
            }
            stationRepository.save(station);
        }
        return user;
    }

    private BigDecimal defaultPrice(ChargingUnits unit) {
        return unit.getConnectorType().getChargingType() == ChargingType.DC
                ? DEFAULT_PRICE_DC
                : DEFAULT_PRICE_AC;
    }

    @Transactional
    public void changeRole(Long userId, Role newRole) {
        if (newRole == Role.ADMIN) {
            throw new IllegalArgumentException("Admin rolü atanamaz.");
        }
        User user = findUser(userId);
        if (user.getRole() == Role.ADMIN) {
            throw new IllegalArgumentException("Admin hesabının rolü değiştirilemez.");
        }

        if (user.getRole() == Role.OPERATOR && newRole == Role.USER) {
            for (Station station : stationRepository.findByOperator(user)) {
                station.setOperator(null);
                stationRepository.save(station);
            }
        }

        user.setRole(newRole);
        userRepository.save(user);
    }

    @Transactional
    public void deleteUser(Long userId) {
        User user = findUser(userId);
        if (user.getRole() == Role.ADMIN) {
            throw new IllegalArgumentException("Admin hesabı silinemez.");
        }
        if (user.getRole() == Role.OPERATOR) {
            for (Station station : stationRepository.findByOperator(user)) {
                station.setOperator(null);
                for (ChargingUnits unit : chargingUnitsRepository.findByStation(station)) {
                    unit.setStatus(UnitStatus.OUT_OF_SERVICE);
                }
                stationRepository.save(station);
            }
        }
        userRepository.delete(user);
    }

    @Transactional
    public User updateProfile(User user, String name, String surname) {
        user.setName(name.trim());
        user.setSurname(surname.trim());
        return userRepository.save(user);
    }

    @Transactional
    public void changePassword(User user, String currentPassword, String newPassword) {
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("Mevcut şifreniz hatalı.");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    public User getByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Kullanıcı bulunamadı."));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Kullanıcı bulunamadı."));
    }
}