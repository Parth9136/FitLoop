package com.fitloop.returnguard.controller;

import com.fitloop.returnguard.dto.ReturnDtos.AuditResponse;
import com.fitloop.returnguard.dto.ReturnDtos.CreateReturnRequest;
import com.fitloop.returnguard.dto.ReturnDtos.InspectionRequest;
import com.fitloop.returnguard.dto.ReturnDtos.RefundRequest;
import com.fitloop.returnguard.dto.ReturnDtos.RefundResponse;
import com.fitloop.returnguard.dto.ReturnDtos.ReviewRequest;
import com.fitloop.returnguard.dto.ReturnDtos.ReturnResponse;
import com.fitloop.returnguard.service.ReturnService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/returns")
@RequiredArgsConstructor
public class ReturnController {

    private final ReturnService returnService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReturnResponse create(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @Valid @RequestBody CreateReturnRequest request) {
        return returnService.create(userId, request);
    }

    @GetMapping("/mine")
    public List<ReturnResponse> mine(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId) {
        return returnService.mine(userId);
    }

    @GetMapping("/{returnId}")
    public ReturnResponse get(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @PathVariable Long returnId) {
        return returnService.get(userId, returnId);
    }

    @GetMapping("/{returnId}/audit")
    public List<AuditResponse> audit(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @PathVariable Long returnId) {
        return returnService.auditTrail(userId, returnId);
    }

    @PostMapping("/{returnId}/exchange")
    public ReturnResponse exchange(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @PathVariable Long returnId) {
        return returnService.exchange(userId, returnId);
    }

    @PostMapping("/{returnId}/refund")
    public RefundResponse refund(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @PathVariable Long returnId,
            @RequestBody(required = false) RefundRequest request) {
        return returnService.refund(userId, returnId, request);
    }

    @PostMapping("/{returnId}/inspect")
    public ReturnResponse inspect(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @RequestHeader(value = "X-User-Roles", defaultValue = "CUSTOMER") String rolesCsv,
            @PathVariable Long returnId,
            @Valid @RequestBody InspectionRequest request) {
        return returnService.inspect(userId, roles(rolesCsv), returnId, request);
    }

    @PostMapping("/{returnId}/review")
    public ReturnResponse review(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @RequestHeader(value = "X-User-Roles", defaultValue = "CUSTOMER") String rolesCsv,
            @PathVariable Long returnId,
            @Valid @RequestBody ReviewRequest request) {
        return returnService.review(userId, roles(rolesCsv), returnId, request);
    }

    private List<String> roles(String rolesCsv) {
        return Arrays.stream(rolesCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
