<%--
  ~    eGov  SmartCity eGovernance suite aims to improve the internal efficiency,transparency,
  ~    accountability and the service delivery of the government  organizations.
  ~
  ~     Copyright (C) 2017  eGovernments Foundation
  ~
  ~     The updated version of eGov suite of products as by eGovernments Foundation
  ~     is available at http://www.egovernments.org
  --%>

<style>
	.vm-create-wrapper {
		padding: 16px 20px 8px;
		background: #f4f6f9;
	}
	.vm-page-subtitle {
		font-size: 13px;
		color: #64748b;
		margin: 0 0 16px;
	}
	.vm-card {
		background: #ffffff;
		border: 1px solid #e2e8f0;
		border-radius: 8px;
		box-shadow: 0 1px 3px rgba(15, 23, 42, 0.04);
		margin-bottom: 18px;
		overflow: hidden;
	}
	.vm-card-header {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 13px 20px;
		background: #f8fafc;
		border-bottom: 1px solid #e2e8f0;
	}
	.vm-card-title {
		font-size: 14px;
		font-weight: 700;
		color: #1e293b;
		margin: 0;
		letter-spacing: 0.01em;
	}
	.vm-card-step {
		display: inline-block;
		width: 22px;
		height: 22px;
		line-height: 22px;
		text-align: center;
		border-radius: 50%;
		background: #eff6ff;
		color: #2563eb;
		font-size: 12px;
		font-weight: 700;
		margin-right: 8px;
	}
	.vm-card-body {
		padding: 18px 20px 10px;
	}
	.vm-grid-2 {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 16px 24px;
	}
	.vm-grid-3 {
		display: grid;
		grid-template-columns: repeat(3, minmax(0, 1fr));
		gap: 16px 20px;
	}
	.vm-grid-state-pin {
		display: grid;
		grid-template-columns: 1.4fr 1fr;
		gap: 12px;
	}
	@media (max-width: 991px) {
		.vm-grid-2, .vm-grid-3, .vm-grid-state-pin {
			grid-template-columns: 1fr;
		}
	}
	@media (max-width: 575px) {
		.vm-create-wrapper { padding: 12px; }
		.vm-card-body { padding: 14px 14px 6px; }
		.vm-footer-bar { flex-wrap: wrap; justify-content: stretch; }
		.vm-footer-bar .vm-btn { flex: 1 1 auto; }
	}
	.vm-field { margin-bottom: 14px; }
	.vm-label {
		display: block;
		font-size: 13px;
		font-weight: 600;
		color: #334155;
		margin-bottom: 6px;
		text-align: left !important;
	}
	.vm-optional-tag {
		font-weight: 400;
		font-size: 11px;
		color: #94a3b8;
		margin-left: 4px;
	}
	.vm-create-wrapper .form-control {
		height: 38px;
		padding: 7px 12px;
		font-size: 13.5px;
		color: #1e293b;
		border: 1px solid #cbd5e1;
		border-radius: 6px;
		box-shadow: none;
		transition: border-color 0.15s ease, box-shadow 0.15s ease;
	}
	.vm-create-wrapper textarea.form-control {
		height: auto;
		min-height: 76px;
		resize: vertical;
	}
	.vm-create-wrapper .form-control:focus {
		border-color: #2563eb;
		box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.12);
	}
	.vm-create-wrapper .form-control[readonly],
	.vm-create-wrapper .form-control:disabled {
		background-color: #f8fafc;
		color: #64748b;
	}
	.vm-type-row {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		gap: 10px 28px;
		margin-bottom: 14px;
	}
	.vm-type-row .vm-label {
		margin-bottom: 0;
	}
	.vm-radio-group {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		gap: 10px 36px;
	}
	.vm-radio-option {
		display: inline-flex;
		align-items: center;
		gap: 8px;
		margin: 0;
		font-size: 13.5px;
		font-weight: 500;
		color: #1e293b;
		cursor: pointer;
	}
	.vm-radio-option input[type="radio"] {
		appearance: none;
		-webkit-appearance: none;
		margin: 0;
		width: 17px;
		height: 17px;
		border: 1.5px solid #6b7280;
		border-radius: 50%;
		background: #ffffff;
		cursor: pointer;
		position: relative;
		transition: border-color 0.15s ease;
	}
	.vm-radio-option input[type="radio"]:checked {
		border-color: #0b6ef6;
	}
	.vm-radio-option input[type="radio"]:checked::after {
		content: "";
		position: absolute;
		top: 50%;
		left: 50%;
		width: 9px;
		height: 9px;
		border-radius: 50%;
		background: #0b6ef6;
		transform: translate(-50%, -50%);
	}
	.vm-address-split {
		display: grid;
		grid-template-columns: repeat(2, minmax(0, 1fr));
		gap: 20px;
	}
	@media (max-width: 991px) {
		.vm-address-split { grid-template-columns: 1fr; }
	}
	.vm-subcard {
		border: 1px solid #e2e8f0;
		border-radius: 8px;
		padding: 14px 16px 4px;
		background: #fcfcfd;
	}
	.vm-subcard-header {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin-bottom: 12px;
		padding-bottom: 8px;
		border-bottom: 1px dashed #e2e8f0;
	}
	.vm-subcard-title {
		font-size: 13.5px;
		font-weight: 700;
		color: #1e293b;
		margin: 0;
	}
	.vm-same-pill {
		display: inline-flex;
		align-items: center;
		gap: 7px;
		padding: 4px 10px;
		border-radius: 999px;
		background: #ffffff;
		border: 1px solid #cbd5e1;
		font-size: 12px;
		font-weight: 600;
		color: #334155;
		cursor: pointer;
		margin: 0;
	}
	.vm-same-pill input[type="checkbox"] {
		margin: 0;
		cursor: pointer;
	}
	.vm-footer-bar {
		display: flex;
		align-items: center;
		justify-content: flex-end;
		gap: 10px;
		padding: 14px 20px;
		background: #ffffff;
		border-top: 1px solid #e2e8f0;
		border-radius: 0 0 8px 8px;
	}
	.vm-btn {
		height: 38px;
		padding: 0 20px;
		font-size: 13.5px;
		font-weight: 600;
		border-radius: 6px;
		display: inline-flex;
		align-items: center;
		justify-content: center;
	}
	.vm-btn-primary {
		background-color: #f47738;
		border-color: #f47738;
		color: #ffffff;
	}
	.vm-btn-primary:hover, .vm-btn-primary:focus {
		background-color: #e06324;
		border-color: #e06324;
		color: #ffffff;
	}
</style>

<input type="hidden" id="isLegacyRecord" value="${isLegacyRecord == true}" />
<input type="hidden" id="isEditMode" value="${not empty supplier.id}" />
<form:hidden path="correspondenceAddress" id="correspondenceAddress" />
<form:hidden path="paymentAddress" id="paymentAddress" />

<div class="vm-create-wrapper">
	<p class="vm-page-subtitle">
		Fields marked <span style="color:#dc2626;font-weight:700;">*</span> are mandatory.
	</p>

	<!-- Card 1: Vendor Identity -->
	<div class="vm-card">
		<div class="vm-card-header">
			<h4 class="vm-card-title">
				<span class="vm-card-step">1</span>
				<spring:message code="supplier.section.identity" text="Vendor Identity" />
			</h4>
		</div>
		<div class="vm-card-body">
			<div class="vm-grid-2">
				<div class="vm-field">
					<label class="vm-label" for="code">
						<spring:message code="supplier.code" text="Code" /><span class="mandatory"></span>
					</label>
					<form:input path="code" id="code" maxlength="50" cssClass="form-control patternvalidation"
						data-pattern="alphanumericwithspace" required="required" readonly="${not empty supplier.id}" />
					<form:errors path="code" cssClass="add-margin error-msg" />
				</div>
				<div class="vm-field">
					<label class="vm-label" for="name">
						<spring:message code="supplier.name" text="Name" /><span class="mandatory"></span>
					</label>
					<form:input path="name" id="name" size="40" maxlength="100" cssClass="form-control patternvalidation"
						data-pattern="alphabetWithSpecialCharForContraWOAndSupplierName" required="required" />
					<form:errors path="name" cssClass="add-margin error-msg" />
				</div>
			</div>

			<c:if test="${not empty supplier.id}">
				<div class="vm-grid-2">
					<div class="vm-field">
						<label class="vm-label" for="previousName">
							<spring:message code="supplier.previousName" text="Previous Name" />
						</label>
						<form:input path="previousName" id="previousName" maxlength="100" cssClass="form-control" readonly="true" />
						<form:errors path="previousName" cssClass="add-margin error-msg" />
					</div>
				</div>
			</c:if>

			<div class="vm-type-row">
				<label class="vm-label">
					<spring:message code="lbl.type.contrator.supplier" text="Type" /><span class="mandatory"></span>
				</label>
				<div class="vm-radio-group" id="entityTypeCards">
					<label class="vm-radio-option" for="supplierTypeFirm">
						<form:radiobutton path="supplierType" id="supplierTypeFirm" value="FIRM" />
						<span><spring:message code="lbl.firm" text="Firm" /></span>
					</label>
					<label class="vm-radio-option" for="supplierTypeIndividual">
						<form:radiobutton path="supplierType" id="supplierTypeIndividual" value="INDIVIDUALS" />
						<span><spring:message code="lbl.individuals" text="Individuals" /></span>
					</label>
					<label class="vm-radio-option" for="supplierTypeCompany">
						<form:radiobutton path="supplierType" id="supplierTypeCompany" value="COMPANY" />
						<span><spring:message code="lbl.company" text="Company" /></span>
					</label>
					<label class="vm-radio-option" for="supplierTypeLlp">
						<form:radiobutton path="supplierType" id="supplierTypeLlp" value="LLP" />
						<span><spring:message code="lbl.llp" text="LLP" /></span>
					</label>
				</div>
				<form:errors path="supplierType" cssClass="error-msg" />
			</div>

			<div class="vm-grid-2">
				<div class="vm-field" id="registerationNoGroup">
					<label class="vm-label" for="registrationNumber">
						<span id="registrationNumberLabel"><spring:message code="supplier.registrationNo" text="Registration No" /></span><span class="mandatory" id="registrationNoMandatory"></span>
					</label>
					<form:input path="registrationNumber" id="registrationNumber" maxlength="21" cssClass="form-control patternvalidation"
						data-pattern="alphanumericwithspace" />
					<form:errors path="registrationNumber" cssClass="add-margin error-msg" />
				</div>
				<div class="vm-field">
					<label class="vm-label" for="status">
						<spring:message code="supplier.status" text="Status" /><span class="mandatory"></span>
					</label>
					<form:select path="status" data-first-option="false" id="status" class="form-control" required="required">
						<form:option value="">Select status</form:option>
						<form:options items="${statuses}" itemValue="id" itemLabel="description" />
					</form:select>
					<form:errors path="status" cssClass="add-margin error-msg" />
				</div>
			</div>

			<div class="vm-grid-2" id="blacklistFieldsGroup" style="display: none;">
				<div class="vm-field">
					<label class="vm-label" for="blacklistReason">
						<spring:message code="supplier.blacklistReason" text="Blacklist Reason" /><span class="mandatory"></span>
					</label>
					<form:input path="blacklistReason" id="blacklistReason" maxlength="500" cssClass="form-control" />
					<form:errors path="blacklistReason" cssClass="add-margin error-msg" />
				</div>
				<div class="vm-field">
					<label class="vm-label" for="orderReference">
						<spring:message code="supplier.orderReference" text="Order Reference" /><span class="mandatory"></span>
					</label>
					<form:input path="orderReference" id="orderReference" maxlength="100" cssClass="form-control" />
					<form:errors path="orderReference" cssClass="add-margin error-msg" />
				</div>
			</div>

			<div class="vm-grid-2">
				<div class="vm-field">
					<label class="vm-label" for="msme">
						<spring:message code="supplier.msme" text="MSME (Micro, Small and Medium Enterprises)" />
					</label>
					<form:select path="msme" id="msme" cssClass="form-control">
						<form:option value=""><spring:message code="lbl.select" text="Select" /></form:option>
						<form:option value="true"><spring:message code="lbl.yes" text="Yes" /></form:option>
						<form:option value="false"><spring:message code="lbl.no" text="No" /></form:option>
					</form:select>
					<form:errors path="msme" cssClass="add-margin error-msg" />
				</div>
				<div class="vm-field" id="urnNumberGroup" style="display: none;">
					<label class="vm-label" for="urnNumber">
						<spring:message code="supplier.urnNumber" text="Enter URN" /><span class="mandatory"></span>
					</label>
					<form:input path="urnNumber" id="urnNumber" maxlength="50" cssClass="form-control" placeholder="e.g. UDYAM-XX-00-0000000" />
					<form:errors path="urnNumber" cssClass="add-margin error-msg" />
				</div>
			</div>
		</div>
	</div>

	<!-- Card 2: Address Details -->
	<div class="vm-card">
		<div class="vm-card-header">
			<h4 class="vm-card-title">
				<span class="vm-card-step">2</span>
				<spring:message code="supplier.section.address" text="Address Details" />
			</h4>
		</div>
		<div class="vm-card-body">
			<div class="vm-address-split">
				<div class="vm-subcard">
					<div class="vm-subcard-header">
						<h5 class="vm-subcard-title"><spring:message code="supplier.correspondenceAddress" text="Correspondence Address" /></h5>
					</div>
					<div class="vm-field">
						<label class="vm-label" for="corrAddressLine1">Address Line 1<span class="mandatory"></span></label>
						<form:input path="corrAddressLine1" id="corrAddressLine1" maxlength="250" cssClass="form-control corr-addr" required="required" />
						<form:errors path="corrAddressLine1" cssClass="add-margin error-msg" />
					</div>
					<div class="vm-field">
						<label class="vm-label" for="corrAddressLine2">Address Line 2<span class="vm-optional-tag">(optional)</span></label>
						<form:input path="corrAddressLine2" id="corrAddressLine2" maxlength="250" cssClass="form-control corr-addr" />
					</div>
					<div class="vm-field">
						<label class="vm-label" for="corrCity">City / Town / Village<span class="mandatory"></span></label>
						<form:input path="corrCity" id="corrCity" maxlength="100" cssClass="form-control corr-addr" />
						<form:errors path="corrCity" cssClass="add-margin error-msg" />
					</div>
					<div class="vm-grid-state-pin">
						<div class="vm-field">
							<label class="vm-label" for="corrState">State / UT<span class="mandatory"></span></label>
							<form:select path="corrState" id="corrState" cssClass="form-control corr-addr">
								<form:option value=""><spring:message code="lbl.select" text="Select" /></form:option>
								<form:options items="${states}" />
							</form:select>
							<form:errors path="corrState" cssClass="add-margin error-msg" />
						</div>
						<div class="vm-field">
							<label class="vm-label" for="corrPincode">PIN Code<span class="mandatory"></span></label>
							<form:input path="corrPincode" id="corrPincode" maxlength="6" cssClass="form-control corr-addr patternvalidation" data-pattern="number" />
							<form:errors path="corrPincode" cssClass="add-margin error-msg" />
						</div>
					</div>
				</div>

				<div class="vm-subcard">
					<div class="vm-subcard-header">
						<h5 class="vm-subcard-title"><spring:message code="supplier.permanentAddress" text="Permanent Address" /></h5>
						<label class="vm-same-pill" for="sameAsCorrespondence">
							<form:checkbox path="sameAsCorrespondence" id="sameAsCorrespondence" />
							<span>Same as correspondence</span>
						</label>
					</div>
					<div class="vm-field">
						<label class="vm-label" for="permAddressLine1">Address Line 1<span class="mandatory"></span></label>
						<form:input path="permAddressLine1" id="permAddressLine1" maxlength="250" cssClass="form-control perm-addr" />
						<form:errors path="permAddressLine1" cssClass="add-margin error-msg" />
					</div>
					<div class="vm-field">
						<label class="vm-label" for="permAddressLine2">Address Line 2<span class="vm-optional-tag">(optional)</span></label>
						<form:input path="permAddressLine2" id="permAddressLine2" maxlength="250" cssClass="form-control perm-addr" />
					</div>
					<div class="vm-field">
						<label class="vm-label" for="permCity">City / Town / Village<span class="mandatory"></span></label>
						<form:input path="permCity" id="permCity" maxlength="100" cssClass="form-control perm-addr" />
						<form:errors path="permCity" cssClass="add-margin error-msg" />
					</div>
					<div class="vm-grid-state-pin">
						<div class="vm-field">
							<label class="vm-label" for="permState">State / UT<span class="mandatory"></span></label>
							<form:select path="permState" id="permState" cssClass="form-control perm-addr">
								<form:option value=""><spring:message code="lbl.select" text="Select" /></form:option>
								<form:options items="${states}" />
							</form:select>
							<form:errors path="permState" cssClass="add-margin error-msg" />
						</div>
						<div class="vm-field">
							<label class="vm-label" for="permPincode">PIN Code<span class="mandatory"></span></label>
							<form:input path="permPincode" id="permPincode" maxlength="6" cssClass="form-control perm-addr patternvalidation" data-pattern="number" />
							<form:errors path="permPincode" cssClass="add-margin error-msg" />
						</div>
					</div>
				</div>
			</div>
		</div>
	</div>

	<!-- Card 3: Contact Details -->
	<div class="vm-card">
		<div class="vm-card-header">
			<h4 class="vm-card-title">
				<span class="vm-card-step">3</span>
				<spring:message code="supplier.section.contact" text="Contact Details" />
			</h4>
		</div>
		<div class="vm-card-body">
			<div class="vm-grid-2">
				<div class="vm-field">
					<label class="vm-label" for="contactPerson">
						<spring:message code="supplier.contactPerson" text="Contact Person" /><span class="mandatory"></span>
					</label>
					<form:input path="contactPerson" id="contactPerson" size="40" maxlength="100"
						cssClass="form-control patternvalidation" data-pattern="alphabetwithspace" required="required" />
					<form:errors path="contactPerson" cssClass="add-margin error-msg" />
				</div>
				<div class="vm-field">
					<label class="vm-label" for="mobileNumber">
						<spring:message code="lbl.mobile" text="Mobile Number" /><span class="mandatory"></span>
					</label>
					<form:input path="mobileNumber" id="mobileNumber" maxlength="10"
						cssClass="form-control patternvalidation" data-pattern="number" required="required" />
					<form:errors path="mobileNumber" cssClass="add-margin error-msg" />
				</div>
				<div class="vm-field">
					<label class="vm-label" for="email">
						<spring:message code="supplier.email" text="Email" /><span class="vm-optional-tag">(optional)</span>
					</label>
					<form:input path="email" id="email" maxlength="100" cssClass="form-control" />
					<form:errors path="email" cssClass="add-margin error-msg" />
				</div>
				<div class="vm-field">
					<label class="vm-label" for="faxNumber">
						<spring:message code="supplier.faxNumber" text="Fax Number" /><span class="vm-optional-tag">(optional)</span>
					</label>
					<form:input path="faxNumber" id="faxNumber" maxlength="25" cssClass="form-control" placeholder="e.g. 020-25671234" />
					<form:errors path="faxNumber" cssClass="add-margin error-msg" />
				</div>
				<div class="vm-field" id="websiteUrlGroup" style="display: none;">
					<label class="vm-label" for="websiteUrl">
						<spring:message code="supplier.websiteUrl" text="Company Website URL" /><span class="vm-optional-tag">(optional)</span>
					</label>
					<form:input path="websiteUrl" id="websiteUrl" maxlength="255" cssClass="form-control" placeholder="https://www.example.com" />
					<form:errors path="websiteUrl" cssClass="add-margin error-msg" />
				</div>
				<div class="vm-field">
					<label class="vm-label" for="narration">
						<spring:message code="supplier.narration" text="Narration" /><span class="vm-optional-tag">(optional)</span>
					</label>
					<form:textarea path="narration" id="narration" cols="35" cssClass="form-control textfieldsvalidate" maxlength="250" />
					<form:errors path="narration" cssClass="add-margin error-msg" />
				</div>
			</div>
		</div>
	</div>

	<!-- Card 4: Statutory Details -->
	<div class="vm-card">
		<div class="vm-card-header">
			<h4 class="vm-card-title">
				<span class="vm-card-step">4</span>
				<spring:message code="supplier.section.statutory" text="Statutory Details" />
			</h4>
		</div>
		<div class="vm-card-body">
			<div class="vm-grid-3">
				<div class="vm-field">
					<label class="vm-label" for="tinNumber">
						<spring:message code="supplier.tinNo" text="GSTIN" /><span class="vm-optional-tag">(optional)</span>
					</label>
					<form:input path="tinNumber" id="tinNumber" minlength="15" maxlength="15"
						cssClass="form-control patternvalidation" data-pattern="alphanumericwithspace" />
					<div id="gstinVerifyMsg" class="small" style="margin-top:4px;"></div>
					<form:errors path="tinNumber" cssClass="add-margin error-msg" />
				</div>
				<div class="vm-field">
					<label class="vm-label" for="panNumber">
						<spring:message code="supplier.panNo" text="PAN No" /><span class="vm-optional-tag">(optional)</span>
					</label>
					<form:input path="panNumber" id="panNumber" maxlength="10"
						cssClass="form-control patternvalidation" data-pattern="alphanumericwithspace" />
					<div id="panVerifyMsg" class="small" style="margin-top:4px;"></div>
					<form:errors path="panNumber" cssClass="add-margin error-msg" />
				</div>
				<div class="vm-field">
					<label class="vm-label" for="gstRegisteredState">
						<spring:message code="supplier.gst.registered.state" text="GST registered State/UT" /><span class="vm-optional-tag">(optional)</span>
					</label>
					<form:input path="gstRegisteredState" id="gstRegisteredState" cssClass="form-control"
						readonly="true" placeholder="Auto-filled from GSTIN" />
					<form:errors path="gstRegisteredState" cssClass="add-margin error-msg" />
				</div>
			</div>
			<div class="vm-grid-2">
				<div class="vm-field">
					<label class="vm-label" for="epfNumber">
						<spring:message code="supplier.epfNo" text="EPF No" /><span class="vm-optional-tag">(optional)</span>
					</label>
					<form:input path="epfNumber" id="epfNumber" maxlength="24"
						cssClass="form-control patternvalidation" data-pattern="specialName" />
					<form:errors path="epfNumber" cssClass="add-margin error-msg" />
				</div>
				<div class="vm-field">
					<label class="vm-label" for="esiNumber">
						<spring:message code="supplier.esiNo" text="ESI No" /><span class="vm-optional-tag">(optional)</span>
					</label>
					<form:input path="esiNumber" id="esiNumber" maxlength="21"
						cssClass="form-control patternvalidation" data-pattern="numericslashhyphen" />
					<form:errors path="esiNumber" cssClass="add-margin error-msg" />
				</div>
			</div>
		</div>
	</div>

	<!-- Card 5: Bank Details -->
	<div class="vm-card">
		<div class="vm-card-header">
			<h4 class="vm-card-title">
				<span class="vm-card-step">5</span>
				<spring:message code="supplier.section.bank" text="Bank Details" />
			</h4>
		</div>
		<div class="vm-card-body">
			<div class="vm-grid-3">
				<div class="vm-field">
					<label class="vm-label" for="bank">
						<spring:message code="supplier.bank" text="Bank" /><span class="vm-optional-tag">(optional)</span>
					</label>
					<form:select path="bank" data-first-option="false" id="bank" class="form-control">
						<form:option value=""><spring:message code="lbl.select" text="Select" /></form:option>
						<form:options items="${banks}" itemValue="id" itemLabel="name" />
					</form:select>
					<form:errors path="bank" cssClass="add-margin error-msg" />
				</div>
				<div class="vm-field">
					<label class="vm-label" for="ifscCode">
						<spring:message code="supplier.ifscCode" text="IFSC Code" /><span class="vm-optional-tag">(optional)</span>
					</label>
					<form:input path="ifscCode" id="ifscCode" minlength="11" maxlength="11"
						cssClass="form-control patternvalidation" data-pattern="alphanumericwithspace" />
					<div id="ifscVerifyMsg" class="small" style="margin-top:4px;"></div>
					<form:errors path="ifscCode" cssClass="add-margin error-msg" />
				</div>
				<div class="vm-field">
					<label class="vm-label" for="bankAccount">
						<spring:message code="supplier.bankAccount" text="Bank Account Number" /><span class="vm-optional-tag">(optional)</span>
					</label>
					<form:input path="bankAccount" id="bankAccount" maxlength="22" size="24" cssClass="form-control" />
					<form:errors path="bankAccount" cssClass="add-margin error-msg" />
				</div>
			</div>
		</div>
	</div>
</div>
<form:hidden path="id" />
