import sys
import xml.etree.ElementTree as ET

CORE_CLASSES = {
    "RegistrationService", "OrganizerCancellationService", "StudentCancellationPolicy",
    "WaitlistService", "WaitlistPolicy", "EventService", "EventManagementService",
    "EventCapacityService", "AttendanceService", "ReservedCapacityPolicy",
}

minimum = int(sys.argv[sys.argv.index("--min") + 1]) if "--min" in sys.argv else 80
report = ET.parse(sys.argv[1]).getroot()
found = {}
for row in report.findall("./package/class"):
    name = row.attrib["name"].rsplit("/", 1)[-1]
    counter = row.find("./counter[@type='LINE']")
    if name in CORE_CLASSES and counter is not None:
        found[name] = (int(counter.attrib["covered"]), int(counter.attrib["missed"]))

missing = CORE_CLASSES - found.keys()
if missing:
    sys.exit("Missing core classes in report: " + ", ".join(sorted(missing)))

covered = sum(counts[0] for counts in found.values())
total = sum(sum(counts) for counts in found.values())
print(f"Core line coverage: {covered}/{total} ({covered / total:.2%})")
sys.exit(0 if 100 * covered >= minimum * total else 1)
