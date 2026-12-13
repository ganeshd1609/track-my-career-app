package com.Interview_Management.Backend.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.Interview_Management.Backend.activity.ApplicationActivityRepository;
import com.Interview_Management.Backend.common.exception.InvalidRequestException;
import com.Interview_Management.Backend.common.exception.ResourceNotFoundException;
import com.Interview_Management.Backend.company.Company;
import com.Interview_Management.Backend.company.CompanyRepository;
import com.Interview_Management.Backend.job.dto.JobCreateRequest;
import com.Interview_Management.Backend.service.JobService;
import com.Interview_Management.Backend.security.CurrentUser;
import java.util.UUID;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobRepository jobRepository;
    @Mock
    private CompanyRepository companyRepository;
    @Mock
    private ApplicationActivityRepository activityRepository;

    private JobService service;
    @Mock private CurrentUser currentUser;
    private final UUID owner = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new JobService(jobRepository, companyRepository, activityRepository, currentUser);
    }

    @Test
    void createDefaultsStatusAndRecordsCreationActivity() {
        Integer companyId = 42;
        Company company = org.mockito.Mockito.mock(Company.class);
        when(currentUser.id()).thenReturn(owner);
        when(companyRepository.findByIdAndOwnerId(companyId, owner)).thenReturn(Optional.of(company));
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create(createRequest(companyId));

        assertEquals(ApplicationStatus.PLANNED, response.appliedStatus());
        assertNull(response.appliedDate());
        verify(activityRepository).save(any());
    }

    @Test
    void createRejectsUnknownCompany() {
        Integer companyId = 42;
        when(currentUser.id()).thenReturn(owner);
        when(companyRepository.findByIdAndOwnerId(companyId, owner)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.create(createRequest(companyId)));
    }

    @Test
    void listRejectsPageSizesAboveFifty() {
        assertThrows(InvalidRequestException.class,
                () -> service.list(0, 51, null, null, null, null, null, null, null));
    }

    private JobCreateRequest createRequest(Integer companyId) {
        return new JobCreateRequest("Backend Engineer", null, null, null, null, null, null,
                companyId, null, null, null, null, null, null, null, null, null, null);
    }
}
