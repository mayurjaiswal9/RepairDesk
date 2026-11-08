package com.acetelecom.repairdesk.feature.amc.dto;

import java.util.List;

public record AmcListResponse(boolean enabled, List<AmcContractResponse> contracts) {
}
