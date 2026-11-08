package com.acetelecom.repairdesk.feature.amc.controller;

import java.util.UUID;

import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.acetelecom.repairdesk.feature.amc.dto.AmcContractResponse;
import com.acetelecom.repairdesk.feature.amc.dto.AmcListResponse;
import com.acetelecom.repairdesk.feature.amc.dto.AmcNoteRequest;
import com.acetelecom.repairdesk.feature.amc.dto.ConfirmRenewalRequest;
import com.acetelecom.repairdesk.feature.amc.dto.SaveAmcContractRequest;
import com.acetelecom.repairdesk.feature.amc.service.AmcService;

@RestController
@RequestMapping("/amc/contracts")
@Secured({ "ROLE_ADMIN", "ROLE_STAFF" })
public class AmcContractController {

    private final AmcService amc;

    public AmcContractController(AmcService amc) {
        this.amc = amc;
    }

    @GetMapping
    public AmcListResponse list(@RequestParam(required = false) String stage,
            @RequestParam(required = false) UUID customerId) {
        return amc.list(stage, customerId);
    }

    @GetMapping("/{id}")
    public AmcContractResponse get(@PathVariable UUID id) {
        return amc.get(id);
    }

    @PostMapping
    public AmcContractResponse create(@RequestBody SaveAmcContractRequest body) {
        return amc.create(body);
    }

    @PutMapping("/{id}")
    public AmcContractResponse update(@PathVariable UUID id, @RequestBody SaveAmcContractRequest body) {
        return amc.update(id, body);
    }

    @PostMapping("/{id}/quote")
    public AmcContractResponse quote(@PathVariable UUID id, @RequestBody(required = false) AmcNoteRequest body) {
        return amc.markQuoted(id, body);
    }

    @PostMapping("/{id}/confirm")
    public AmcContractResponse confirm(@PathVariable UUID id, @RequestBody ConfirmRenewalRequest body) {
        return amc.confirmRenewal(id, body);
    }
}
