/*
 *    eGov  SmartCity eGovernance suite aims to improve the internal efficiency,transparency,
 *    accountability and the service delivery of the government  organizations.
 *
 *     Copyright (C) 2017  eGovernments Foundation
 *
 *     The updated version of eGov suite of products as by eGovernments Foundation
 *     is available at http://www.egovernments.org
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program. If not, see http://www.gnu.org/licenses/ or
 *     http://www.gnu.org/licenses/gpl.html .
 *
 *     In addition to the terms of the GPL license to be adhered to in using this
 *     program, the following additional terms are to be complied with:
 *
 *         1) All versions of this program, verbatim or modified must carry this
 *            Legal Notice.
 *            Further, all user interfaces, including but not limited to citizen facing interfaces,
 *            Urban Local Bodies interfaces, dashboards, mobile applications, of the program and any
 *            derived works should carry eGovernments Foundation logo on the top right corner.
 *
 *            For the logo, please refer http://egovernments.org/html/logo/egov_logo.png.
 *            For any further queries on attribution, including queries on brand guidelines,
 *            please contact contact@egovernments.org
 *
 *         2) Any misrepresentation of the origin of the material is prohibited. It
 *            is required that all modified versions of this material be marked in
 *            reasonable ways as different from the original version.
 *
 *         3) This license does not grant any rights to any user of the program
 *            with regards to rights under trademark law for use of the trade names
 *            or trademarks of eGovernments Foundation.
 *
 *   In case of any queries, you can reach eGovernments Foundation at contact@egovernments.org.
 *
 */

jQuery('#btnsearch').click(function(e) {
	callAjaxSearch();
});

$(document).ready(function(){	

	var isEditMode = $('#isEditMode').val() === 'true';
	var isCreateForm = !isEditMode && $('#registerationNoGroup').length > 0;
	if (isCreateForm) {
		restoreContractorCreateDraft();
	}

	var initialType = $('input[name=contractorType]:checked').val();
	if (!initialType && !isEditMode && $('#contractorTypeFirm').length) {
		$('#contractorTypeFirm').prop('checked', true);
		initialType = 'FIRM';
	}
	refreshViewFromRadionOptionValue(initialType, true);
	toggleMsmeUrn(true);
	toggleBlacklistReason(true);
	
	$('input[type=radio][name=contractorType]').change(function() {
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
		if (this.value) {
			this.value = this.value.toUpperCase();
		}
		handlePanVerify();
	});

	$('#ifscCode').on('input blur', function() {
		if (this.value) {
			this.value = this.value.toUpperCase();
		}
		handleIfscVerify();
	});

	if (isCreateForm) {
		$('#contractorform').on('input change', 'input, select, textarea', function() {
			saveContractorCreateDraft();
		});
	}
	
});

function refreshViewFromRadionOptionValue(optionValue, isFromPageLoad)
{
	var isCreateForm = $('#registerationNoGroup').length > 0;
	if (!isCreateForm) {
		if (!optionValue) {
		if ($.trim(regInput.val()) !== '') {
			regGroup.show();
			regInput.removeAttr('required');
			regLabel.html('Registration No');
		} else {
			regGroup.hide();
			regInput.removeAttr('required');
		}
		webGroup.hide();
		return;
	}

	if (optionValue === "FIRM") {
			$('#registerationNo').show();
			$('#registrationNumber').attr('required', 'required');
		} else if (optionValue === "INDIVIDUALS" || optionValue === "INDIVIDUAL") {
			$('#registerationNo').hide();
			$('#registrationNumber').removeAttr('required');
		}
		return;
	}

	var regGroup = $('#registerationNoGroup');
	var regInput = $('#registrationNumber');
	var regLabel = $('#registrationNoLabel');
	var regHint = $('#registrationNoHint');
	var webGroup = $('#websiteUrlGroup');
	var webInput = $('#websiteUrl');

	if (!optionValue) {
		if ($.trim(regInput.val()) !== '') {
			regGroup.show();
			regInput.removeAttr('required');
			regLabel.html('Registration No');
		} else {
			regGroup.hide();
			regInput.removeAttr('required');
		}
		webGroup.hide();
		return;
	}

	if (optionValue === "FIRM") {
		regGroup.show();
		regInput.attr('required', 'required').attr('maxlength', '21').attr('placeholder', '');
		regLabel.html('Registration No <span class="mandatory"></span>');
		regHint.text('').hide();
		webGroup.hide();
		if (!isFromPageLoad) {
			webInput.val('');
		}
	} else if (optionValue === "COMPANY") {
		regGroup.show();
		regInput.attr('required', 'required').attr('maxlength', '21').attr('placeholder', 'U45200MH2010PTC012345');
		regLabel.html('CIN (Corporate Identification Number) <span class="mandatory"></span>');
		regHint.text('').hide();
		webGroup.show();
	} else if (optionValue === "LLP") {
		regGroup.show();
		regInput.attr('required', 'required').attr('maxlength', '21').attr('placeholder', 'AAB-1234');
		regLabel.html('LLPIN (LLP Identification Number) <span class="mandatory"></span>');
		regHint.text('').hide();
		webGroup.show();
	} else if (optionValue === "INDIVIDUAL" || optionValue === "INDIVIDUALS") {
		regGroup.hide();
		regInput.removeAttr('required');
		if (!isFromPageLoad) {
			regInput.val('');
			webInput.val('');
		}
		webGroup.hide();
	}
}

function syncSameAsCorrespondence(isChecked) {
	if ($('#corrAddressLine1').length === 0) {
		return;
	}
	if (isChecked) {
		$('#permAddressLine1').val($('#corrAddressLine1').val()).prop('readonly', true);
		$('#permAddressLine2').val($('#corrAddressLine2').val()).prop('readonly', true);
		$('#permCity').val($('#corrCity').val()).prop('readonly', true);
		$('#permState').val($('#corrState').val()).prop('disabled', false);
		$('#permPincode').val($('#corrPincode').val()).prop('readonly', true);
	} else {
		$('#permAddressLine1, #permAddressLine2, #permCity, #permPincode').prop('readonly', false);
	}
	syncLegacyAddresses();
}

function syncLegacyAddresses() {
	if ($('#corrAddressLine1').length === 0) {
		return;
	}
	var corrParts = [
		$('#corrAddressLine1').val(),
		$('#corrAddressLine2').val(),
		$('#corrCity').val(),
		$('#corrState').val(),
		$('#corrPincode').val()
	].filter(function(v) { return v && $.trim(v) !== ''; });
	$('#correspondenceAddress').val(corrParts.join(', ').substring(0, 250));

	var permParts = [
		$('#permAddressLine1').val(),
		$('#permAddressLine2').val(),
		$('#permCity').val(),
		$('#permState').val(),
		$('#permPincode').val()
	].filter(function(v) { return v && $.trim(v) !== ''; });
	$('#paymentAddress').val(permParts.join(', ').substring(0, 250));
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
	var gstInput = $('#tinNumber');
	if (!gstInput.length) {
		return;
	}
	var gst = (gstInput.val() || '').toUpperCase().trim();
	gstInput.val(gst);

	if (gst.length >= 12) {
		$('#panNumber').val(gst.substring(2, 12));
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
	var panInput = $('#panNumber');
	if (!panInput.length || $('#isLegacyRecord').val() === 'true') {
		return;
	}
	var pan = (panInput.val() || '').toUpperCase().trim();
	panInput.val(pan);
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
	var ifscInput = $('#ifscCode');
	if (!ifscInput.length) {
		return;
	}
	var ifsc = (ifscInput.val() || '').toUpperCase().trim();
	ifscInput.val(ifsc);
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

function syncContractorCreateBeforeSubmit() {
	if ($('#sameAsCorrespondence').is(':checked')) {
		syncSameAsCorrespondence(true);
	} else {
		syncLegacyAddresses();
	}
	if ($('#isLegacyRecord').val() !== 'true') {
		handleGstinAutofill();
	}
}

function validateContractorCreateForm() {
	if ($('#registerationNoGroup').length === 0) {
		return true;
	}
	var isLegacy = $('#isLegacyRecord').val() === 'true';
	var type = $('input[name=contractorType]:checked').val();
	var regVal = ($('#registrationNumber').val() || '').trim().toUpperCase();
	if (type === 'COMPANY' && !/^[A-Z]{1}[0-9]{5}[A-Z]{2}[0-9]{4}[A-Z]{3}[0-9]{6}$/.test(regVal)) {
		bootbox.alert('Please enter a valid 21-character CIN (e.g. U45200MH2010PTC012345).');
		return false;
	}
	if (type === 'LLP' && !/^[A-Z]{3}-[0-9]{4}$/.test(regVal)) {
		bootbox.alert('Please enter a valid LLPIN (e.g. AAB-1234).');
		return false;
	}
	var mobile = ($('#mobileNumber').val() || '').trim();
	if (!/^[6-9][0-9]{9}$/.test(mobile)) {
		bootbox.alert('Mobile Number must be 10 digits starting with 6-9.');
		return false;
	}
	if ($('#msme').val() === 'true' && $.trim($('#urnNumber').val()) === '') {
		bootbox.alert('Please enter URN when MSME is Yes.');
		return false;
	}
	var statusText = ($('#status option:selected').text() || '').trim().toLowerCase();
	if (statusText === 'blacklisted' || statusText === 'debarred' || statusText === 'blacklisted/debarred') {
		if (($('#blacklistReason').val() || '').trim() === '') {
			bootbox.alert('Blacklist Reason is mandatory when Status is Blacklisted or Debarred.');
			return false;
		}
		if (($('#orderReference').val() || '').trim() === '') {
			bootbox.alert('Order Reference is mandatory when Status is Blacklisted or Debarred.');
			return false;
		}
	}
	var corrPin = ($('#corrPincode').val() || '').trim();
	var permPin = ($('#permPincode').val() || '').trim();
	if (isLegacy) {
		if ((corrPin !== '' && !/^[0-9]{6}$/.test(corrPin)) || (permPin !== '' && !/^[0-9]{6}$/.test(permPin))) {
			bootbox.alert('PIN Code must be 6 digits.');
			return false;
		}
		return true;
	}
	if (!/^[0-9]{6}$/.test(corrPin) || !/^[0-9]{6}$/.test(permPin)) {
		bootbox.alert('PIN Code must be 6 digits.');
		return false;
	}
	var ifsc = ($('#ifscCode').val() || '').trim().toUpperCase();
	if (!/^[A-Z]{4}0[A-Z0-9]{6}$/.test(ifsc)) {
		bootbox.alert('IFSC Code must be 11 characters (4 letters + 0 + 6 alphanumerics).');
		return false;
	}
	var acct = ($('#bankAccount').val() || '').trim();
	if (!/^[0-9]{9,18}$/.test(acct)) {
		bootbox.alert('Bank Account Number must be 9 to 18 digits.');
		return false;
	}
	var web = ($('#websiteUrl').val() || '').trim();
	if ((type === 'COMPANY' || type === 'LLP') && web !== '' && !/^https?:\/\/[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}.*$/.test(web)) {
		bootbox.alert('Please enter a valid Company Website URL (starting with http:// or https://).');
		return false;
	}
	return true;
}

function toggleMsmeUrn(isFromPageLoad) {
	if (!$('#msme').length) {
		return;
	}
	var isMsme = $('#msme').val() === 'true';
	if (isMsme) {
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

function resetContractorCreateForm(form) {
	clearContractorCreateDraft();
	form.reset();
	$('#contractorTypeFirm').prop('checked', true);
	$('#msme').val('');
	toggleMsmeUrn(true);
	toggleBlacklistReason(false);
	$('#sameAsCorrespondence').prop('checked', false);
	syncSameAsCorrespondence(false);
	refreshViewFromRadionOptionValue('FIRM', true);
}

var CONTRACTOR_CREATE_DRAFT_KEY = 'egf_contractor_create_draft';

function saveContractorCreateDraft() {
	if (!window.sessionStorage || $('#isEditMode').val() === 'true' || $('#registerationNoGroup').length === 0) {
		return;
	}
	try {
		var draft = {
			code: $('#code').val(),
			name: $('#name').val(),
			contractorType: $('input[name=contractorType]:checked').val(),
			registrationNumber: $('#registrationNumber').val(),
			status: $('#status').val(),
			msme: $('#msme').val(),
			urnNumber: $('#urnNumber').val(),
			corrAddressLine1: $('#corrAddressLine1').val(),
			corrAddressLine2: $('#corrAddressLine2').val(),
			corrCity: $('#corrCity').val(),
			corrState: $('#corrState').val(),
			corrPincode: $('#corrPincode').val(),
			sameAsCorrespondence: $('#sameAsCorrespondence').is(':checked'),
			permAddressLine1: $('#permAddressLine1').val(),
			permAddressLine2: $('#permAddressLine2').val(),
			permCity: $('#permCity').val(),
			permState: $('#permState').val(),
			permPincode: $('#permPincode').val(),
			contactPerson: $('#contactPerson').val(),
			mobileNumber: $('#mobileNumber').val(),
			email: $('#email').val(),
			faxNumber: $('#faxNumber').val(),
			websiteUrl: $('#websiteUrl').val(),
			narration: $('#narration').val(),
			tinNumber: $('#tinNumber').val(),
			panNumber: $('#panNumber').val(),
			gstRegisteredState: $('#gstRegisteredState').val(),
			epfNumber: $('#epfNumber').val(),
			esiNumber: $('#esiNumber').val(),
			bank: $('#bank').val(),
			ifscCode: $('#ifscCode').val(),
			bankAccount: $('#bankAccount').val()
		};
		window.sessionStorage.setItem(CONTRACTOR_CREATE_DRAFT_KEY, JSON.stringify(draft));
	} catch (e) {
		// Ignore storage quota/availability errors
	}
}

function restoreContractorCreateDraft() {
	if (!window.sessionStorage || $.trim($('.error-msg').text()) !== '') {
		return;
	}
	try {
		var raw = window.sessionStorage.getItem(CONTRACTOR_CREATE_DRAFT_KEY);
		if (!raw) {
			return;
		}
		var draft = JSON.parse(raw);
		if (!draft) {
			return;
		}
		var textFields = [
			'code', 'name', 'registrationNumber', 'status', 'msme', 'urnNumber',
			'corrAddressLine1', 'corrAddressLine2', 'corrCity', 'corrState', 'corrPincode',
			'permAddressLine1', 'permAddressLine2', 'permCity', 'permState', 'permPincode',
			'contactPerson', 'mobileNumber', 'email', 'faxNumber', 'websiteUrl', 'narration',
			'tinNumber', 'panNumber', 'gstRegisteredState', 'epfNumber', 'esiNumber',
			'bank', 'ifscCode', 'bankAccount'
		];
		$.each(textFields, function(_, id) {
			if (draft[id] !== undefined && draft[id] !== null && $('#' + id).length) {
				$('#' + id).val(draft[id]);
			}
		});
		if (draft.contractorType) {
			$('input[name=contractorType][value="' + draft.contractorType + '"]').prop('checked', true);
		}
		if (draft.sameAsCorrespondence) {
			$('#sameAsCorrespondence').prop('checked', true);
			syncSameAsCorrespondence(true);
		} else {
			syncLegacyAddresses();
		}
	} catch (e) {
		// Ignore malformed draft
	}
}

function clearContractorCreateDraft() {
	if (!window.sessionStorage) {
		return;
	}
	try {
		window.sessionStorage.removeItem(CONTRACTOR_CREATE_DRAFT_KEY);
	} catch (e) {
		// Ignore storage errors
	}
}
function getFormData($form) {
	var unindexed_array = $form.serializeArray();
	var indexed_array = {};

	$.map(unindexed_array, function(n, i) {
		indexed_array[n['name']] = n['value'];
	});

	return indexed_array;
}

function callAjaxSearch() {
	drillDowntableContainer = jQuery("#resultTable");
	jQuery('.report-section').removeClass('display-hide');
	reportdatatable = drillDowntableContainer
			.dataTable({
				ajax : {
					url : "/services/EGF/contractor/ajaxsearch/" + $('#mode').val(),
					type : "POST",
					"data" : getFormData(jQuery('form'))
				},
				"fnRowCallback" : function(row, data, index) {
					$(row).on(
							'click',
							function() {
								console.log(data.id);
								window.open('/services/EGF/contractor/' + $('#mode').val()
										+ '/' + data.id, '',
										'width=800, height=600');
							});
				},
				"bDestroy" : true,
				dom: "<'row'<'col-xs-12 pull-right'f>r>t<'row buttons-margin'<'col-md-3 col-xs-6'i><'col-md-3  col-xs-6'l><'col-md-3 col-xs-6'B><'col-md-3 col-xs-6 text-right'p>>",
				buttons: [
						  {
						    extend: 'print',
						    title: 'Contractor Master',
						    filename: 'Contractor Master'
						},{
						    extend: 'pdf',
						    title: 'Contractor Master',
						    filename: 'Contractor Master'
						},{
						    extend: 'excel',
						    message : 'Contractor Master',
						    filename: 'Contractor Master'
						}
						],
				aaSorting : [],
				columns : [ {
					"data" : "name",
					"sClass" : "text-left"
				}, {
					"data" : "code",
					"sClass" : "text-left"
				}, {
					"data" : "status",
					"sClass" : "text-left"
				} ]
			});
}