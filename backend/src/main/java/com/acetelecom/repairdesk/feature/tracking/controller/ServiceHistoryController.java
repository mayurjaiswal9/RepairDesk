package com.acetelecom.repairdesk.feature.tracking.controller;

import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.acetelecom.repairdesk.feature.tracking.dto.ServiceHistoryDetail;
import com.acetelecom.repairdesk.feature.tracking.dto.ServiceHistoryPage;
import com.acetelecom.repairdesk.feature.tracking.service.ServiceHistoryService;
import com.acetelecom.repairdesk.security.CurrentUser;

@RestController
@RequestMapping("/me/service-history")
@Secured("ROLE_CUSTOMER")
public class ServiceHistoryController {

    private final ServiceHistoryService history;
    private final CurrentUser currentUser;

    public ServiceHistoryController(ServiceHistoryService history, CurrentUser currentUser) {
        this.history = history;
        this.currentUser = currentUser;
    }

    @GetMapping
    public ServiceHistoryPage list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return history.list(currentUser.get().id(), page, size);
    }

    @GetMapping("/{referenceNumber}")
    public ServiceHistoryDetail detail(@PathVariable String referenceNumber) {
        return history.detail(referenceNumber, currentUser.get().id());
    }
}
