<%--
  ~    eGov  SmartCity eGovernance suite aims to improve the internal efficiency,transparency,
  ~    accountability and the service delivery of the government  organizations.
  ~
  ~     Copyright (C) 2017  eGovernments Foundation
  ~
  ~     The updated version of eGov suite of products as by eGovernments Foundation
  ~     is available at http://www.egovernments.org
  --%>

<%@ page contentType="text/html;charset=UTF-8" language="java"%>
<%@ include file="/includes/taglibs.jsp"%>

<style>
	.vm-view-wrapper {
		padding: 16px 20px 8px;
		background: #f4f6f9;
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
		gap: 14px 24px;
	}
	.vm-grid-3 {
		display: grid;
		grid-template-columns: repeat(3, minmax(0, 1fr));
		gap: 14px 20px;
	}
	@media (max-width: 991px) {
		.vm-grid-2, .vm-grid-3 { grid-template-columns: 1fr; }
	}
	.vm-view-item {
		margin-bottom: 10px;
	}
	.vm-view-label {
		font-size: 12px;
		font-weight: 600;
		color: #64748b;
		margin-bottom: 3px;
	}
	.vm-view-value {
		font-size: 13.5px;
		font-weight: 500;
		color: #0f172a;
		padding: 8px 12px;
		background: #f8fafc;
		border: 1px solid #e2e8f0;
		border-radius: 6px;
		min-height: 36px;
		word-break: break-word;
	}
	.vm-subcard {
		border: 1px solid #e2e8f0;
		border-radius: 8px;
		padding: 14px 16px 6px;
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
	.vm-badge {
		display: inline-block;
		padding: 2px 10px;
		border-radius: 999px;
		font-size: 11.5px;
		font-weight: 600;
		background: #eff6ff;
		color: #1d4ed8;
	}
</style>

<div class="main-content">
	<div class="row">
		<div class="col-md-12">
			<div class="panel panel-primary" data-collapsed="0">
				<div class="panel-heading">
					<div class="panel-title">
						<spring:message code="lbl.supplier" text="Supplier" />
					</div>
				</div>

				<div class="vm-view-wrapper">
					<!-- Card 1: Vendor Identity -->
					<div class="vm-card">
						<div class="vm-card-header">
							<h4 class="vm-card-title"><span class="vm-card-step">1</span>Vendor Identity</h4>
						</div>
						<div class="vm-card-body">
							<div class="vm-grid-2">
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="lbl.code" text="Code" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.code ? '-' : supplier.code}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="lbl.name" text="Name" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.name ? '-' : supplier.name}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.previousName" text="Previous Name" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.previousName ? '-' : supplier.previousName}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="lbl.type.contrator.supplier" text="Entity Type" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.supplierType ? '-' : supplier.supplierType}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label">
										<c:choose>
											<c:when test="${supplier.supplierType eq 'COMPANY'}">CIN (Corporate Identification Number)</c:when>
											<c:when test="${supplier.supplierType eq 'LLP'}">LLPIN (LLP Identification Number)</c:when>
											<c:otherwise><spring:message code="supplier.registrationNo" text="Registration No" /></c:otherwise>
										</c:choose>
									</div>
									<div class="vm-view-value">
										<c:choose>
											<c:when test="${supplier.supplierType eq 'INDIVIDUALS'}">-</c:when>
											<c:otherwise><c:out value="${empty supplier.registrationNumber ? '-' : supplier.registrationNumber}" /></c:otherwise>
										</c:choose>
									</div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.status" text="Status" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.status ? '-' : supplier.status.description}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.msme" text="MSME (Micro, Small and Medium Enterprises)" /></div>
									<div class="vm-view-value">
										<c:choose>
											<c:when test="${supplier.msme == true}">Yes</c:when>
											<c:when test="${supplier.msme == false}">No</c:when>
											<c:otherwise>-</c:otherwise>
										</c:choose>
									</div>
								</div>
								<c:if test="${supplier.msme == true}">
									<div class="vm-view-item">
										<div class="vm-view-label"><spring:message code="supplier.urnNumber" text="URN" /></div>
										<div class="vm-view-value"><c:out value="${empty supplier.urnNumber ? '-' : supplier.urnNumber}" /></div>
									</div>
								</c:if>
							</div>
							<c:if test="${not empty supplier.blacklistReason or not empty supplier.orderReference or (not empty supplier.status and (supplier.status.code eq 'Blacklisted' or supplier.status.code eq 'Debarred' or supplier.status.code eq 'Blacklisted/Debarred'))}">
								<div class="vm-grid-2">
									<div class="vm-view-item">
										<div class="vm-view-label"><spring:message code="supplier.blacklistReason" text="Blacklist Reason" /></div>
										<div class="vm-view-value"><c:out value="${empty supplier.blacklistReason ? '-' : supplier.blacklistReason}" /></div>
									</div>
									<div class="vm-view-item">
										<div class="vm-view-label"><spring:message code="supplier.orderReference" text="Order Reference" /></div>
										<div class="vm-view-value"><c:out value="${empty supplier.orderReference ? '-' : supplier.orderReference}" /></div>
									</div>
								</div>
							</c:if>
						</div>
					</div>

					<!-- Card 2: Address Details -->
					<div class="vm-card">
						<div class="vm-card-header">
							<h4 class="vm-card-title"><span class="vm-card-step">2</span>Address Details</h4>
							<c:if test="${supplier.sameAsCorrespondence == true}">
								<span class="vm-badge">Permanent same as correspondence</span>
							</c:if>
						</div>
						<div class="vm-card-body">
							<div class="vm-grid-2">
								<div class="vm-subcard">
									<div class="vm-subcard-header">
										<h5 class="vm-subcard-title"><spring:message code="supplier.correspondenceAddress" text="Correspondence Address" /></h5>
									</div>
									<c:choose>
										<c:when test="${not empty supplier.corrAddressLine1 or not empty supplier.corrCity or not empty supplier.corrState or not empty supplier.corrPincode}">
											<div class="vm-view-item">
												<div class="vm-view-label">Address Line 1</div>
												<div class="vm-view-value"><c:out value="${empty supplier.corrAddressLine1 ? '-' : supplier.corrAddressLine1}" /></div>
											</div>
											<div class="vm-view-item">
												<div class="vm-view-label">Address Line 2</div>
												<div class="vm-view-value"><c:out value="${empty supplier.corrAddressLine2 ? '-' : supplier.corrAddressLine2}" /></div>
											</div>
											<div class="vm-view-item">
												<div class="vm-view-label">City / Town / Village</div>
												<div class="vm-view-value"><c:out value="${empty supplier.corrCity ? '-' : supplier.corrCity}" /></div>
											</div>
											<div class="vm-grid-2">
												<div class="vm-view-item">
													<div class="vm-view-label">State / UT</div>
													<div class="vm-view-value"><c:out value="${empty supplier.corrState ? '-' : supplier.corrState}" /></div>
												</div>
												<div class="vm-view-item">
													<div class="vm-view-label">PIN Code</div>
													<div class="vm-view-value"><c:out value="${empty supplier.corrPincode ? '-' : supplier.corrPincode}" /></div>
												</div>
											</div>
										</c:when>
										<c:otherwise>
											<div class="vm-view-item">
												<div class="vm-view-label">Address</div>
												<div class="vm-view-value"><c:out value="${empty supplier.correspondenceAddress or supplier.correspondenceAddress eq 'null' ? '-' : supplier.correspondenceAddress}" /></div>
											</div>
										</c:otherwise>
									</c:choose>
								</div>

								<div class="vm-subcard">
									<div class="vm-subcard-header">
										<h5 class="vm-subcard-title"><spring:message code="supplier.permanentAddress" text="Permanent Address" /></h5>
									</div>
									<c:choose>
										<c:when test="${not empty supplier.permAddressLine1 or not empty supplier.permCity or not empty supplier.permState or not empty supplier.permPincode}">
											<div class="vm-view-item">
												<div class="vm-view-label">Address Line 1</div>
												<div class="vm-view-value"><c:out value="${empty supplier.permAddressLine1 ? '-' : supplier.permAddressLine1}" /></div>
											</div>
											<div class="vm-view-item">
												<div class="vm-view-label">Address Line 2</div>
												<div class="vm-view-value"><c:out value="${empty supplier.permAddressLine2 ? '-' : supplier.permAddressLine2}" /></div>
											</div>
											<div class="vm-view-item">
												<div class="vm-view-label">City / Town / Village</div>
												<div class="vm-view-value"><c:out value="${empty supplier.permCity ? '-' : supplier.permCity}" /></div>
											</div>
											<div class="vm-grid-2">
												<div class="vm-view-item">
													<div class="vm-view-label">State / UT</div>
													<div class="vm-view-value"><c:out value="${empty supplier.permState ? '-' : supplier.permState}" /></div>
												</div>
												<div class="vm-view-item">
													<div class="vm-view-label">PIN Code</div>
													<div class="vm-view-value"><c:out value="${empty supplier.permPincode ? '-' : supplier.permPincode}" /></div>
												</div>
											</div>
										</c:when>
										<c:otherwise>
											<div class="vm-view-item">
												<div class="vm-view-label">Address</div>
												<div class="vm-view-value"><c:out value="${empty supplier.paymentAddress or supplier.paymentAddress eq 'null' ? '-' : supplier.paymentAddress}" /></div>
											</div>
										</c:otherwise>
									</c:choose>
								</div>
							</div>
						</div>
					</div>

					<!-- Card 3: Contact Details -->
					<div class="vm-card">
						<div class="vm-card-header">
							<h4 class="vm-card-title"><span class="vm-card-step">3</span>Contact Details</h4>
						</div>
						<div class="vm-card-body">
							<div class="vm-grid-2">
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.contactPerson" text="Contact Person" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.contactPerson ? '-' : supplier.contactPerson}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="lbl.mobile" text="Mobile Number" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.mobileNumber ? '-' : supplier.mobileNumber}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.email" text="Email" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.email ? '-' : supplier.email}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.faxNumber" text="Fax Number" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.faxNumber ? '-' : supplier.faxNumber}" /></div>
								</div>
								<c:if test="${supplier.supplierType eq 'COMPANY' or supplier.supplierType eq 'LLP'}">
									<div class="vm-view-item">
										<div class="vm-view-label"><spring:message code="supplier.websiteUrl" text="Company Website URL" /></div>
										<div class="vm-view-value"><c:out value="${empty supplier.websiteUrl ? '-' : supplier.websiteUrl}" /></div>
									</div>
								</c:if>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.narration" text="Narration" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.narration ? '-' : supplier.narration}" /></div>
								</div>
							</div>
						</div>
					</div>

					<!-- Card 4: Statutory Details -->
					<div class="vm-card">
						<div class="vm-card-header">
							<h4 class="vm-card-title"><span class="vm-card-step">4</span>Statutory Details</h4>
						</div>
						<div class="vm-card-body">
							<div class="vm-grid-3">
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.tinNo" text="GSTIN" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.tinNumber ? '-' : supplier.tinNumber}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.panNo" text="PAN No" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.panNumber ? '-' : supplier.panNumber}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.gst.registered.state" text="GST registered State/UT" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.gstRegisteredState ? '-' : supplier.gstRegisteredState}" /></div>
								</div>
							</div>
							<div class="vm-grid-2">
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.epfNo" text="EPF No" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.epfNumber ? '-' : supplier.epfNumber}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.esiNo" text="ESI No" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.esiNumber ? '-' : supplier.esiNumber}" /></div>
								</div>
							</div>
						</div>
					</div>

					<!-- Card 5: Bank Details -->
					<div class="vm-card">
						<div class="vm-card-header">
							<h4 class="vm-card-title"><span class="vm-card-step">5</span>Bank Details</h4>
						</div>
						<div class="vm-card-body">
							<div class="vm-grid-3">
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.bank" text="Bank" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.bank ? '-' : supplier.bank.name}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.ifscCode" text="IFSC Code" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.ifscCode ? '-' : supplier.ifscCode}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="supplier.bankAccount" text="Bank Account Number" /></div>
									<div class="vm-view-value"><c:out value="${empty supplier.bankAccount ? '-' : supplier.bankAccount}" /></div>
								</div>
							</div>
						</div>
					</div>
				</div>
			</div>
		</div>
	</div>
</div>

<div class="text-center">
	<a href="javascript:void(0)" class="btn btn-default" onclick="self.close()"><spring:message code="lbl.close" text="Close" /></a>
</div>
<script>
	if (typeof clearSupplierCreateDraft === 'function') {
		clearSupplierCreateDraft();
	}
</script>
