package com.hospital.booking.dto;

import java.util.List;

public record DoctorReviewSummaryView(long reviewCount, double averageRating, List<DoctorReviewView> reviews) {
}
