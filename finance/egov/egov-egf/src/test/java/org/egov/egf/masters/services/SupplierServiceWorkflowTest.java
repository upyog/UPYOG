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
import org.egov.egf.masters.repository.SupplierRepository;
import org.egov.enums.SupplierTypeEnum;
import org.egov.infra.config.core.ApplicationThreadLocals;
import org.egov.model.masters.Supplier;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class SupplierServiceWorkflowTest {

    @Mock
    private SupplierRepository supplierRepository;

    @Mock
    private AccountDetailKeyService accountDetailKeyService;

    @Mock
    private AccountdetailtypeService accountdetailtypeService;

    @Mock
    private EgwStatusHibernateDAO egwStatusHibDAO;

    @InjectMocks
    private SupplierService supplierService;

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
        final Supplier supplier = new Supplier();
        supplier.setCode("SUP900");
        supplier.setName("Pending Suppliers");
        supplier.setSupplierType(SupplierTypeEnum.COMPANY);
        supplier.setRegistrationNumber("U45200MH2010PTC012345");

        final EgwStatus pending = new EgwStatus();
        pending.setCode("Pending Approval");
        when(supplierRepository.existsByCodeIgnoreCase("SUP900")).thenReturn(false);
        when(egwStatusHibDAO.getStatusByModuleAndCode("Supplier", "Pending Approval")).thenReturn(pending);
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(inv -> {
            final Supplier s = inv.getArgument(0);
            if (s.getId() == null) {
                s.setId(90L);
            }
            return s;
        });

        final Supplier saved = supplierService.createWithWorkflow(supplier, 100L, "Please approve", "Forward");

        assertEquals("PENDING_CREATE", saved.getApprovalStatus());
        assertEquals("Pending Approval", saved.getStatus().getCode());
        verify(accountDetailKeyService, never()).create(any(Accountdetailkey.class));
    }

    @Test
    public void testApprovePendingCreateActivatesAndCreatesAccountDetailKey() {
        final Supplier supplier = new Supplier();
        supplier.setId(90L);
        supplier.setCode("SUP900");
        supplier.setName("Pending Suppliers");
        supplier.setApprovalStatus("PENDING_CREATE");
        final EgwStatus pending = new EgwStatus();
        pending.setCode("Pending Approval");
        supplier.setStatus(pending);

        final EgwStatus active = new EgwStatus();
        active.setCode("Active");
        final Accountdetailtype detailType = new Accountdetailtype();
        detailType.setName("Supplier");

        when(supplierRepository.findById(90L)).thenReturn(java.util.Optional.of(supplier));
        when(egwStatusHibDAO.getStatusByModuleAndCode("Supplier", "Active")).thenReturn(active);
        when(accountdetailtypeService.findByName("Supplier")).thenReturn(detailType);
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(inv -> inv.getArgument(0));

        final Supplier approved = supplierService.processWorkflowAction(90L, null, null, "Approved", "Approve");

        assertEquals("APPROVED", approved.getApprovalStatus());
        assertEquals("Active", approved.getStatus().getCode());
        verify(accountDetailKeyService).create(any(Accountdetailkey.class));
    }

    @Test
    public void testSubmitUpdateStagesPayloadWithoutOverwritingLiveRecordUntilApproved() {
        final Supplier existing = new Supplier();
        existing.setId(15L);
        existing.setCode("SUP015");
        existing.setName("Live Active Supplier");
        existing.setApprovalStatus("APPROVED");

        final Supplier edited = new Supplier();
        edited.setName("New Proposed Supplier");
        edited.setPreviousName("Live Active Supplier");
        edited.setSupplierType(SupplierTypeEnum.FIRM);
        edited.setRegistrationNumber("REG999");

        when(supplierRepository.save(any(Supplier.class))).thenAnswer(inv -> inv.getArgument(0));

        final Supplier staged = supplierService.submitUpdateForApproval(existing, edited, 100L, "Update", "Forward");

        assertEquals("PENDING_UPDATE", staged.getApprovalStatus());
        assertEquals("Live Active Supplier", staged.getName());
        assertNotNull(staged.getPendingPayload());

        when(supplierRepository.findById(15L)).thenReturn(java.util.Optional.of(staged));
        final Supplier approved = supplierService.processWorkflowAction(15L, null, null, "OK", "Approve");

        assertEquals("APPROVED", approved.getApprovalStatus());
        assertEquals("New Proposed Supplier", approved.getName());
        assertEquals("Live Active Supplier", approved.getPreviousName());
        assertNull(approved.getPendingPayload());
    }
}
