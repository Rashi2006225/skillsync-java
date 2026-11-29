package com.skillsynch.service;

import com.skillsynch.model.Company;
import com.skillsynch.repository.CompanyRepository;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

public class CompanyService {

    private final CompanyRepository companyRepository = new CompanyRepository();

    /** Without industry. Kept so that older code and tests still work. */
    public Company createProfile(ObjectId userId, String name, String website, String description) {
        return createProfile(userId, name, "", website, description);
    }

    public Company createProfile(ObjectId userId, String name, String industry,
                                 String website, String description) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Company name is required");
        }
        if (companyRepository.findByUserId(userId).isPresent()) {
            throw new IllegalArgumentException("Company profile already exists for this account");
        }

        Company company = new Company();
        company.setUserId(userId);
        company.setName(name.trim());
        company.setIndustry(clean(industry));
        company.setWebsite(clean(website));
        company.setDescription(clean(description));
        // approved stays false until an admin approves it
        return companyRepository.insert(company);
    }

    /** Changes the profile text. Approval is not affected. */
    public void updateProfile(ObjectId userId, String name, String industry,
                              String website, String description) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Company name is required");
        }
        Company company = companyRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Create your company profile first"));

        companyRepository.updateProfile(company.getId(), name.trim(),
                clean(industry), clean(website), clean(description));
    }

    public Optional<Company> getProfile(ObjectId userId) {
        return companyRepository.findByUserId(userId);
    }

    /** For the admin screen. */
    public List<Company> listPending() {
        return companyRepository.findPending();
    }

    /** For the admin screen. */
    public void approve(ObjectId companyId) {
        companyRepository.findById(companyId)
                .orElseThrow(() -> new IllegalArgumentException("Company not found"));
        companyRepository.setApproved(companyId, true);
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }
}