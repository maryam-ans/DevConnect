package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional
public class DeveloperServiceImpl implements DeveloperService {

    private static final Set<String> PATCH_FIELDS = Set.of(
            "name", "email", "phoneNumber", "bio", "city", "skills",
            "linkedInUrl", "githubUrl", "yearsOfExperience"
    );

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillRepository skillRepository) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getAllDevelopers() {
        return developerRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeveloperResponse> getDeveloperById(Long id) {
        return developerRepository.findById(id).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getDeveloperBySkill(String skill) {
        return developerRepository.findDistinctBySkillNameIgnoreCase(skill).stream()
                .map(this::toResponse).toList();
    }

    @Override
    public DeveloperResponse createDeveloper(CreateDeveloperRequest request) {
        validateContact(request);
        if (hasDuplicateContact(request.getEmail(), request.getPhoneNumber(), null)) {
            return null;
        }
        Developer developer = new Developer();
        applyRequest(developer, request);
        return toResponse(developerRepository.save(developer));
    }

    @Override
    public DeveloperResponse replaceDeveloper(Long id, CreateDeveloperRequest request) {
        validateContact(request);
        Developer developer = developerRepository.findById(id).orElse(null);
        if (developer == null || hasDuplicateContact(request.getEmail(), request.getPhoneNumber(), id)) {
            return null;
        }
        applyRequest(developer, request);
        return toResponse(developerRepository.save(developer));
    }

    @Override
    public DeveloperResponse updateDeveloper(Long id, PatchDeveloperRequest request) {
        Developer developer = developerRepository.findById(id).orElse(null);
        if (developer == null) {
            return null;
        }

        Map<String, Object> fields = request.getFields();
        if (!PATCH_FIELDS.containsAll(fields.keySet())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "PATCH contains an unsupported field");
        }
        String email = stringValue(fields, "email", developer.getEmail());
        String phoneNumber = stringValue(fields, "phoneNumber", developer.getPhoneNumber());
        if (hasDuplicateContact(email, phoneNumber, id)) {
            return null;
        }

        fields.forEach((field, value) -> {
            boolean explicitNull = value == null;
            switch (field) {
                case "name" -> developer.setName(requiredString(field, value));
                case "email" -> developer.setEmail(requiredString(field, value));
                case "phoneNumber" -> developer.setPhoneNumber(requiredString(field, value));
                case "bio" -> developer.setBio(requiredString(field, value));
                case "city" -> developer.setCity(explicitNull ? null : stringValue(field, value));
                case "linkedInUrl" -> developer.setLinkedInURL(explicitNull ? null : stringValue(field, value));
                case "githubUrl" -> developer.setGithubInURL(explicitNull ? null : stringValue(field, value));
                case "yearsOfExperience" -> developer.setYearsOfExperience(
                        explicitNull ? null : numberValue(field, value).doubleValue());
                case "skills" -> developer.setSkills(explicitNull ? List.of() :
                        resolveSkills(valueToStrings(value)));
                default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "PATCH contains an unsupported field: " + field);
            }
        });
        return toResponse(developerRepository.save(developer));
    }

    private void applyRequest(Developer developer, CreateDeveloperRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        developer.setName(request.getName());
        developer.setEmail(request.getEmail());
        developer.setPhoneNumber(request.getPhoneNumber());
        developer.setBio(request.getBio());
        developer.setCity(request.getCity());
        developer.setLinkedInURL(request.getLinkedInUrl());
        developer.setGithubInURL(request.getGithubUrl());
        developer.setYearsOfExperience(request.getYearsOfExperience());
        developer.setSkills(resolveSkills(request.getSkills()));
    }

    private List<Skill> resolveSkills(List<String> names) {
        if (names == null) {
            return List.of();
        }
        return names.stream().filter(name -> name != null && !name.isBlank()).distinct()
                .map(name -> skillRepository.findByNameIgnoreCase(name)
                        .orElseGet(() -> skillRepository.save(new Skill(name))))
                .toList();
    }

    private boolean hasDuplicateContact(String email, String phoneNumber, Long excludedId) {
        return developerRepository.findByEmail(email).filter(d -> !d.getId().equals(excludedId)).isPresent()
                || developerRepository.findByPhoneNumber(phoneNumber)
                .filter(d -> !d.getId().equals(excludedId)).isPresent();
    }

    private void validateContact(CreateDeveloperRequest request) {
        if (request == null || request.getName() == null || request.getName().isBlank()
                || request.getEmail() == null || request.getEmail().isBlank()
                || request.getPhoneNumber() == null || request.getPhoneNumber().isBlank()
                || request.getBio() == null || request.getBio().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "name, email, phoneNumber and bio are required");
        }
    }

    private DeveloperResponse toResponse(Developer developer) {
        return new DeveloperResponse(
                developer.getId(), developer.getName(), developer.getEmail(), developer.getPhoneNumber(),
                developer.getBio(), developer.getCity(),
                developer.getSkills().stream().map(Skill::getName).toList(),
                developer.getLinkedInURL(), developer.getGithubInURL(), developer.getYearsOfExperience(),
                developer.getCreatedAt(), developer.getUpdatedAt()
        );
    }

    private String stringValue(Map<String, Object> fields, String key, String fallback) {
        var value = fields.get(key);
        return value == null ? fallback : requiredString(key, value);
    }

    private String requiredString(String field, Object value) {
        if (!(value instanceof String text) || text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " cannot be null or blank");
        }
        return text;
    }

    private Number numberValue(String field, Object value) {
        if (!(value instanceof Number number)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must be a number");
        }
        return number;
    }

    private List<String> valueToStrings(Object value) {
        if (!(value instanceof List<?> values)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "skills must be an array of names");
        }
        return values.stream()
                .map(item -> {
                    if (!(item instanceof String name)) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                "skills must contain only names");
                    }
                    return name;
                }).toList();
    }
}
