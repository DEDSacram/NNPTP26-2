package cz.upce.fei.nnptp.taskpulse.cli;

import cz.upce.fei.nnptp.taskpulse.domain.Project;
import cz.upce.fei.nnptp.taskpulse.domain.Task;
import cz.upce.fei.nnptp.taskpulse.service.ProjectService;
import cz.upce.fei.nnptp.taskpulse.service.TaskService;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

final class CliUuidResolver {
    private static final int[] HYPHEN_POSITIONS = {8, 13, 18, 23};
    private static final int MIN_PREFIX_LENGTH = 6;
    private static final Pattern FULL_UUID =
            Pattern.compile("(?i)[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");

    private CliUuidResolver() {}

    private static UUID resolve(String prefix, List<UUID> candidates) {
        Objects.requireNonNull(prefix, "UUID prefix must not be null");
        Objects.requireNonNull(candidates, "UUID candidates must not be null");

        String value = prefix.strip().toLowerCase(Locale.ROOT);
        if (FULL_UUID.matcher(value).matches()) {
            return TaskPulseCli.parseUuid(value);
        }

        if (value.length() < MIN_PREFIX_LENGTH) {
            throw new IllegalArgumentException(
                    "UUID prefix must contain at least " + MIN_PREFIX_LENGTH + " hexadecimal characters: '" + prefix + "'");
        }
        if (value.length() > 35 || !isValidUuidPrefix(value)) {
            throw new IllegalArgumentException("Invalid UUID format: '" + prefix + "'");
        }

        List<UUID> matches = candidates.stream()
                .distinct()
                .filter(id -> id.toString().startsWith(value))
                .toList();
        if (matches.isEmpty()) {
            throw new IllegalArgumentException("No UUID matches prefix: '" + prefix + "'");
        }
        if (matches.size() > 1) {
            throw new IllegalArgumentException("UUID prefix '" + prefix + "' is ambiguous. Matches: "
                    + String.join(", ", matches.stream().map(UUID::toString).toList()));
        }
        return matches.get(0);
    }

    static UUID resolveProjectId(String prefix, ProjectService projects) {
        Objects.requireNonNull(projects, "ProjectService must not be null");
        return resolve(prefix, projects.listProjects().stream()
                .map(Project::getId)
                .toList());
    }

    static UUID resolveTaskId(String prefix, TaskService tasks) {
        Objects.requireNonNull(tasks, "TaskService must not be null");
        return resolve(prefix, tasks.listTasks().stream()
                .map(Task::getId)
                .toList());
    }

    private static boolean isValidUuidPrefix(String value) {
        int hyphenPositionIndex = 0;
        int hexDigitCount = 0;
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (hyphenPositionIndex < HYPHEN_POSITIONS.length
                    && i == HYPHEN_POSITIONS[hyphenPositionIndex]) {
                if (character != '-') {
                    return false;
                }
                hyphenPositionIndex++;
            } else {
                boolean isHexDigit = character >= '0' && character <= '9'
                        || character >= 'a' && character <= 'f';
                if (!isHexDigit) {
                    return false;
                }
                hexDigitCount++;
            }
        }
        return hexDigitCount >= MIN_PREFIX_LENGTH && hexDigitCount <= 32;
    }
}
