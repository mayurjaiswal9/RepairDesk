package com.acetelecom.repairdesk.feature.tracking.dto;

import java.util.List;

/**
 * The customer's view of the technician on the way to their own job.
 * Present only while that trip is still travelling. No distance, rate, or allowance.
 */
public record CustomerLiveTrack(
        boolean travelling,
        String technicianName,
        Double latitude,
        Double longitude,
        Double destinationLatitude,
        Double destinationLongitude,
        List<double[]> route) {

    public static CustomerLiveTrack idle() {
        return new CustomerLiveTrack(false, null, null, null, null, null, List.of());
    }
}
