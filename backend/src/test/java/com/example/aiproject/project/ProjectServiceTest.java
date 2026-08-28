package com.example.aiproject.project;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Test
    void rejectsBlankProjectName() {
        ProjectService service = new ProjectService(projectRepository);

        assertThatThrownBy(() -> service.create("  ", "需求"))
                .isInstanceOf(ValidationException.class)
                .hasMessage("项目名称不能为空");
    }

    @Test
    void createsDraftProject() {
        ProjectService service = new ProjectService(projectRepository);

        ProjectView view = service.create("示例项目", "创建首页");

        assertThat(view.name()).isEqualTo("示例项目");
        assertThat(view.status()).isEqualTo(ProjectStatus.DRAFT);
        assertThat(view.id()).isNotEqualTo(UUID.fromString("00000000-0000-0000-0000-000000000000"));
        verify(projectRepository).save(any(Project.class));
    }
}
