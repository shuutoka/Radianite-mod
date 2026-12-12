# Reproduce checks

Run ./gradlew clean build on JDK 25 or .\gradlew.bat clean build on Windows. The check task runs WorldgenChecks. To rerun it explicitly use ./gradlew worldgenChecks. The default test checks five seeds, reverse generation order and placement. Custom profiles check starter and category invariants rather than assuming every category is enabled.

Repeat with the example profiles under validation/ by copying one over radianite-config.json before a clean build. Restore radianite-config.default.json over the editable file afterward. Run the server and manual scenarios in VALIDATION_REPORT.md on separate saves. Compare profile hashes in startup logs.

For manual balance checks, clone the same save per mode, keep difficulty, player position, light and simulation distance fixed and run a night with and without repeated removals. Record peak live counts separately from cumulative kills. Try verticalradius 24 and regulateabove true. Repeat on each island size and in stacked caves. On fresh seed 5562298576749400193 inspect /tp @s 1683 122 863. Walk across short and sloped roads and observe villagers entering at both ends. Server fixture extracts in validation/results.txt are observations, not an automated client test.
