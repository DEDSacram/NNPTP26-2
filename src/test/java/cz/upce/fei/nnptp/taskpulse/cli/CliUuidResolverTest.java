package cz.upce.fei.nnptp.taskpulse.cli;

import cz.upce.fei.nnptp.taskpulse.domain.Project;
import cz.upce.fei.nnptp.taskpulse.domain.Task;
import cz.upce.fei.nnptp.taskpulse.service.ProjectService;
import cz.upce.fei.nnptp.taskpulse.service.TaskService;
import cz.upce.fei.nnptp.taskpulse.storage.InMemoryProjectRepository;
import cz.upce.fei.nnptp.taskpulse.storage.InMemoryTaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CliUuidResolverTest {
    private static final UUID FIRST = UUID.fromString("abcdef01-2345-6789-abcd-ef0123456789");
    private static final UUID SECOND = UUID.fromString("abcdef98-7654-3210-fedc-ba9876543210");
    private static final UUID UNRELATED = UUID.fromString("12345678-0000-0000-0000-000000000000");
    private static final UUID PROJECT_FOR_TASK = UUID.fromString("11111111-2222-3333-4444-555555555555");

    private InMemoryProjectRepository projectRepository;
    private InMemoryTaskRepository taskRepository;
    private ProjectService projectService;
    private TaskService taskService;

    @BeforeEach
    void setUp() {
        projectRepository = new InMemoryProjectRepository();
        taskRepository = new InMemoryTaskRepository();
        projectService = new ProjectService(projectRepository, taskRepository);
        taskService = new TaskService(taskRepository, projectRepository);
    }

    @Test
    void resolvesUniqueSixCharacterPrefixCaseInsensitively() {
        addProject(FIRST);
        addProject(UNRELATED);
        assertThat(CliUuidResolver.resolveProjectId("ABCDEF", projectService))
                .isEqualTo(FIRST);
    }

    @Test
    void resolvesCanonicalHyphenatedPrefix() {
        addProject(FIRST);
        assertThat(CliUuidResolver.resolveProjectId(FIRST.toString().substring(0, 26), projectService))
                .isEqualTo(FIRST);
    }

    @Test
    void acceptsFullUuidEvenWhenItIsNotInCandidates() {
        assertThat(CliUuidResolver.resolveProjectId(FIRST.toString(), projectService))
                .isEqualTo(FIRST);
    }

    @Test
    void rejectsPrefixesShorterThanSixCharacters() {
        addProject(FIRST);
        assertThatThrownBy(() -> CliUuidResolver.resolveProjectId("abcde", projectService))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least 6 hexadecimal characters");
    }

    @Test
    void rejectsPrefixesWithNoMatches() {
        addProject(FIRST);
        assertThatThrownBy(() -> CliUuidResolver.resolveProjectId("123456", projectService))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No UUID matches prefix");
    }

    @Test
    void rejectsAmbiguousPrefixesAndListsMatches() {
        addProject(FIRST);
        addProject(SECOND);
        assertThatThrownBy(() -> CliUuidResolver.resolveProjectId("abcdef", projectService))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("is ambiguous")
                .hasMessageContaining(FIRST.toString())
                .hasMessageContaining(SECOND.toString());
    }

    @Test
    void rejectsMalformedPrefixes() {
        addProject(FIRST);
        assertThatThrownBy(() -> CliUuidResolver.resolveProjectId("not-a-uuid", projectService))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid UUID format");
    }

    @Test
    void rejectsMissingHyphenAtCanonicalPosition() {
        addProject(FIRST);
        assertThatThrownBy(() -> CliUuidResolver.resolveProjectId("abcdef01x2345", projectService))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid UUID format");
    }

    @Test
    void rejectsNonHexadecimalAndOverlongPrefixes() {
        addProject(FIRST);
        assertThatThrownBy(() -> CliUuidResolver.resolveProjectId("/12345", projectService))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid UUID format");
        assertThatThrownBy(() -> CliUuidResolver.resolveProjectId(
                        "abcdef01-2345-6789-abcd-ef01234567890", projectService))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid UUID format");
    }

    @Test
    void resolvesTaskPrefix() {
        addProject(PROJECT_FOR_TASK);
        taskRepository.save(new Task(FIRST, PROJECT_FOR_TASK, "Task"));
        assertThat(CliUuidResolver.resolveTaskId("abcdef", taskService))
                .isEqualTo(FIRST);
    }

    private void addProject(UUID id) {
        projectRepository.save(new Project(id, "Project", ""));
    }
}
