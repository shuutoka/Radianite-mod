# Reproduce checks

Run ./gradlew clean build on JDK 25 or .\gradlew.bat clean build on Windows. The check task runs WorldgenChecks. To rerun it explicitly use ./gradlew worldgenChecks. The default test checks five seeds, reverse generation order and placement. Custom profiles check starter and category invariants rather than assuming every category is enabled.

Repeat with the example profiles under validation/ by copying one over radianite-config.json before a clean build. Restore radianite-config.default.json over the editable file afterward. Run the server and manual scenarios in VALIDATION_REPORT.md on separate saves. Compare profile hashes in startup logs.
