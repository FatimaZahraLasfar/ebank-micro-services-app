package org.fzl.creditservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AdvisorStatisticsDTO {

    private long totalRequests;

    private long pendingRequests;

    private long acceptedRequests;

    private long rejectedRequests;

    private long processedRequests;

    private double averageProcessingTimeHours;
}