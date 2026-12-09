package com.devconnect.DevConnect.dto.developer;

import java.util.List;

public class CreateDeveloperRequest {

    private String name;

    private String email;

    private String bio;

    private String phoneNumber;
    private String city;
    private Double yearsOfExperience;

    private String githubUrl;
    private String linkedInUrl;
    private List<String> skills;

    // Constructors

    public CreateDeveloperRequest() {}

    public CreateDeveloperRequest(
            String name,
            String email,
            String bio,
            Integer yearsOfExperience,
            String githubUrl,
            String linkedinUrl
    ) {
        this.name = name;
        this.email = email;
        this.bio = bio;
        this.yearsOfExperience = yearsOfExperience == null ? null : yearsOfExperience.doubleValue();
        this.githubUrl = githubUrl;
        this.linkedInUrl = linkedinUrl;
    }

    // Getter and Setter Methods


    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }


    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
    }

    public String getLinkedInUrl() {
        return linkedInUrl;
    }

    public void setLinkedInUrl(String linkedInUrl) {
        this.linkedInUrl = linkedInUrl;
    }

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
    }
}