package com.Interview_Management.Backend.service;

import com.Interview_Management.Backend.company.Company;
import com.Interview_Management.Backend.company.CompanyRepository;
import com.Interview_Management.Backend.company.dto.CompanyCreateRequest;
import com.Interview_Management.Backend.company.dto.CompanyResponse;
import com.Interview_Management.Backend.common.exception.ConflictException;
import com.Interview_Management.Backend.common.exception.ResourceNotFoundException;
import com.Interview_Management.Backend.job.JobRepository;
import java.util.List;
import com.Interview_Management.Backend.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanyService {
    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;

    private final CurrentUser currentUser;

    public CompanyService(CompanyRepository companyRepository, JobRepository jobRepository, CurrentUser currentUser) {
        this.currentUser = currentUser;
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
    }

    @Transactional
    public CompanyResponse create(CompanyCreateRequest request) {
        Company company = new Company();
        company.setOwnerId(currentUser.id());
        company.setCompanyName(request.companyName());
        company.setAbout(request.about());
        company.setWebsiteUrl(request.websiteUrl());
        company.setCareersUrl(request.careersUrl());
        company.setLocation(request.location());
        company.setIndustry(request.industry());
        return toResponse(companyRepository.save(company));
    }

    @Transactional(readOnly = true)
    public List<CompanyResponse> list() {
        return companyRepository.findAllByOwnerIdOrderByCompanyNameAsc(currentUser.id())
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CompanyResponse get(Integer id) {
        return toResponse(findCompany(id));
    }

    @Transactional
    public CompanyResponse update(Integer id, CompanyCreateRequest request) {
        Company company = findCompany(id);
        company.setCompanyName(request.companyName());
        company.setAbout(request.about());
        company.setWebsiteUrl(request.websiteUrl());
        company.setCareersUrl(request.careersUrl());
        company.setLocation(request.location());
        company.setIndustry(request.industry());
        return toResponse(companyRepository.save(company));
    }

    @Transactional
    public void delete(Integer id) {
        Company company = findCompany(id);
        if (jobRepository.existsByCompany_IdAndCompany_OwnerId(id, currentUser.id())) {
            throw new ConflictException("Cannot delete a company that still has jobs");
        }
        companyRepository.delete(company);
    }

    private Company findCompany(Integer id) {
        return companyRepository.findByIdAndOwnerId(id, currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException("Company not found: " + id));
    }

    private CompanyResponse toResponse(Company company) {
        return new CompanyResponse(company.getId(), company.getCompanyName(), company.getAbout(),
                company.getWebsiteUrl(), company.getCareersUrl(), company.getLocation(), company.getIndustry());
    }
}
