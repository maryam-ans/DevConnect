package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.PatchProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemeberRole;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional
public class ProjectServiceImpl implements ProjectService {

    private static final Set<String> PATCH_FIELDS = Set.of(
            "projectTitle", "projectDescription", "skills", "ownerId", "memberIds", "gitHubUrl"
    );

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;

    public ProjectServiceImpl(ProjectRepository projectRepository, DeveloperRepository developerRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProjectResponse> getProjectById(Long projectId) {
        return projectRepository.findById(projectId).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectBySkill(String skill) {
        return projectRepository.findDistinctBySkillIgnoreCase(skill).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectByDeveloperId(Long developerId) {
        return projectRepository.findDistinctByDeveloperId(developerId).stream().map(this::toResponse).toList();
    }

    @Override
    public ProjectResponse createProject(CreateProjectRequest request) {
        Project project = new Project();
        applyRequest(project, request);
        return toResponse(projectRepository.save(project));
    }

    @Override
    public ProjectResponse replaceProject(Long projectId, CreateProjectRequest request) {
        Project project = projectRepository.findById(projectId).orElse(null);
        if (project == null) {
            return null;
        }
        applyRequest(project, request);
        return toResponse(projectRepository.save(project));
    }

    @Override
    public ProjectResponse updateProject(Long projectId, PatchProjectRequest request) {
        Project project = projectRepository.findById(projectId).orElse(null);
        if (project == null) {
            return null;
        }

        Map<String, Object> fields = request.getFields();
        if (!PATCH_FIELDS.containsAll(fields.keySet())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "PATCH contains an unsupported field");
        }
        fields.forEach((field, value) -> {
            boolean explicitNull = value == null;
            switch (field) {
                case "projectTitle" -> project.setProjectTitle(requiredText(field, value));
                case "projectDescription" -> project.setProjectDescription(requiredText(field, value));
                case "skills" -> project.setSkills(explicitNull ? List.of() : stringList(field, value));
                case "ownerId" -> project.setProjectOwner(explicitNull ? null :
                        findDeveloper(numberValue(field, value).longValue()));
                case "memberIds" -> replaceMembers(project, explicitNull ? List.of() : longList(field, value));
                case "gitHubUrl" -> project.setGitHubUrl(explicitNull ? null : text(field, value));
                default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "PATCH contains an unsupported field: " + field);
            }
        });
        if (project.getProjectOwner() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId cannot be null");
        }
        return toResponse(projectRepository.save(project));
    }

    private void applyRequest(Project project, CreateProjectRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (request.getProjectTitle() == null || request.getProjectTitle().isBlank()
                || request.getProjectDescription() == null || request.getProjectDescription().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "projectTitle and projectDescription are required");
        }
        project.setProjectTitle(request.getProjectTitle());
        project.setProjectDescription(request.getProjectDescription());
        project.setSkills(request.getSkills() == null ? List.of() : new ArrayList<>(request.getSkills()));
        project.setProjectOwner(findDeveloper(request.getOwnerId()));
        project.setGitHubUrl(request.getGitHubUrl());
        replaceMembers(project, request.getMemberIds() == null ? List.of() : request.getMemberIds());
    }

    private Developer findDeveloper(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId is required");
        }
        return developerRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer " + id + " was not found"));
    }

    private void replaceMembers(Project project, List<Long> developerIds) {
        List<ProjectMember> existingMembers = new ArrayList<>(project.getMembers());
        existingMembers.forEach(member -> {
            member.getDeveloper().getJoinedProjects().remove(member);
        });
        project.getMembers().clear();

        developerIds.stream().distinct().forEach(id -> {
            Developer developer = findDeveloper(id);
            ProjectMember member = new ProjectMember();
            member.setProject(project);
            member.setDeveloper(developer);
            member.setRole(ProjectMemeberRole.MEMBER);
            project.getMembers().add(member);
            developer.getJoinedProjects().add(member);
        });
    }

    private ProjectResponse toResponse(Project project) {
        return new ProjectResponse(
                project.getProjectId(), project.getProjectTitle(), project.getProjectDescription(),
                project.getSkills(), project.getProjectOwner().getId(),
                project.getMembers().stream().map(member -> member.getDeveloper().getId()).distinct().toList(),
                project.getProjectCreatedAt(), project.getGitHubUrl()
        );
    }

    private String requiredText(String field, Object value) {
        String text = text(field, value);
        if (text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " cannot be blank");
        }
        return text;
    }

    private String text(String field, Object value) {
        if (!(value instanceof String text)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be a string");
        }
        return text;
    }

    private Number numberValue(String field, Object value) {
        if (!(value instanceof Number number)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be a numeric ID");
        }
        return number;
    }

    private List<String> stringList(String field, Object value) {
        if (!(value instanceof List<?> items)) {
            return badArray(field);
        }
        List<String> values = new ArrayList<>();
        items.forEach(item -> {
            if (!(item instanceof String text)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must contain strings");
            }
            values.add(text);
        });
        return values;
    }

    private List<Long> longList(String field, Object value) {
        if (!(value instanceof List<?> items)) {
            return badArray(field);
        }
        List<Long> values = new ArrayList<>();
        items.forEach(item -> {
            if (!(item instanceof Number number) || number.doubleValue() != number.longValue()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must contain numeric IDs");
            }
            values.add(number.longValue());
        });
        return values;
    }

    private <T> List<T> badArray(String field) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be an array");
    }
}
