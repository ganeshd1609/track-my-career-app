package com.Interview_Management.Backend.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.Interview_Management.Backend.company.Company;
import com.Interview_Management.Backend.company.CompanyRepository;
import com.Interview_Management.Backend.job.dto.JobCreateRequest;
import com.Interview_Management.Backend.service.JobService;
import com.Interview_Management.Backend.security.CurrentUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.mockito.Mockito.when;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class JobPersistenceIntegrationTest {
    @MockitoBean private CurrentUser currentUser;

    @Autowired
    private JobService jobService;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Test
    void createPersistsJobAndReturnsGeneratedIdAndCompany() {
        Company company = new Company();
        UUID owner = UUID.randomUUID();
        when(currentUser.id()).thenReturn(owner);
        company.setOwnerId(owner);
        company.setCompanyName("Job API Integration " + UUID.randomUUID());
        Company savedCompany = companyRepository.saveAndFlush(company);

        var response = jobService.create(new JobCreateRequest(
                "Backend Engineer", "Build backend services.", ApplicationStatus.PLANNED,
                null, null, "https://example.com/jobs/backend", null, savedCompany.getId(),
                "Bengaluru", WorkMode.HYBRID, JobType.FULL_TIME, "Java, Spring Boot",
                null, null, null, "Integration test", JobPriority.MEDIUM, null));

        assertNotNull(response.id());
        assertEquals(savedCompany.getId(), response.companyId());
        assertEquals(savedCompany.getCompanyName(), response.companyName());
        assertTrue(jobRepository.findById(response.id()).isPresent());
        assertEquals("Backend Engineer", jobRepository.findById(response.id()).orElseThrow().getJobTitle());
    }
}
