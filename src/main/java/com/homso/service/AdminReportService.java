package com.homso.service;

import java.time.LocalDate;
import java.util.List;

import com.homso.dto.*;

public interface AdminReportService {

    AdminDashboardDto getOverview();

    AdminAppointmentReportDto getAppointmentReport(
            LocalDate fromDate,
            LocalDate toDate);

    AdminPickupReportDto getPickupReport(
            LocalDate fromDate,
            LocalDate toDate);

    List<AdminRiderPerformanceDto> getRiderPerformance(
            LocalDate fromDate,
            LocalDate toDate);

    List<AdminDailyReportDto> getDailyReport(
            LocalDate fromDate,
            LocalDate toDate);
}