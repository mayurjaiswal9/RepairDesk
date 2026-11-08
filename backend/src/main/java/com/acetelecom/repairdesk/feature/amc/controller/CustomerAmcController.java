package com.acetelecom.repairdesk.feature.amc.controller;

import java.util.UUID;

import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.acetelecom.repairdesk.feature.amc.dto.AmcContractResponse;
import com.acetelecom.repairdesk.feature.amc.dto.AmcListResponse;
import com.acetelecom.repairdesk.feature.amc.dto.AmcNoteRequest;
import com.acetelecom.repairdesk.feature.amc.service.AmcService;
import com.acetelecom.repairdesk.security.CurrentUser;

@RestController
@RequestMapping("/me/amc")
@Secured("ROLE_CUSTOMER")
public class CustomerAmcController {

    private final AmcService amc;
    private final CurrentUser currentUser;

    public CustomerAmcController(AmcService amc, CurrentUser currentUser) {
        this.amc = amc;
        this.currentUser = currentUser;
    }

    @GetMapping
    public AmcListResponse list() {
        return amc.myContracts(currentUser.get());
    }

    @GetMapping("/{id}")
    public AmcContractResponse get(@PathVariable UUID id) {
        return amc.myContract(id, currentUser.get());
    }

    @PostMapping("/{id}/renew")
    public AmcContractResponse renew(@PathVariable UUID id) {
        return amc.requestRenewal(id, currentUser.get());
    }

    @PostMapping("/{id}/accept")
    public AmcContractResponse accept(@PathVariable UUID id) {
        return amc.acceptRenewal(id, currentUser.get());
    }

    @PostMapping("/{id}/change")
    public AmcContractResponse change(@PathVariable UUID id, @RequestBody AmcNoteRequest body) {
        return amc.requestChange(id, currentUser.get(), body);
    }
}
