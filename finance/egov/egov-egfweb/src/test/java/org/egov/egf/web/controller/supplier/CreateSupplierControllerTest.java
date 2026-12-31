package org.egov.egf.web.controller.supplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Date;

import org.egov.commons.EgwStatus;
import org.egov.commons.dao.EgwStatusHibernateDAO;
import org.egov.egf.commons.bank.service.CreateBankService;
import org.egov.egf.masters.services.SupplierService;
import org.egov.enums.SupplierTypeEnum;
import org.egov.infra.microservice.utils.MicroserviceUtils;
import org.egov.infra.workflow.matrix.service.CustomizedWorkFlowService;
import org.egov.model.masters.Supplier;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.context.MessageSource;
import org.springframework.ui.ConcurrentModel;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

@RunWith(MockitoJUnitRunner.class)
public class CreateSupplierControllerTest {

    @Mock
    private CreateBankService createBankService;

    @Mock
    private EgwStatusHibernateDAO egwStatusHibDAO;

    @Mock
    private SupplierService supplierService;

    @Mock
    private MessageSource messageSource;

    @Mock
    private CustomizedWorkFlowService customizedWorkFlowService;

    @Mock
    private MicroserviceUtils microserviceUtils;

    @InjectMocks
    private CreateSupplierController controller;

    @Before
    public void setUp() {
        when(createBankService.getByIsActiveTrueOrderByName()).thenReturn(Collections.emptyList());
        when(egwStatusHibDAO.getStatusByModule(any())).thenReturn(Collections.emptyList());
    }

    @Test
    public void testShowNewFormDefaultsFirmAndLoadsMasters() {
        final ConcurrentModel model = new ConcurrentModel();
        final String view = controller.showNewForm(new Supplier(), model);

        assertEquals("supplier-new", view);
        final Supplier s = (Supplier) model.getAttribute("supplier");
        assertEquals(SupplierTypeEnum.FIRM, s.getSupplierType());
        assertTrue(model.containsAttribute("states"));
        assertTrue(model.containsAttribute("gstStateCodesJson"));
    }

    @Test
    public void testCreateCompanyWithGstinAutofillAndSameAsCorrespondence() throws Exception {
        final Supplier supplier = new Supplier();
        supplier.setCode("SUP100");
        supplier.setName("Apex Traders");
        supplier.setSupplierType(SupplierTypeEnum.COMPANY);
        supplier.setRegistrationNumber("U45200MH2010PTC012345");
        supplier.setSameAsCorrespondence(Boolean.TRUE);
        supplier.setCorrAddressLine1("Plot 1");
        supplier.setCorrCity("Mumbai");
        supplier.setCorrState("MAHARASHTRA");
        supplier.setCorrPincode("400001");
        supplier.setContactPerson("Raj");
        supplier.setMobileNumber("9876543210");
        supplier.setTinNumber("27aabcu9603r1zn");
        supplier.setMsme(Boolean.TRUE);
        supplier.setUrnNumber("udyam-mh-01-0001111");
        final EgwStatus active = new EgwStatus();
        active.setCode("Active");
        supplier.setStatus(active);

        when(supplierService.create(any(Supplier.class))).thenAnswer(inv -> {
            final Supplier s = inv.getArgument(0);
            s.setId(50L);
            return s;
        });
        when(messageSource.getMessage(any(), any(), any())).thenReturn("Success");

        final BindingResult errors = new BeanPropertyBindingResult(supplier, "supplier");
        final String view = controller.create(supplier, errors, null, null, null, new ConcurrentModel(), new RedirectAttributesModelMap());

        assertFalse(errors.hasErrors());
        assertEquals("redirect:/supplier/result/50/create", view);
        assertEquals("AABCU9603R", supplier.getPanNumber());
        assertEquals("MAHARASHTRA", supplier.getGstRegisteredState());
        assertEquals("Plot 1", supplier.getPermAddressLine1());
    }

    @Test
    public void testCreateFailsWhenBlacklistedWithoutReasonOrInvalidLlpin() throws Exception {
        final Supplier supplier = new Supplier();
        supplier.setCode("SUP101");
        supplier.setName("LLP Vendor");
        supplier.setSupplierType(SupplierTypeEnum.LLP);
        supplier.setRegistrationNumber("INVALID");
        supplier.setCorrAddressLine1("Line 1");
        supplier.setCorrCity("Delhi");
        supplier.setCorrState("DELHI");
        supplier.setCorrPincode("110001");
        supplier.setPermAddressLine1("Line 1");
        supplier.setPermCity("Delhi");
        supplier.setPermState("DELHI");
        supplier.setPermPincode("110001");
        supplier.setContactPerson("Amit");
        supplier.setMobileNumber("9876543210");
        final EgwStatus blacklisted = new EgwStatus();
        blacklisted.setCode("Blacklisted");
        supplier.setStatus(blacklisted);

        final BindingResult errors = new BeanPropertyBindingResult(supplier, "supplier");
        final String view = controller.create(supplier, errors, null, null, null, new ConcurrentModel(), new RedirectAttributesModelMap());

        assertEquals("supplier-new", view);
        assertTrue(errors.hasFieldErrors("registrationNumber"));
        assertTrue(errors.hasFieldErrors("blacklistReason"));
        assertTrue(errors.hasFieldErrors("orderReference"));
    }

    @Test
    public void testEditAndUpdateLegacySupplierPreservesCodeAndFlatAddresses() {
        final Supplier existing = new Supplier();
        existing.setId(5L);
        existing.setCode("LEGSUP01");
        existing.setName("Legacy Traders");
        existing.setSupplierType(SupplierTypeEnum.INDIVIDUALS);
        existing.setCorrespondenceAddress("#12 MG Road, Bangalore");
        existing.setPaymentAddress("#45 Indiranagar, Bangalore");
        existing.setTinNumber("29ABCDE1234F1Z5");
        existing.setPanNumber("ABCDE1234F");

        when(supplierService.getById(5L)).thenReturn(existing);

        final ConcurrentModel editModel = new ConcurrentModel();
        final String editView = controller.edit(5L, editModel, new RedirectAttributesModelMap());
        assertEquals("supplier-edit", editView);
        assertEquals(Boolean.TRUE, editModel.getAttribute("isLegacyRecord"));
        assertEquals(SupplierTypeEnum.INDIVIDUALS, existing.getSupplierType());
        assertEquals("KARNATAKA", existing.getGstRegisteredState());
        assertEquals("Legacy Traders", existing.getPreviousName());

        // Simulate fresh DB load on subsequent POST /update/5 request
        final Date originalCreatedDate = new Date(1700000000000L);
        final Supplier dbExisting = new Supplier();
        dbExisting.setId(5L);
        dbExisting.setCode("LEGSUP01");
        dbExisting.setName("Legacy Traders");
        dbExisting.setSupplierType(SupplierTypeEnum.INDIVIDUALS);
        dbExisting.setCorrespondenceAddress("#12 MG Road, Bangalore");
        dbExisting.setPaymentAddress("#45 Indiranagar, Bangalore");
        dbExisting.setTinNumber("29ABCDE1234F1Z5");
        dbExisting.setPanNumber("ABCDE1234F");
        dbExisting.setCreatedBy(99L);
        dbExisting.setCreatedDate(originalCreatedDate);
        when(supplierService.getById(5L)).thenReturn(dbExisting);

        // Submitted form has id == null (simulating initBinder disallowing "id")
        final Supplier submitted = new Supplier();
        submitted.setCode("HACKED_CODE");
        submitted.setName("Legacy Traders Updated");
        submitted.setCorrespondenceAddress("#12 MG Road, Bangalore");
        submitted.setContactPerson("Suresh");
        submitted.setMobileNumber("9876543210");
        final EgwStatus active = new EgwStatus();
        active.setCode("Active");
        submitted.setStatus(active);

        final BindingResult errors = new BeanPropertyBindingResult(submitted, "supplier");
        final String updateView = controller.update(5L, submitted, errors, null, null, null, new ConcurrentModel(), new RedirectAttributesModelMap());

        assertFalse(errors.hasErrors());
        assertEquals("redirect:/supplier/result/5/view", updateView);
        assertEquals(Long.valueOf(5L), dbExisting.getId());
        assertEquals("LEGSUP01", dbExisting.getCode());
        assertEquals("29ABCDE1234F1Z5", dbExisting.getTinNumber());
        assertEquals("ABCDE1234F", dbExisting.getPanNumber());
        assertEquals(Long.valueOf(99L), dbExisting.getCreatedBy());
        assertEquals(originalCreatedDate, dbExisting.getCreatedDate());
        assertEquals("#45 Indiranagar, Bangalore", dbExisting.getPaymentAddress());
        assertEquals("Legacy Traders", dbExisting.getPreviousName());
        assertEquals("Legacy Traders Updated", dbExisting.getName());
        verify(supplierService).update(dbExisting);
    }

    @Test
    public void testViewSupplier() {
        final Supplier existing = new Supplier();
        existing.setId(7L);
        existing.setName("View Supplier");
        when(supplierService.getById(7L)).thenReturn(existing);

        final ConcurrentModel model = new ConcurrentModel();
        final String view = controller.view(7L, model);

        assertEquals("supplier-view", view);
        assertEquals("view", model.getAttribute("mode"));
    }
}
