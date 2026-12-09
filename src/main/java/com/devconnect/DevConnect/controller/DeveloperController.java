package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/developers")
public class DeveloperController {

    private final DeveloperService developerService;

    public DeveloperController(DeveloperService developerService) {
        this.developerService = developerService;
    }

    @GetMapping
    public List<DeveloperResponse> getAllDevelopers() {
        return developerService.getAllDevelopers();
    }

    @GetMapping("/{id}")
    public ResponseEntity<DeveloperResponse> getDeveloperById(@PathVariable Long id) {
        return developerService.getDeveloperById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/search")
    public List<DeveloperResponse> getDevelopersBySkill(@RequestParam String skill) {
        return developerService.getDeveloperBySkill(skill);
    }

    @PostMapping
    public ResponseEntity<DeveloperResponse> createDeveloper(
            @RequestBody CreateDeveloperRequest request) {
        DeveloperResponse created = developerService.createDeveloper(request);
        return created == null
                ? ResponseEntity.status(HttpStatus.CONFLICT).build()
                : ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<DeveloperResponse> replaceDeveloper(
            @PathVariable Long id, @RequestBody CreateDeveloperRequest request) {
        DeveloperResponse updated = developerService.replaceDeveloper(id, request);
        if (updated != null) {
            return ResponseEntity.ok(updated);
        }
        return developerService.getDeveloperById(id).isPresent()
                ? ResponseEntity.status(HttpStatus.CONFLICT).build()
                : ResponseEntity.notFound().build();
    }

    @PatchMapping("/{id}")
    public ResponseEntity<DeveloperResponse> updateDeveloper(
            @PathVariable Long id, @RequestBody PatchDeveloperRequest request) {
        DeveloperResponse updated = developerService.updateDeveloper(id, request);
        if (updated != null) {
            return ResponseEntity.ok(updated);
        }
        return developerService.getDeveloperById(id).isPresent()
                ? ResponseEntity.status(HttpStatus.CONFLICT).build()
                : ResponseEntity.notFound().build();
    }
}
