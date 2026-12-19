import subprocess
import sys
from pathlib import Path

SCRIPT = Path(__file__).with_name("check-core-coverage.py")

CORE_CLASSES = [
    "RegistrationService", "OrganizerCancellationService", "StudentCancellationPolicy",
    "WaitlistService", "WaitlistPolicy", "EventService", "EventManagementService",
    "EventCapacityService", "AttendanceService", "ReservedCapacityPolicy",
]


def write_report(tmp_path, covered, missed, skip=()):
    classes = "".join(
        f'<class name="com/campusevents/{name}">'
        f'<counter type="LINE" covered="{covered}" missed="{missed}"/></class>'
        for name in CORE_CLASSES
        if name not in skip
    )
    report = tmp_path / "jacoco.xml"
    report.write_text(f"<report><package>{classes}</package></report>")
    return report


def run_gate(report, *extra_args):
    return subprocess.run(
        [sys.executable, str(SCRIPT), str(report), *extra_args],
        capture_output=True,
        text=True,
    )


def test_passes_with_default_threshold_when_coverage_is_90_percent(tmp_path):
    result = run_gate(write_report(tmp_path, covered=90, missed=10))
    assert result.returncode == 0


def test_fails_when_coverage_is_below_a_custom_minimum(tmp_path):
    result = run_gate(write_report(tmp_path, covered=90, missed=10), "--min", "95")
    assert result.returncode == 1


def test_fails_and_names_missing_core_class(tmp_path):
    result = run_gate(write_report(tmp_path, 90, 10, skip=("WaitlistPolicy",)))
    assert result.returncode != 0
    assert "WaitlistPolicy" in result.stderr
