package org.egov.egf.masters.services;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.egov.commons.Accountdetailkey;
import org.egov.commons.Accountdetailtype;
import org.egov.commons.service.AccountDetailKeyService;
import org.egov.commons.service.AccountdetailtypeService;
import org.egov.egf.masters.repository.SupplierRepository;
import org.egov.enums.SupplierTypeEnum;
import org.egov.infra.config.core.ApplicationThreadLocals;
import org.egov.infra.validation.exception.ValidationException;
import org.egov.model.masters.Supplier;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class SupplierServiceTest {

    @Mock
    private SupplierRepository supplierRepository;

    @Mock
    private AccountDetailKeyService accountDetailKeyService;

    @Mock
    private AccountdetailtypeService accountdetailtypeService;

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
    public void testCreatePopulatesLegacyAddressesAndAccountDetailKey() {
        final Supplier supplier = new Supplier();
        supplier.setCode("SUP001");
        supplier.setName("Apex Suppliers");
        supplier.setSupplierType(SupplierTypeEnum.COMPANY);
        supplier.setRegistrationNumber("U45200MH2015PTC098765");
        supplier.setTinNumber("06aabca1234f1z5");
        supplier.setPanNumber("aabca1234f");
        supplier.setSameAsCorrespondence(Boolean.TRUE);
        supplier.setCorrAddressLine1("Plot 12");
        supplier.setCorrAddressLine2("Sector 18");
        supplier.setCorrCity("Gurugram");
        supplier.setCorrState("HARYANA");
        supplier.setCorrPincode("122015");
        supplier.setMsme(Boolean.TRUE);
        supplier.setUrnNumber("udyam-hr-01-0001234");

        final Accountdetailtype detailType = new Accountdetailtype();
        detailType.setName("Supplier");
        when(accountdetailtypeService.findByName("Supplier")).thenReturn(detailType);
        when(supplierRepository.existsByCodeIgnoreCase("SUP001")).thenReturn(false);
        when(supplierRepository.existsByTinNumberIgnoreCase("06AABCA1234F1Z5")).thenReturn(false);
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(inv -> {
            final Supplier s = inv.getArgument(0);
            s.setId(10L);
            return s;
        });

        final Supplier saved = supplierService.create(supplier);

        assertEquals("Plot 12, Sector 18, Gurugram, HARYANA, 122015", saved.getCorrespondenceAddress());
        assertEquals("Plot 12, Sector 18, Gurugram, HARYANA, 122015", saved.getPaymentAddress());
        assertEquals("06AABCA1234F1Z5", saved.getTinNumber());
        assertEquals("AABCA1234F", saved.getPanNumber());
        assertEquals("UDYAM-HR-01-0001234", saved.getUrnNumber());
        verify(accountDetailKeyService).create(any(Accountdetailkey.class));
    }

    @Test
    public void testUpdateExcludesCurrentIdAndPersistsPanGstin() {
        final Supplier supplier = new Supplier();
        supplier.setId(5L);
        supplier.setCode("SUP005");
        supplier.setName("Updated Supplier");
        supplier.setSupplierType(SupplierTypeEnum.LLP);
        supplier.setRegistrationNumber("AAB-1234");
        supplier.setTinNumber("27AABCU9603R1ZN");
        supplier.setPanNumber("AABCU9603R");
        supplier.setCorrAddressLine1("Line 1");
        supplier.setCorrCity("Mumbai");
        supplier.setCorrState("MAHARASHTRA");
        supplier.setCorrPincode("400001");

        when(supplierRepository.existsByCodeIgnoreCaseAndIdNot("SUP005", 5L)).thenReturn(false);
        when(supplierRepository.existsByTinNumberIgnoreCaseAndIdNot("27AABCU9603R1ZN", 5L)).thenReturn(false);
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(inv -> inv.getArgument(0));

        final Supplier updated = supplierService.update(supplier);

        assertEquals("27AABCU9603R1ZN", updated.getTinNumber());
        assertEquals("AABCU9603R", updated.getPanNumber());
        assertEquals("Line 1, Mumbai, MAHARASHTRA, 400001", updated.getCorrespondenceAddress());
        verify(supplierRepository).existsByTinNumberIgnoreCaseAndIdNot("27AABCU9603R1ZN", 5L);
        verify(supplierRepository, never()).existsByTinNumberIgnoreCase(any());
    }

    @Test
    public void testUpdateLegacyRecordPreservesLegacyAddressesAndNilGstin() {
        final Supplier legacy = new Supplier();
        legacy.setId(2L);
        legacy.setCode("LEG001");
        legacy.setName("Legacy Supplier");
        legacy.setSupplierType(SupplierTypeEnum.INDIVIDUALS);
        legacy.setTinNumber("NIL");
        legacy.setCorrespondenceAddress("#62 5th main road Bangalore");
        legacy.setPaymentAddress("#141 2nd Cross Bangalore");

        when(supplierRepository.existsByCodeIgnoreCaseAndIdNot("LEG001", 2L)).thenReturn(false);
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(inv -> inv.getArgument(0));

        final Supplier updated = supplierService.update(legacy);

        assertEquals("#62 5th main road Bangalore", updated.getCorrespondenceAddress());
        assertEquals("#141 2nd Cross Bangalore", updated.getPaymentAddress());
        verify(supplierRepository, never()).existsByTinNumberIgnoreCaseAndIdNot(any(), any());
    }

    @Test(expected = ValidationException.class)
    public void testDuplicateGstinThrowsValidationException() {
        final Supplier supplier = new Supplier();
        supplier.setCode("SUP002");
        supplier.setSupplierType(SupplierTypeEnum.INDIVIDUALS);
        supplier.setTinNumber("27AABCU9603R1ZN");

        when(supplierRepository.existsByCodeIgnoreCase("SUP002")).thenReturn(false);
        when(supplierRepository.existsByTinNumberIgnoreCase("27AABCU9603R1ZN")).thenReturn(true);

        supplierService.create(supplier);
    }

    @Test(expected = ValidationException.class)
    public void testMsmeYesWithoutUrnThrowsValidationException() {
        final Supplier supplier = new Supplier();
        supplier.setCode("SUP003");
        supplier.setSupplierType(SupplierTypeEnum.INDIVIDUALS);
        supplier.setMsme(Boolean.TRUE);

        when(supplierRepository.existsByCodeIgnoreCase("SUP003")).thenReturn(false);

        supplierService.create(supplier);
    }

    @Test
    public void testIndividualClearsRegistrationAndWebsite() {
        final Supplier supplier = new Supplier();
        supplier.setCode("SUP004");
        supplier.setSupplierType(SupplierTypeEnum.INDIVIDUALS);
        supplier.setRegistrationNumber("SHOULD_CLEAR");
        supplier.setWebsiteUrl("https://example.com");

        final Accountdetailtype detailType = new Accountdetailtype();
        detailType.setName("Supplier");
        when(accountdetailtypeService.findByName("Supplier")).thenReturn(detailType);
        when(supplierRepository.existsByCodeIgnoreCase("SUP004")).thenReturn(false);
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(inv -> {
            final Supplier s = inv.getArgument(0);
            s.setId(11L);
            return s;
        });

        final Supplier saved = supplierService.create(supplier);
        assertNull(saved.getRegistrationNumber());
        assertNull(saved.getWebsiteUrl());
    }
}
