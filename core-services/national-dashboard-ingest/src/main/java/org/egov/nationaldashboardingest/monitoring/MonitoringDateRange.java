package org.egov.nationaldashboardingest.monitoring;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

/** Date window used by the read-only national dashboard monitoring APIs. */
public record MonitoringDateRange(LocalDate fromDate, LocalDate toDate) {

    private static final ZoneId DASHBOARD_ZONE = ZoneId.of("Asia/Kolkata");

    public static MonitoringDateRange create(String date, String fromDate, String toDate) {
        LocalDate today = LocalDate.now(DASHBOARD_ZONE);
        LocalDate earliest = today.minusDays(29);
        if (date != null && (fromDate != null || toDate != null)) {
            throw badRequest("Use either date or fromDate/toDate, not both.");
        }

        LocalDate from;
        LocalDate to;
        try {
            if (date != null) {
                from = parse(date);
                to = from;
            } else if (fromDate == null && toDate == null) {
                from = earliest;
                to = today;
            } else {
                if (fromDate == null || toDate == null) {
                    throw badRequest("fromDate and toDate must be provided together.");
                }
                from = parse(fromDate);
                to = parse(toDate);
            }
        } catch (DateTimeParseException ex) {
            throw badRequest("Dates must use yyyy-MM-dd format.");
        }

        if (from.isAfter(to)) throw badRequest("fromDate must be on or before toDate.");
        if (from.isBefore(earliest) || to.isAfter(today)) {
            throw badRequest("Date range must be within the latest 30 days, through today.");
        }
        return new MonitoringDateRange(from, to);
    }

    private static LocalDate parse(String value) {
        return LocalDate.parse(value);
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
