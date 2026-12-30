<%--
  ~    eGov  SmartCity eGovernance suite aims to improve the internal efficiency,transparency,
  ~    accountability and the service delivery of the government  organizations.
  ~
  ~     Copyright (C) 2017  eGovernments Foundation
  ~
  ~     The updated version of eGov suite of products as by eGovernments Foundation
  ~     is available at http://www.egovernments.org
  ~
  ~     This program is free software: you can redistribute it and/or modify
  ~     it under the terms of the GNU General Public License as published by
  ~     the Free Software Foundation, either version 3 of the License, or
  ~     any later version.
  ~
  ~     This program is distributed in the hope that it will be useful,
  ~     but WITHOUT ANY WARRANTY; without even the implied warranty of
  ~     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  ~     GNU General Public License for more details.
  ~
  ~     You should have received a copy of the GNU General Public License
  ~     along with this program. If not, see http://www.gnu.org/licenses/ or
  ~     http://www.gnu.org/licenses/gpl.html .
  ~
  ~     In addition to the terms of the GPL license to be adhered to in using this
  ~     program, the following additional terms are to be complied with:
  ~
  ~         1) All versions of this program, verbatim or modified must carry this
  ~            Legal Notice.
  ~            Further, all user interfaces, including but not limited to citizen facing interfaces,
  ~            Urban Local Bodies interfaces, dashboards, mobile applications, of the program and any
  ~            derived works should carry eGovernments Foundation logo on the top right corner.
  ~
  ~            For the logo, please refer http://egovernments.org/html/logo/egov_logo.png.
  ~            For any further queries on attribution, including queries on brand guidelines,
  ~            please contact contact@egovernments.org
  ~
  ~         2) Any misrepresentation of the origin of the material is prohibited. It
  ~            is required that all modified versions of this material be marked in
  ~            reasonable ways as different from the original version.
  ~
  ~         3) This license does not grant any rights to any user of the program
  ~            with regards to rights under trademark law for use of the trade names
  ~            or trademarks of eGovernments Foundation.
  ~
  ~   In case of any queries, you can reach eGovernments Foundation at contact@egovernments.org.
  ~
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
		.vm-grid-2, .vm-grid-3 {
			grid-template-columns: 1fr;
		}
	}
	.vm-view-item {
		margin-bottom: 10px;
	}
	.vm-view-label {
		font-size: 12px;
		font-weight: 600;
		color: #64748b;
		margin-bottom: 3px;
		text-transform: none;
	}
	.vm-view-value {
		font-size: 13.5px;
		font-weight: 500;
		color: #1e293b;
		min-height: 20px;
		word-break: break-word;
	}
	.vm-subcard {
		border: 1px solid #e2e8f0;
		border-radius: 6px;
		padding: 14px 16px 8px;
		background: #fcfdff;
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
		color: #1e3a5f;
		margin: 0;
	}
	.vm-badge {
		display: inline-block;
		padding: 3px 10px;
		border-radius: 12px;
		font-size: 11.5px;
		font-weight: 600;
		background: #eff6ff;
		color: #2563eb;
		border: 1px solid #bfdbfe;
	}
	.vm-badge-status {
		background: #ecfdf5;
		color: #047857;
		border-color: #a7f3d0;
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
</style>

<div class="main-content">
	<div class="row">
		<div class="col-md-12">
			<div class="panel panel-primary" data-collapsed="0">
				<div class="panel-heading">
					<div class="panel-title">
						<spring:message code="lbl.contractor" text="Contractor" />
					</div>
				</div>

				<div class="vm-view-wrapper">
					<!-- Card 1: Vendor Identity -->
					<div class="vm-card">
						<div class="vm-card-header">
							<h4 class="vm-card-title">
								<span class="vm-card-step">1</span>
								<spring:message code="contractor.section.identity" text="Vendor Identity" />
							</h4>
							<span class="vm-badge vm-badge-status">
								<c:out value="${not empty contractor.status ? contractor.status.description : '-'}" />
							</span>
						</div>
						<div class="vm-card-body">
							<div class="vm-grid-3">
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="lbl.code" text="Code" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.code ? contractor.code : '-'}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="lbl.name" text="Name" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.name ? contractor.name : '-'}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="contractor.previousName" text="Previous Name" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.previousName ? contractor.previousName : '-'}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="lbl.type.contrator.supplier" text="Entity Type" /></div>
									<div class="vm-view-value">
										<c:choose>
											<c:when test="${contractor.contractorType == 'FIRM'}">Firm</c:when>
											<c:when test="${contractor.contractorType == 'INDIVIDUALS'}">Individuals</c:when>
											<c:when test="${contractor.contractorType == 'COMPANY'}">Company</c:when>
											<c:when test="${contractor.contractorType == 'LLP'}">LLP</c:when>
											<c:otherwise>-</c:otherwise>
										</c:choose>
									</div>
								</div>
								<c:if test="${contractor.contractorType == 'FIRM' || contractor.contractorType == 'COMPANY' || contractor.contractorType == 'LLP' || not empty contractor.registrationNumber}">
									<div class="vm-view-item">
										<div class="vm-view-label">
											<c:choose>
												<c:when test="${contractor.contractorType == 'COMPANY'}">CIN (Corporate Identification Number)</c:when>
												<c:when test="${contractor.contractorType == 'LLP'}">LLPIN (LLP Identification Number)</c:when>
												<c:otherwise><spring:message code="contractor.registrationNo" text="Registration No" /></c:otherwise>
											</c:choose>
										</div>
										<div class="vm-view-value"><c:out value="${not empty contractor.registrationNumber ? contractor.registrationNumber : '-'}" /></div>
									</div>
								</c:if>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="contractor.status" text="Status" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.status ? contractor.status.description : '-'}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label">MSME (Micro, Small and Medium Enterprises)</div>
									<div class="vm-view-value">
										<c:choose>
											<c:when test="${contractor.msme == true}">Yes</c:when>
											<c:when test="${contractor.msme == false}">No</c:when>
											<c:otherwise>-</c:otherwise>
										</c:choose>
									</div>
								</div>
								<c:if test="${contractor.msme == true || not empty contractor.urnNumber}">
									<div class="vm-view-item">
										<div class="vm-view-label">URN</div>
										<div class="vm-view-value"><c:out value="${not empty contractor.urnNumber ? contractor.urnNumber : '-'}" /></div>
									</div>
								</c:if>
							</div>
							<c:if test="${not empty contractor.blacklistReason or not empty contractor.orderReference or (not empty contractor.status and (contractor.status.code eq 'Blacklisted' or contractor.status.code eq 'Debarred' or contractor.status.code eq 'Blacklisted/Debarred'))}">
								<div class="vm-grid-2">
									<div class="vm-view-item">
										<div class="vm-view-label"><spring:message code="contractor.blacklistReason" text="Blacklist Reason" /></div>
										<div class="vm-view-value"><c:out value="${not empty contractor.blacklistReason ? contractor.blacklistReason : '-'}" /></div>
									</div>
									<div class="vm-view-item">
										<div class="vm-view-label"><spring:message code="contractor.orderReference" text="Order Reference" /></div>
										<div class="vm-view-value"><c:out value="${not empty contractor.orderReference ? contractor.orderReference : '-'}" /></div>
									</div>
								</div>
							</c:if>
						</div>
					</div>

					<!-- Card 2: Address Details -->
					<div class="vm-card">
						<div class="vm-card-header">
							<h4 class="vm-card-title">
								<span class="vm-card-step">2</span>
								<spring:message code="contractor.section.address" text="Address Details" />
							</h4>
						</div>
						<div class="vm-card-body">
							<div class="vm-grid-2">
								<!-- Correspondence Address -->
								<div class="vm-subcard">
									<div class="vm-subcard-header">
										<h5 class="vm-subcard-title"><spring:message code="contractor.correspondenceAddress" text="Correspondence Address" /></h5>
									</div>
									<c:choose>
										<c:when test="${not empty contractor.corrAddressLine1 || not empty contractor.corrCity || not empty contractor.corrState || not empty contractor.corrPincode}">
											<div class="vm-view-item">
												<div class="vm-view-label"><spring:message code="contractor.address.line1" text="Address Line 1" /></div>
												<div class="vm-view-value"><c:out value="${not empty contractor.corrAddressLine1 ? contractor.corrAddressLine1 : '-'}" /></div>
											</div>
											<div class="vm-view-item">
												<div class="vm-view-label"><spring:message code="contractor.address.line2" text="Address Line 2" /></div>
												<div class="vm-view-value"><c:out value="${not empty contractor.corrAddressLine2 ? contractor.corrAddressLine2 : '-'}" /></div>
											</div>
											<div class="vm-grid-3">
												<div class="vm-view-item">
													<div class="vm-view-label"><spring:message code="contractor.address.city" text="City / Town / Village" /></div>
													<div class="vm-view-value"><c:out value="${not empty contractor.corrCity ? contractor.corrCity : '-'}" /></div>
												</div>
												<div class="vm-view-item">
													<div class="vm-view-label"><spring:message code="contractor.address.state" text="State / UT" /></div>
													<div class="vm-view-value"><c:out value="${not empty contractor.corrState ? contractor.corrState : '-'}" /></div>
												</div>
												<div class="vm-view-item">
													<div class="vm-view-label"><spring:message code="contractor.address.pincode" text="PIN Code" /></div>
													<div class="vm-view-value"><c:out value="${not empty contractor.corrPincode ? contractor.corrPincode : '-'}" /></div>
												</div>
											</div>
										</c:when>
										<c:otherwise>
											<div class="vm-view-item">
												<div class="vm-view-label"><spring:message code="contractor.correspondenceAddress" text="Address" /></div>
												<div class="vm-view-value"><c:out value="${not empty contractor.correspondenceAddress ? contractor.correspondenceAddress : '-'}" /></div>
											</div>
										</c:otherwise>
									</c:choose>
								</div>

								<!-- Permanent Address -->
								<div class="vm-subcard">
									<div class="vm-subcard-header">
										<h5 class="vm-subcard-title"><spring:message code="contractor.paymentAddress" text="Permanent Address" /></h5>
										<c:if test="${contractor.sameAsCorrespondence}">
											<span class="vm-badge"><spring:message code="contractor.address.sameAsCorrespondence" text="Same as correspondence" /></span>
										</c:if>
									</div>
									<c:choose>
										<c:when test="${not empty contractor.permAddressLine1 || not empty contractor.permCity || not empty contractor.permState || not empty contractor.permPincode}">
											<div class="vm-view-item">
												<div class="vm-view-label"><spring:message code="contractor.address.line1" text="Address Line 1" /></div>
												<div class="vm-view-value"><c:out value="${not empty contractor.permAddressLine1 ? contractor.permAddressLine1 : '-'}" /></div>
											</div>
											<div class="vm-view-item">
												<div class="vm-view-label"><spring:message code="contractor.address.line2" text="Address Line 2" /></div>
												<div class="vm-view-value"><c:out value="${not empty contractor.permAddressLine2 ? contractor.permAddressLine2 : '-'}" /></div>
											</div>
											<div class="vm-grid-3">
												<div class="vm-view-item">
													<div class="vm-view-label"><spring:message code="contractor.address.city" text="City / Town / Village" /></div>
													<div class="vm-view-value"><c:out value="${not empty contractor.permCity ? contractor.permCity : '-'}" /></div>
												</div>
												<div class="vm-view-item">
													<div class="vm-view-label"><spring:message code="contractor.address.state" text="State / UT" /></div>
													<div class="vm-view-value"><c:out value="${not empty contractor.permState ? contractor.permState : '-'}" /></div>
												</div>
												<div class="vm-view-item">
													<div class="vm-view-label"><spring:message code="contractor.address.pincode" text="PIN Code" /></div>
													<div class="vm-view-value"><c:out value="${not empty contractor.permPincode ? contractor.permPincode : '-'}" /></div>
												</div>
											</div>
										</c:when>
										<c:otherwise>
											<div class="vm-view-item">
												<div class="vm-view-label"><spring:message code="contractor.paymentAddress" text="Address" /></div>
												<div class="vm-view-value"><c:out value="${not empty contractor.paymentAddress ? contractor.paymentAddress : '-'}" /></div>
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
							<h4 class="vm-card-title">
								<span class="vm-card-step">3</span>
								<spring:message code="contractor.section.contact" text="Contact Details" />
							</h4>
						</div>
						<div class="vm-card-body">
							<div class="vm-grid-2">
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="contractor.contactPerson" text="Contact Person" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.contactPerson ? contractor.contactPerson : '-'}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="lbl.mobile" text="Mobile Number" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.mobileNumber ? contractor.mobileNumber : '-'}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="contractor.email" text="Email ID" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.email ? contractor.email : '-'}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="contractor.faxNumber" text="Fax Number" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.faxNumber ? contractor.faxNumber : '-'}" /></div>
								</div>
								<c:if test="${contractor.contractorType == 'COMPANY' || contractor.contractorType == 'LLP' || not empty contractor.websiteUrl}">
									<div class="vm-view-item">
										<div class="vm-view-label"><spring:message code="contractor.websiteUrl" text="Company Website URL" /></div>
										<div class="vm-view-value"><c:out value="${not empty contractor.websiteUrl ? contractor.websiteUrl : '-'}" /></div>
									</div>
								</c:if>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="contractor.narration" text="Narration" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.narration ? contractor.narration : '-'}" /></div>
								</div>
							</div>
						</div>
					</div>

					<!-- Card 4: Statutory Details -->
					<div class="vm-card">
						<div class="vm-card-header">
							<h4 class="vm-card-title">
								<span class="vm-card-step">4</span>
								<spring:message code="contractor.section.statutory" text="Statutory Details" />
							</h4>
						</div>
						<div class="vm-card-body">
							<div class="vm-grid-3">
								<div class="vm-view-item">
									<div class="vm-view-label">GSTIN</div>
									<div class="vm-view-value"><c:out value="${not empty contractor.tinNumber ? contractor.tinNumber : '-'}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="contractor.panNo" text="PAN No" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.panNumber ? contractor.panNumber : '-'}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="contractor.gst.registered.state" text="GST Registered State/UT" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.gstRegisteredState ? contractor.gstRegisteredState : '-'}" /></div>
								</div>
							</div>
							<div class="vm-grid-2">
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="contractor.epfNo" text="EPF No" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.epfNumber ? contractor.epfNumber : '-'}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="contractor.esiNo" text="ESI No" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.esiNumber ? contractor.esiNumber : '-'}" /></div>
								</div>
							</div>
						</div>
					</div>

					<!-- Card 5: Bank Details -->
					<div class="vm-card" style="margin-bottom:0;">
						<div class="vm-card-header">
							<h4 class="vm-card-title">
								<span class="vm-card-step">5</span>
								<spring:message code="contractor.section.bank" text="Bank Details" />
							</h4>
						</div>
						<div class="vm-card-body">
							<div class="vm-grid-3">
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="contractor.bank" text="Bank Name" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.bank ? contractor.bank.name : '-'}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="contractor.ifscCode" text="IFSC Code" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.ifscCode ? contractor.ifscCode : '-'}" /></div>
								</div>
								<div class="vm-view-item">
									<div class="vm-view-label"><spring:message code="contractor.bankAccount" text="Bank Account Number" /></div>
									<div class="vm-view-value"><c:out value="${not empty contractor.bankAccount ? contractor.bankAccount : '-'}" /></div>
								</div>
							</div>
						</div>
					</div>
				</div>

				<div class="vm-footer-bar">
					<c:if test="${mode == 'view'}">
						<a href="javascript:void(0)" class="btn btn-default vm-btn" onclick="self.close()">
							<spring:message code="lbl.close" text="Close" />
						</a>
					</c:if>
					<c:if test="${mode == 'create'}">
						<a href="javascript:void(0)" class="btn btn-default vm-btn" onclick="javascript:window.parent.postMessage('close','*');">
							<spring:message code="lbl.close" text="Close" />
						</a>
					</c:if>
				</div>
			</div>
		</div>
	</div>
</div>
