import argparse
import sys
import xml.etree.ElementTree as ET

CORE_CLASSES = {
    "RegistrationService", "OrganizerCancellationService", "StudentCancellationPolicy",
    "WaitlistService", "WaitlistPolicy", "EventService", "EventManagementService",
    "EventCapacityService", "AttendanceService", "ReservedCapacityPolicy",
}


def read_line_counts(report_path):
    report = ET.parse(report_path).getroot()
    found = {}
    for row in report.findall("./package/class"):
        name = row.attrib["name"].rsplit("/", 1)[-1]
        counter = row.find("./counter[@type='LINE']")
        if name in CORE_CLASSES and counter is not None:
            found[name] = (int(counter.attrib["covered"]), int(counter.attrib["missed"]))
    return found


def evaluate(report_path, minimum):
    found = read_line_counts(report_path)
    missing = CORE_CLASSES - found.keys()
    if missing:
        return 1, "Missing core classes in report: " + ", ".join(sorted(missing))

    covered = sum(counts[0] for counts in found.values())
    total = sum(sum(counts) for counts in found.values())
    message = f"Core line coverage: {covered}/{total} ({covered / total:.2%})"
    return (0 if 100 * covered >= minimum * total else 1), message


def main(argv):
    parser = argparse.ArgumentParser(description="Fail when core line coverage is below a minimum.")
    parser.add_argument("report")
    parser.add_argument("--min", type=int, default=80, dest="minimum")
    args = parser.parse_args(argv)
    code, message = evaluate(args.report, args.minimum)
    print(message, file=sys.stderr if code and message.startswith("Missing") else sys.stdout)
    return code


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
