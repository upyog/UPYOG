package org.egov.nationaldashboardingest.monitoring;

import org.egov.tracer.model.CustomException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/** Date window used by the read-only national dashboard monitoring APIs. */
public record MonitoringDateRange(LocalDate fromDate, LocalDate toDate) {

    private static final ZoneId DASHBOARD_ZONE = ZoneId.of("Asia/Kolkata");

    private static final Pattern DATE_FORMAT = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");

    public static MonitoringDateRange create(String date, String fromDate, String toDate) {
        LocalDate today = LocalDate.now(DASHBOARD_ZONE);
        LocalDate earliest = today.minusDays(29);
        if (date != null && (fromDate != null || toDate != null)) {
            throw badRequest("Use either date or fromDate/toDate, not both.");
        }

        LocalDate from;
        LocalDate to;
        if (date != null) {
            from = parse("date", date);
            to = from;
        } else if (fromDate == null && toDate == null) {
            from = earliest;
            to = today;
        } else {
            if (fromDate == null || toDate == null) {
                throw badRequest("fromDate and toDate must be provided together.");
            }
            from = parse("fromDate", fromDate);
            to = parse("toDate", toDate);
        }

        if (from.isAfter(to)) throw badRequest("fromDate must be on or before toDate.");
        if (from.isBefore(earliest) || to.isAfter(today)) {
            throw badRequest("Date range must be within the latest 30 days, through today.");
        }
        return new MonitoringDateRange(from, to);
    }

    private static LocalDate parse(String field, String value) {
        if (!DATE_FORMAT.matcher(value).matches()) {
            throw new CustomException("INVALID_DATE_FORMAT", field + " must use yyyy-MM-dd format.");
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new CustomException("INVALID_DATE", field + " must be a valid calendar date.");
        }
    }

    private static CustomException badRequest(String message) {
        return new CustomException("INVALID_DATE_RANGE", message);
    }
}
