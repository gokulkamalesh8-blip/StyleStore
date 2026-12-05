package com.example.stylestore.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/delivery")
public class DeliveryEstimateController {

    private static final Pattern INDIA_PIN = Pattern.compile("^[1-9][0-9]{5}$");
    private static final Set<String> METRO_PREFIXES = Set.of("11", "40", "56", "60", "50", "70");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("EEE, dd MMM");

    @GetMapping("/estimate")
    public ResponseEntity<Map<String, Object>> estimateByPin(@RequestParam("pinCode") String pinCode) {
        String clean = pinCode != null ? pinCode.trim() : "";
        if (!INDIA_PIN.matcher(clean).matches()) {
            throw new IllegalArgumentException("Please enter a valid 6-digit Indian PIN code (e.g. 400001).");
        }

        String prefix = clean.substring(0, 2);
        boolean metro = METRO_PREFIXES.contains(prefix);
        int minDays = metro ? 1 : 3;
        int maxDays = metro ? 2 : 5;

        LocalDate today = LocalDate.now();
        String window = today.plusDays(minDays).format(FMT) + " – " + today.plusDays(maxDays).format(FMT);

        return ResponseEntity.ok(Map.of(
                "pinCode", clean,
                "serviceable", true,
                "zone", metro ? "Metro Express" : "Standard National",
                "estimatedDays", minDays + "-" + maxDays + " business days",
                "estimatedWindow", window,
                "codAvailable", true,
                "courierPartner", metro ? "BlueDart Air Express" : "Delhivery Priority"
        ));
    }
}
