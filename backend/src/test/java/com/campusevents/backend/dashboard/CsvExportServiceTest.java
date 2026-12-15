
package com.campusevents.backend.dashboard;

import com.campusevents.registration.RegistrationStatus;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvExportServiceTest {

    private static final Instant JOINED_AT =
            Instant.parse("2026-12-18T10:00:00Z");

    private final CsvExportService service =
            new CsvExportService();

    private ParticipantExportRow row(
            String name,
            RegistrationStatus status) {

        return new ParticipantExportRow(
                101L,
                25L,
                name,
                status,
                JOINED_AT
        );
    }

    private String export(String name) {
        return new String(
                service.export(
                        List.of(
                                row(
                                        name,
                                        RegistrationStatus.ATTENDED
                                )
                        )
                ),
                StandardCharsets.UTF_8
        );
    }

    @Test
    void exportsAnEmptyListWithOnlyDescriptiveColumnHeaders() {

        String expected =
                "Registration ID,Student ID,Full Name,Attendance Status,Registered At\r\n";

        assertArrayEquals(
                expected.getBytes(StandardCharsets.UTF_8),
                service.export(List.of())
        );
    }

    @Test
    void preservesUtf8CharactersAndEscapesCommasAndQuotes() {

        String expected = CsvExportService.HEADER
                + "\"101\",\"25\",\"Ayşe, \"\"Çelik\"\"\",\"ATTENDED\",\"2026-12-18T10:00:00Z\"\r\n";

        assertArrayEquals(
                expected.getBytes(StandardCharsets.UTF_8),
                service.export(
                        List.of(
                                row(
                                        "Ayşe, \"Çelik\"",
                                        RegistrationStatus.ATTENDED
                                )
                        )
                )
        );
    }

    @Test
    void preservesEmbeddedLineBreaksInsideQuotedFields() {

        String expected = CsvExportService.HEADER
                + "\"101\",\"25\",\"First\r\nSecond\",\"ATTENDED\",\"2026-12-18T10:00:00Z\"\r\n";

        assertEquals(
                expected,
                export("First\r\nSecond")
        );
    }

    @Test
    void protectsAgainstSpreadsheetFormulaInjection() {

        List<String> unsafeNames = List.of(
                "=1+1",
                "+1",
                "-1",
                "@SUM(1,2)",
                "   =1+1",
                "\t=1+1",
                "\r=1+1",
                "\n=1+1",
                "\u200B=1+1",
                "＝1+1"
        );

        for (String name : unsafeNames) {

            String expectedCell =
                    "\"'" + name.replace("\"", "\"\"") + "\"";

            assertTrue(
                    export(name).contains(expectedCell),
                    "Formula-like values must be prefixed as text: "
                            + name
            );
        }
    }

    @Test
    void preventsEmbeddedDelimitersFromCreatingAdditionalCells() {

        String expected = CsvExportService.HEADER
                + "\"101\",\"25\",\"Name\"\",=1+1\",\"ATTENDED\",\"2026-12-18T10:00:00Z\"\r\n";

        assertEquals(
                expected,
                export("Name\",=1+1")
        );
    }

    @Test
    void preservesNormalNamesAndAllEligibleAttendanceStatuses() {

        String csv = new String(
                service.export(
                        List.of(
                                row(
                                        "  Deniz Kaya",
                                        RegistrationStatus.CONFIRMED
                                ),
                                row(
                                        "Ayşe Yılmaz",
                                        RegistrationStatus.ATTENDED
                                ),
                                row(
                                        "Mehmet Çelik",
                                        RegistrationStatus.NO_SHOW
                                )
                        )
                ),
                StandardCharsets.UTF_8
        );

        assertTrue(
                csv.contains("\"  Deniz Kaya\",\"CONFIRMED\"")
        );

        assertTrue(
                csv.contains("\"Ayşe Yılmaz\",\"ATTENDED\"")
        );

        assertTrue(
                csv.contains("\"Mehmet Çelik\",\"NO_SHOW\"")
        );

        assertFalse(csv.contains("Password"));
        assertFalse(csv.contains("Token"));
    }
}
