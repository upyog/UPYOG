package org.egov.egf.masters.services;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.egov.commons.Accountdetailkey;
import org.egov.commons.Accountdetailtype;
import org.egov.commons.EgwStatus;
import org.egov.commons.dao.EgwStatusHibernateDAO;
import org.egov.commons.service.AccountDetailKeyService;
import org.egov.commons.service.AccountdetailtypeService;
import org.egov.egf.masters.repository.ContractorRepository;
import org.egov.enums.ContractorTypeEnum;
import org.egov.infra.config.core.ApplicationThreadLocals;
import org.egov.model.masters.Contractor;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class ContractorServiceWorkflowTest {

    @Mock
    private ContractorRepository contractorRepository;

    @Mock
    private AccountDetailKeyService accountDetailKeyService;

    @Mock
    private AccountdetailtypeService accountdetailtypeService;

    @Mock
    private EgwStatusHibernateDAO egwStatusHibDAO;

    @InjectMocks
    private ContractorService contractorService;

    @Before
    public void setUp() {
        ApplicationThreadLocals.setUserId(1L);
    }

    @After
    public void tearDown() {
        ApplicationThreadLocals.clearValues();
    }

    @Test
    public void testCreateWithWorkflowSetsPendingAndDefersAccountDetailKey() {
        final Contractor contractor = new Contractor();
        contractor.setCode("CON900");
        contractor.setName("Pending Builders");
        contractor.setContractorType(ContractorTypeEnum.COMPANY);

        final EgwStatus pending = new EgwStatus();
        pending.setCode("Pending Approval");
        when(egwStatusHibDAO.getStatusByModuleAndCode("Contractor", "Pending Approval")).thenReturn(pending);
        when(contractorRepository.save(any(Contractor.class))).thenAnswer(inv -> {
            final Contractor c = inv.getArgument(0);
            if (c.getId() == null) {
                c.setId(90L);
            }
            return c;
        });

        final Contractor saved = contractorService.createWithWorkflow(contractor, 100L, "Please approve", "Forward");

        assertEquals("PENDING_CREATE", saved.getApprovalStatus());
        assertEquals("Pending Approval", saved.getStatus().getCode());
        verify(accountDetailKeyService, never()).create(any(Accountdetailkey.class));
    }

    @Test
    public void testApprovePendingCreateActivatesAndCreatesAccountDetailKey() {
        final Contractor contractor = new Contractor();
        contractor.setId(90L);
        contractor.setCode("CON900");
        contractor.setName("Pending Builders");
        contractor.setApprovalStatus("PENDING_CREATE");
        final EgwStatus pending = new EgwStatus();
        pending.setCode("Pending Approval");
        contractor.setStatus(pending);

        final EgwStatus active = new EgwStatus();
        active.setCode("Active");
        final Accountdetailtype detailType = new Accountdetailtype();
        detailType.setName("Contractor");

        when(contractorRepository.findById(90L)).thenReturn(java.util.Optional.of(contractor));
        when(egwStatusHibDAO.getStatusByModuleAndCode("Contractor", "Active")).thenReturn(active);
        when(accountdetailtypeService.findByName("Contractor")).thenReturn(detailType);
        when(contractorRepository.save(any(Contractor.class))).thenAnswer(inv -> inv.getArgument(0));

        final Contractor approved = contractorService.processWorkflowAction(90L, null, null, "Approved", "Approve");

        assertEquals("APPROVED", approved.getApprovalStatus());
        assertEquals("Active", approved.getStatus().getCode());
        verify(accountDetailKeyService).create(any(Accountdetailkey.class));
    }

    @Test
    public void testSubmitUpdateStagesPayloadWithoutOverwritingLiveRecordUntilApproved() {
        final Contractor existing = new Contractor();
        existing.setId(15L);
        existing.setCode("CON015");
        existing.setName("Live Active Name");
        existing.setApprovalStatus("APPROVED");

        final Contractor edited = new Contractor();
        edited.setName("New Proposed Name");
        edited.setContractorType(ContractorTypeEnum.FIRM);
        edited.setRegistrationNumber("REG999");

        when(contractorRepository.save(any(Contractor.class))).thenAnswer(inv -> inv.getArgument(0));

        final Contractor staged = contractorService.submitUpdateForApproval(existing, edited, 100L, "Update", "Forward");

        assertEquals("PENDING_UPDATE", staged.getApprovalStatus());
        assertEquals("Live Active Name", staged.getName());
        assertNotNull(staged.getPendingPayload());

        when(contractorRepository.findById(15L)).thenReturn(java.util.Optional.of(staged));
        final Contractor approved = contractorService.processWorkflowAction(15L, null, null, "OK", "Approve");

        assertEquals("APPROVED", approved.getApprovalStatus());
        assertEquals("New Proposed Name", approved.getName());
        assertNull(approved.getPendingPayload());
    }
}
