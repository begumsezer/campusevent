
package com.campusevents.backend.dashboard;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class CsvExportService {

    public static final String HEADER =
            "Registration ID,Student ID,Full Name,Attendance Status,Registered At\r\n";

    public byte[] export(List<ParticipantExportRow> rows) {
        StringBuilder csv = new StringBuilder(HEADER);

        for (ParticipantExportRow row : rows) {
            csv.append(escapeCell(Long.toString(row.registrationId()))).append(',')
                    .append(escapeCell(Long.toString(row.studentId()))).append(',')
                    .append(escapeCell(row.fullName())).append(',')
                    .append(escapeCell(row.status().name())).append(',')
                    .append(escapeCell(row.joinedAt().toString())).append("\r\n");
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String escapeCell(String value) {
        String text = value == null ? "" : value;

        // CSV quoting alone does not prevent spreadsheet formula evaluation.
        if (requiresFormulaProtection(text)) {
            text = "'" + text;
        }

        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private boolean requiresFormulaProtection(String value) {
        for (int index = 0; index < value.length();) {
            int cp = value.codePointAt(index);

            if (Character.isISOControl(cp)) {
                return true;
            }

            if (Character.isWhitespace(cp)
                    || Character.isSpaceChar(cp)
                    || Character.getType(cp) == Character.FORMAT) {
                index += Character.charCount(cp);
                continue;
            }

            return cp == '=' || cp == '+' || cp == '-' || cp == '@'
                    || cp == 0xFF1D || cp == 0xFF0B
                    || cp == 0xFF0D || cp == 0xFF20;
        }

        return false;
    }
}
