/*
 *    eGov  SmartCity eGovernance suite aims to improve the internal efficiency,transparency,
 *    accountability and the service delivery of the government  organizations.
 *
 *     Copyright (C) 2017  eGovernments Foundation
 *
 *     The updated version of eGov suite of products as by eGovernments Foundation
 *     is available at http://www.egovernments.org
 */

var SUPPLIER_CREATE_DRAFT_KEY = 'egf_supplier_create_draft_v1';

jQuery('#btnsearch').click(function(e) {
	callAjaxSearch();
});

$(document).ready(function() {
	var isEditMode = $('#isEditMode').val() === 'true';
	var isCreateForm = !isEditMode && $('#registerationNoGroup').length > 0;
	if (isCreateForm) {
		restoreSupplierCreateDraft();
	}

	var initialType = $('input[name=supplierType]:checked').val();
	if (!initialType && !isEditMode && $('#supplierTypeFirm').length) {
		$('#supplierTypeFirm').prop('checked', true);
		initialType = 'FIRM';
	}
	refreshViewFromRadionOptionValue(initialType, true);
	toggleMsmeUrn(true);
	toggleBlacklistReason(true);

	$('input[type=radio][name=supplierType]').change(function() {
		refreshViewFromRadionOptionValue(this.value, false);
	});

	$('#msme').change(function() {
		toggleMsmeUrn(false);
	});

	$('#status').change(function() {
		toggleBlacklistReason(false);
	});

	$('#sameAsCorrespondence').change(function() {
		syncSameAsCorrespondence(this.checked);
	});

	$('.corr-addr').on('input change', function() {
		if ($('#sameAsCorrespondence').is(':checked')) {
			syncSameAsCorrespondence(true);
		}
		syncLegacyAddresses();
	});

	$('.perm-addr').on('input change', function() {
		syncLegacyAddresses();
	});

	if ($('#sameAsCorrespondence').is(':checked')) {
		syncSameAsCorrespondence(true);
	}

	$('#tinNumber').on('input blur', function() {
		handleGstinAutofill();
	});

	$('#panNumber').on('input blur', function() {
		var val = $(this).val();
		if (val) {
			$(this).val(val.toUpperCase());
		}
		handlePanVerify();
	});

	$('#ifscCode').on('input blur', function() {
		var val = $(this).val();
		if (val) {
			$(this).val(val.toUpperCase());
		}
		handleIfscVerify();
	});

	if (isCreateForm) {
		$('#supplierform').on('input change', 'input, select, textarea', function() {
			saveSupplierCreateDraft();
		});
	}
});

function refreshViewFromRadionOptionValue(optionValue, isFromPageLoad) {

	if (optionValue === 'FIRM') {
		$('#registerationNoGroup').show();
		$('#registrationNumberLabel').text('Registration No');
		$('#registrationNoMandatory').show();
		$('#registrationNumber').attr('required', 'required').attr('maxlength', '21').attr('placeholder', '');
		$('#websiteUrlGroup').hide();
		if (!isFromPageLoad) {
			$('#websiteUrl').val('');
		}
	} else if (optionValue === 'COMPANY') {
		$('#registerationNoGroup').show();
		$('#registrationNumberLabel').text('CIN (Corporate Identification Number)');
		$('#registrationNoMandatory').show();
		$('#registrationNumber').attr('required', 'required').attr('maxlength', '21')
			.attr('placeholder', 'U45200MH2010PTC012345');
		$('#websiteUrlGroup').show();
	} else if (optionValue === 'LLP') {
		$('#registerationNoGroup').show();
		$('#registrationNumberLabel').text('LLPIN (LLP Identification Number)');
		$('#registrationNoMandatory').show();
		$('#registrationNumber').attr('required', 'required').attr('maxlength', '21')
			.attr('placeholder', 'AAB-1234');
		$('#websiteUrlGroup').show();
	} else {
		$('#registerationNoGroup').hide();
		$('#registrationNumber').removeAttr('required');
		$('#websiteUrlGroup').hide();
		if (!isFromPageLoad) {
			$('#registrationNumber').val('');
			$('#websiteUrl').val('');
		}
	}
}

function toggleMsmeUrn(isFromPageLoad) {
	if ($('#msme').val() === 'true') {
		$('#urnNumberGroup').show();
		$('#urnNumber').attr('required', 'required');
	} else {
		$('#urnNumberGroup').hide();
		$('#urnNumber').removeAttr('required');
		if (!isFromPageLoad) {
			$('#urnNumber').val('');
		}
	}
}

function toggleBlacklistReason(isFromPageLoad) {
	var selectedText = ($('#status option:selected').text() || '').trim().toLowerCase();
	if (selectedText === 'blacklisted' || selectedText === 'debarred' || selectedText === 'blacklisted/debarred') {
		$('#blacklistFieldsGroup').show();
		$('#blacklistReason').attr('required', 'required');
		$('#orderReference').attr('required', 'required');
	} else {
		$('#blacklistFieldsGroup').hide();
		$('#blacklistReason').removeAttr('required');
		$('#orderReference').removeAttr('required');
		if (!isFromPageLoad) {
			$('#blacklistReason').val('');
			$('#orderReference').val('');
		}
	}
}

function syncSameAsCorrespondence(checked) {
	if (checked) {
		$('#permAddressLine1').val($('#corrAddressLine1').val());
		$('#permAddressLine2').val($('#corrAddressLine2').val());
		$('#permCity').val($('#corrCity').val());
		$('#permState').val($('#corrState').val());
		$('#permPincode').val($('#corrPincode').val());
	}
	$('.perm-addr').prop('readonly', checked);
	$('#permState').css('pointer-events', checked ? 'none' : '');
	$('#permState').css('background-color', checked ? '#f8fafc' : '');
	syncLegacyAddresses();
}

function syncLegacyAddresses() {
	var corr = composeAddress(
		$('#corrAddressLine1').val(),
		$('#corrAddressLine2').val(),
		$('#corrCity').val(),
		$('#corrState').val(),
		$('#corrPincode').val()
	);
	if (corr) {
		$('#correspondenceAddress').val(corr);
	}
	var perm = composeAddress(
		$('#permAddressLine1').val(),
		$('#permAddressLine2').val(),
		$('#permCity').val(),
		$('#permState').val(),
		$('#permPincode').val()
	);
	if (perm) {
		$('#paymentAddress').val(perm);
	}
}

function composeAddress(line1, line2, city, state, pincode) {
	var parts = [];
	if (line1 && $.trim(line1)) parts.push($.trim(line1));
	if (line2 && $.trim(line2)) parts.push($.trim(line2));
	if (city && $.trim(city)) parts.push($.trim(city));
	if (state && $.trim(state)) parts.push($.trim(state));
	if (pincode && $.trim(pincode)) parts.push($.trim(pincode));
	var joined = parts.join(', ');
	return joined.length > 250 ? joined.substring(0, 250) : joined;
}

var lastVerifiedGstin = '';
var lastVerifiedPan = '';
var lastVerifiedIfsc = '';

function setVerifyMsg(selector, text, color) {
	var el = $(selector);
	if (el.length) {
		el.text(text || '').css('color', color || '#6b7280');
	}
}

function handleGstinAutofill() {
	var gst = $.trim($('#tinNumber').val() || '').toUpperCase();
	$('#tinNumber').val(gst);
	if (gst.length >= 12) {
		var panPart = gst.substring(2, 12);
		if (/^[A-Z]{5}[0-9]{4}[A-Z]$/.test(panPart)) {
			$('#panNumber').val(panPart);
		}
	}
	if ($('#isLegacyRecord').val() === 'true' || gst === '' || gst === 'NIL') {
		return;
	}
	if (gst.length < 15) {
		setVerifyMsg('#gstinVerifyMsg', '', '');
		return;
	}
	if (gst === lastVerifiedGstin) {
		return;
	}
	lastVerifiedGstin = gst;
	setVerifyMsg('#gstinVerifyMsg', 'Verifying GSTIN...', '#6b7280');
	$.getJSON('/services/EGF/vendor/verify/gstin', { gstin: gst })
		.done(function(res) {
			if (res && res.verified) {
				if (res.state) {
					$('#gstRegisteredState').val(res.state);
				}
				if (res.pan) {
					$('#panNumber').val(res.pan);
					handlePanVerify();
				}
				var displayName = res.tradeName || res.legalName;
				var info = displayName ? ('Verified: ' + displayName) : 'GSTIN verified';
				if (res.state) {
					info += ' (' + res.state + ')';
				}
				setVerifyMsg('#gstinVerifyMsg', info, '#15803d');
			} else if (res && res.serviceAvailable === false) {
				setVerifyMsg('#gstinVerifyMsg', res.errorMessage || 'Verification service unavailable.', '#b45309');
			} else {
				$('#gstRegisteredState').val('');
				setVerifyMsg('#gstinVerifyMsg', (res && res.errorMessage) || 'Invalid GSTIN.', '#dc2626');
			}
		})
		.fail(function() {
			lastVerifiedGstin = '';
			setVerifyMsg('#gstinVerifyMsg', 'Unable to verify GSTIN right now.', '#b45309');
		});
}

function handlePanVerify() {
	var pan = $.trim($('#panNumber').val() || '').toUpperCase();
	$('#panNumber').val(pan);
	if ($('#isLegacyRecord').val() === 'true') {
		return;
	}
	if (pan.length < 10) {
		setVerifyMsg('#panVerifyMsg', '', '');
		return;
	}
	if (pan === lastVerifiedPan) {
		return;
	}
	lastVerifiedPan = pan;
	setVerifyMsg('#panVerifyMsg', 'Verifying PAN...', '#6b7280');
	$.getJSON('/services/EGF/vendor/verify/pan', { pan: pan })
		.done(function(res) {
			if (res && res.verified) {
				setVerifyMsg('#panVerifyMsg', res.fullName ? ('Verified: ' + res.fullName) : 'PAN verified', '#15803d');
			} else if (res && res.serviceAvailable === false) {
				setVerifyMsg('#panVerifyMsg', res.errorMessage || 'Verification service unavailable.', '#b45309');
			} else {
				setVerifyMsg('#panVerifyMsg', (res && res.errorMessage) || 'Invalid PAN.', '#dc2626');
			}
		})
		.fail(function() {
			lastVerifiedPan = '';
			setVerifyMsg('#panVerifyMsg', 'Unable to verify PAN right now.', '#b45309');
		});
}

function handleIfscVerify() {
	var ifsc = $.trim($('#ifscCode').val() || '').toUpperCase();
	$('#ifscCode').val(ifsc);
	if (ifsc.length < 11) {
		setVerifyMsg('#ifscVerifyMsg', '', '');
		return;
	}
	if (ifsc === lastVerifiedIfsc) {
		return;
	}
	lastVerifiedIfsc = ifsc;
	setVerifyMsg('#ifscVerifyMsg', 'Verifying IFSC...', '#6b7280');
	$.getJSON('/services/EGF/vendor/verify/ifsc', { ifsc: ifsc })
		.done(function(res) {
			if (res && res.verified) {
				var label = [res.bank, res.branch, res.city].filter(Boolean).join(', ');
				setVerifyMsg('#ifscVerifyMsg', label ? ('Verified: ' + label) : 'IFSC verified', '#15803d');
			} else if (res && res.serviceAvailable === false) {
				setVerifyMsg('#ifscVerifyMsg', res.errorMessage || 'IFSC lookup service unavailable.', '#b45309');
			} else {
				setVerifyMsg('#ifscVerifyMsg', (res && res.errorMessage) || 'Invalid IFSC code.', '#dc2626');
			}
		})
		.fail(function() {
			lastVerifiedIfsc = '';
			setVerifyMsg('#ifscVerifyMsg', 'Unable to verify IFSC right now.', '#b45309');
		});
}

function syncSupplierCreateBeforeSubmit() {
	if ($('#sameAsCorrespondence').is(':checked')) {
		syncSameAsCorrespondence(true);
	} else {
		syncLegacyAddresses();
	}
}

function validateSupplierCreateForm() {
	var isLegacy = $('#isLegacyRecord').val() === 'true';
	var type = $('input[name=supplierType]:checked').val();
	var reg = $.trim($('#registrationNumber').val() || '').toUpperCase();
	if (type === 'COMPANY') {
		if (!/^[A-Z]{1}[0-9]{5}[A-Z]{2}[0-9]{4}[A-Z]{3}[0-9]{6}$/.test(reg)) {
			bootbox.alert('Enter valid 21-character CIN (e.g. U45200MH2010PTC012345)');
			return false;
		}
	} else if (type === 'LLP') {
		if (!/^[A-Z]{3}-[0-9]{4}$/.test(reg)) {
			bootbox.alert('Enter valid LLPIN (e.g. AAB-1234)');
			return false;
		}
	}

	var statusText = ($('#status option:selected').text() || '').trim().toLowerCase();
	if (statusText === 'blacklisted' || statusText === 'debarred' || statusText === 'blacklisted/debarred') {
		if (!$.trim($('#blacklistReason').val() || '')) {
			bootbox.alert('Blacklist Reason is mandatory when Status is Blacklisted or Debarred');
			return false;
		}
		if (!$.trim($('#orderReference').val() || '')) {
			bootbox.alert('Order Reference is mandatory when Status is Blacklisted or Debarred');
			return false;
		}
	}

	if ($('#msme').val() === 'true' && !$.trim($('#urnNumber').val() || '')) {
		bootbox.alert('Enter URN is mandatory when MSME is Yes');
		return false;
	}

	var website = $.trim($('#websiteUrl').val() || '');
	if (website && !/^https?:\/\/[^\s/$.?#].[^\s]*$/i.test(website)) {
		bootbox.alert('Enter valid Website URL (starting with http:// or https://)');
		return false;
	}

	var fax = $.trim($('#faxNumber').val() || '');
	if (fax && !/^[+]?[0-9\-\s]{6,20}$/.test(fax)) {
		bootbox.alert('Enter valid Fax Number');
		return false;
	}

	var corrPin = $.trim($('#corrPincode').val() || '');
	var permPin = $.trim($('#permPincode').val() || '');
	if (!isLegacy) {
		if (!/^[0-9]{6}$/.test(corrPin) || !/^[0-9]{6}$/.test(permPin)) {
			bootbox.alert('PIN Code must be 6 digits for Correspondence and Permanent Address');
			return false;
		}
	} else {
		if ((corrPin && !/^[0-9]{6}$/.test(corrPin)) || (permPin && !/^[0-9]{6}$/.test(permPin))) {
			bootbox.alert('PIN Code must be 6 digits');
			return false;
		}
	}

	var mobile = $.trim($('#mobileNumber').val() || '');
	if (!/^[6-9][0-9]{9}$/.test(mobile)) {
		bootbox.alert('Mobile Number must be 10 digits starting with 6-9');
		return false;
	}

	var gst = $.trim($('#tinNumber').val() || '').toUpperCase();
	if (!isLegacy && gst && !/^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$/.test(gst)) {
		bootbox.alert('Enter valid 15-character GSTIN (e.g. 27AABCU9603R1ZN)');
		return false;
	}

	var pan = $.trim($('#panNumber').val() || '').toUpperCase();
	if (pan && !/^[A-Z]{5}[0-9]{4}[A-Z]$/.test(pan)) {
		bootbox.alert('Enter PAN No in correct format - XXXXX1234X');
		return false;
	}

	var ifsc = $.trim($('#ifscCode').val() || '').toUpperCase();
	if (!isLegacy && ifsc && !/^[A-Z]{4}0[A-Z0-9]{6}$/.test(ifsc)) {
		bootbox.alert('IFSC Code must be 11 characters (4 letters + 0 + 6 alphanumerics)');
		return false;
	}

	var acct = $.trim($('#bankAccount').val() || '');
	if (!isLegacy && acct && !/^[0-9]{9,18}$/.test(acct)) {
		bootbox.alert('Bank Account Number must be 9 to 18 digits');
		return false;
	}

	return true;
}

function saveSupplierCreateDraft() {
	try {
		if (!window.sessionStorage) return;
		var form = document.getElementById('supplierform');
		if (!form) return;
		var draft = {};
		$(form).find('input[name], select[name], textarea[name]').each(function() {
			var $el = $(this);
			var name = $el.attr('name');
			if (!name || name === 'supplier' || $el.attr('type') === 'hidden') return;
			if ($el.attr('type') === 'radio') {
				if ($el.is(':checked')) draft[name] = $el.val();
			} else if ($el.attr('type') === 'checkbox') {
				draft[name] = $el.is(':checked');
			} else {
				draft[name] = $el.val();
			}
		});
		window.sessionStorage.setItem(SUPPLIER_CREATE_DRAFT_KEY, JSON.stringify(draft));
	} catch (e) {
	}
}

function restoreSupplierCreateDraft() {
	try {
		if (!window.sessionStorage) return;
		var raw = window.sessionStorage.getItem(SUPPLIER_CREATE_DRAFT_KEY);
		if (!raw) return;
		var draft = JSON.parse(raw);
		var form = document.getElementById('supplierform');
		if (!form || !draft) return;
		Object.keys(draft).forEach(function(name) {
			var $els = $(form).find('[name="' + name + '"]');
			if (!$els.length) return;
			var type = $els.first().attr('type');
			if (type === 'radio') {
				$els.filter('[value="' + draft[name] + '"]').prop('checked', true);
			} else if (type === 'checkbox') {
				$els.prop('checked', !!draft[name]);
			} else if (!$els.val()) {
				$els.val(draft[name]);
			}
		});
	} catch (e) {
	}
}

function clearSupplierCreateDraft() {
	try {
		if (window.sessionStorage) {
			window.sessionStorage.removeItem(SUPPLIER_CREATE_DRAFT_KEY);
		}
	} catch (e) {
	}
}

function resetSupplierCreateForm(form) {
	clearSupplierCreateDraft();
	form.reset();
	$('#supplierTypeFirm').prop('checked', true);
	refreshViewFromRadionOptionValue('FIRM', false);
	$('#msme').val('');
	toggleMsmeUrn(false);
	toggleBlacklistReason(false);
	$('#sameAsCorrespondence').prop('checked', false);
	syncSameAsCorrespondence(false);
}

function getFormData($form) {
	var unindexed_array = $form.serializeArray();
	var indexed_array = {};
	$.map(unindexed_array, function(n) {
		indexed_array[n['name']] = n['value'];
	});
	return indexed_array;
}

function callAjaxSearch() {
	drillDowntableContainer = jQuery('#resultTable');
	jQuery('.report-section').removeClass('display-hide');
	reportdatatable = drillDowntableContainer.dataTable({
		ajax : {
			url : '/services/EGF/supplier/ajaxsearch/' + $('#mode').val(),
			type : 'POST',
			data : getFormData(jQuery('form'))
		},
		fnRowCallback : function(row, data) {
			$(row).on('click', function(event) {
				window.open('/services/EGF/supplier/' + $('#mode').val() + '/' + data.id,
					'', 'width=800, height=600');
			});
		},
		bDestroy : true,
		sDom : "<'row'<'col-xs-12 hidden col-right'f>r>t<'row'<'col-xs-3'i><'col-xs-3 col-right'l><'col-xs-3 col-right'<'export-data'T>><'col-xs-3 text-right'p>>",
		aLengthMenu : [ [ 10, 25, 50, -1 ], [ 10, 25, 50, 'All' ] ],
		oTableTools : {
			sSwfPath : '../../../../../../../resources/global/swf/copy_csv_xls_pdf.swf',
			aButtons : [ 'xls', 'pdf', 'print' ]
		},
		aaSorting : [],
		columns : [
			{ data : 'name', sClass : 'text-left' },
			{ data : 'code', sClass : 'text-left' },
			{ data : 'status', sClass : 'text-left' }
		]
	});
}
