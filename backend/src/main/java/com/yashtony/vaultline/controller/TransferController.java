package com.yashtony.vaultline.controller;

import com.yashtony.vaultline.domain.User;
import com.yashtony.vaultline.dto.TransferRequest;
import com.yashtony.vaultline.dto.TransferResponse;
import com.yashtony.vaultline.service.TransferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
public class TransferController {

    private final TransferService transferService;

    /**
     * Initiate a transfer between two accounts the caller owns the source of.
     *
     * Clients are expected to provide a unique <code>Idempotency-Key</code>
     * header per logical transfer attempt. Retries with the same key return
     * the original result rather than executing a second debit.
     */
    @PostMapping
    public TransferResponse transfer(
            @AuthenticationPrincipal User caller,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody TransferRequest req) {
        return transferService.transfer(caller, idempotencyKey, req);
    }
}
