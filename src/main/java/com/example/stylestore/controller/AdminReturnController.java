package com.example.stylestore.controller;

import com.example.stylestore.dto.DashboardDtos.ReturnRequestDto;
import com.example.stylestore.service.ReturnService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/returns")
@PreAuthorize("hasAnyRole('ADMIN')")
public class AdminReturnController {

    private final ReturnService returnService;

    public AdminReturnController(ReturnService returnService) {
        this.returnService = returnService;
    }

    @GetMapping
    public ResponseEntity<List<ReturnRequestDto>> getReturns(@RequestParam(value = "status", required = false) String status) {
        return ResponseEntity.ok(returnService.getAdminReturns(status));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ReturnRequestDto> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        String status = body.get("status");
        String note = body.get("adminNote");
        String refundStatus = body.get("refundStatus");
        return ResponseEntity.ok(returnService.updateReturnStatus(id, status, note, refundStatus));
    }
}
