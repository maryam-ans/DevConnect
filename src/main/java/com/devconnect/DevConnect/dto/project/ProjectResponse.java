package com.devconnect.DevConnect.dto.project;

import java.time.LocalDateTime;
import java.util.List;

public record ProjectResponse(
        Long projectId,
        String projectTitle,
        String projectDescription,
        List<String> skills,
        Long ownerId,
        List<Long> memberIds,
        LocalDateTime projectCreatedAt,
        String gitHubUrl
) {}
