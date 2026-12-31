<%@ page contentType="text/html;charset=UTF-8" language="java"%>
<%@ include file="/includes/taglibs.jsp"%>

<c:set var="displayContractor" value="${not empty proposedContractor ? proposedContractor : contractor}" />

<form:form role="form" action="/services/EGF/contractor/inbox/${contractor.id}" modelAttribute="contractor" id="contractorInboxForm" cssClass="form-horizontal form-groups-bordered">
<div class="main-content">
	<div class="row">
		<div class="col-md-12">
			<c:if test="${not empty warningMessage}">
				<div class="alert alert-warning" role="alert"><strong><c:out value="${warningMessage}" /></strong></div>
			</c:if>
			<c:if test="${contractor.approvalStatus eq 'PENDING_UPDATE'}">
				<div class="alert alert-info" role="alert">
					<strong>Pending Modification Request:</strong> Reviewing proposed changes for Contractor
					<strong><c:out value="${contractor.code}" /></strong>. Live active data remains unchanged until approved.
				</div>
			</c:if>
			<c:if test="${contractor.approvalStatus eq 'PENDING_CREATE'}">
				<div class="alert alert-info" role="alert">
					<strong>Pending Creation Approval:</strong> Reviewing new Contractor
					<strong><c:out value="${contractor.code}" /></strong>. Subledger key and Active status will be enabled upon approval.
				</div>
			</c:if>

			<div class="panel panel-primary" data-collapsed="0">
				<div class="panel-heading">
					<div class="panel-title">Contractor Approval</div>
				</div>
				<div class="panel-body">
					<h5 class="text-primary" style="font-weight:700; margin:4px 0 10px;">1. Vendor Identity</h5>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Code</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.code ? '-' : displayContractor.code}" /></div>
						<div class="col-xs-3 add-margin">Name</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.name ? '-' : displayContractor.name}" /></div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Previous Name</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.previousName ? '-' : displayContractor.previousName}" /></div>
						<div class="col-xs-3 add-margin">Type</div>
						<div class="col-sm-3 add-margin view-content">
							<c:choose>
								<c:when test="${displayContractor.contractorType eq 'FIRM'}">Firm</c:when>
								<c:when test="${displayContractor.contractorType eq 'INDIVIDUALS'}">Individuals</c:when>
								<c:when test="${displayContractor.contractorType eq 'COMPANY'}">Company</c:when>
								<c:when test="${displayContractor.contractorType eq 'LLP'}">LLP</c:when>
								<c:otherwise><c:out value="${empty displayContractor.contractorType ? '-' : displayContractor.contractorType}" /></c:otherwise>
							</c:choose>
						</div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">
							<c:choose>
								<c:when test="${displayContractor.contractorType eq 'COMPANY'}">CIN (Corporate Identification Number)</c:when>
								<c:when test="${displayContractor.contractorType eq 'LLP'}">LLPIN (LLP Identification Number)</c:when>
								<c:otherwise>Registration No</c:otherwise>
							</c:choose>
						</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.registrationNumber ? '-' : displayContractor.registrationNumber}" /></div>
						<div class="col-xs-3 add-margin">Status</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.status ? '-' : displayContractor.status.description}" /></div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">MSME (Micro, Small and Medium Enterprises)</div>
						<div class="col-sm-3 add-margin view-content">
							<c:choose>
								<c:when test="${displayContractor.msme == true}">Yes</c:when>
								<c:when test="${displayContractor.msme == false}">No</c:when>
								<c:otherwise>-</c:otherwise>
							</c:choose>
						</div>
						<div class="col-xs-3 add-margin">URN</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.urnNumber ? '-' : displayContractor.urnNumber}" /></div>
					</div>
					<c:if test="${not empty displayContractor.blacklistReason or not empty displayContractor.orderReference}">
						<div class="row add-border">
							<div class="col-xs-3 add-margin">Blacklist Reason</div>
							<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.blacklistReason ? '-' : displayContractor.blacklistReason}" /></div>
							<div class="col-xs-3 add-margin">Order Reference</div>
							<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.orderReference ? '-' : displayContractor.orderReference}" /></div>
						</div>
					</c:if>

					<h5 class="text-primary" style="font-weight:700; margin:16px 0 10px;">2. Address Details</h5>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Correspondence Address</div>
						<div class="col-sm-3 add-margin view-content">
							<c:choose>
								<c:when test="${not empty displayContractor.corrAddressLine1 or not empty displayContractor.corrCity or not empty displayContractor.corrState or not empty displayContractor.corrPincode}">
									<c:out value="${displayContractor.corrAddressLine1}" /><c:if test="${not empty displayContractor.corrAddressLine2}">, <c:out value="${displayContractor.corrAddressLine2}" /></c:if><c:if test="${not empty displayContractor.corrCity}">, <c:out value="${displayContractor.corrCity}" /></c:if><c:if test="${not empty displayContractor.corrState}">, <c:out value="${displayContractor.corrState}" /></c:if><c:if test="${not empty displayContractor.corrPincode}">, <c:out value="${displayContractor.corrPincode}" /></c:if>
								</c:when>
								<c:otherwise><c:out value="${empty displayContractor.correspondenceAddress ? '-' : displayContractor.correspondenceAddress}" /></c:otherwise>
							</c:choose>
						</div>
						<div class="col-xs-3 add-margin">Permanent Address</div>
						<div class="col-sm-3 add-margin view-content">
							<c:choose>
								<c:when test="${not empty displayContractor.permAddressLine1 or not empty displayContractor.permCity or not empty displayContractor.permState or not empty displayContractor.permPincode}">
									<c:out value="${displayContractor.permAddressLine1}" /><c:if test="${not empty displayContractor.permAddressLine2}">, <c:out value="${displayContractor.permAddressLine2}" /></c:if><c:if test="${not empty displayContractor.permCity}">, <c:out value="${displayContractor.permCity}" /></c:if><c:if test="${not empty displayContractor.permState}">, <c:out value="${displayContractor.permState}" /></c:if><c:if test="${not empty displayContractor.permPincode}">, <c:out value="${displayContractor.permPincode}" /></c:if>
								</c:when>
								<c:otherwise><c:out value="${empty displayContractor.paymentAddress ? '-' : displayContractor.paymentAddress}" /></c:otherwise>
							</c:choose>
							<c:if test="${displayContractor.sameAsCorrespondence == true}">
								<span class="label label-info" style="margin-left:6px;">Same as Correspondence</span>
							</c:if>
						</div>
					</div>

					<h5 class="text-primary" style="font-weight:700; margin:16px 0 10px;">3. Contact Details</h5>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Contact Person</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.contactPerson ? '-' : displayContractor.contactPerson}" /></div>
						<div class="col-xs-3 add-margin">Mobile Number</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.mobileNumber ? '-' : displayContractor.mobileNumber}" /></div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Email</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.email ? '-' : displayContractor.email}" /></div>
						<div class="col-xs-3 add-margin">Fax Number</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.faxNumber ? '-' : displayContractor.faxNumber}" /></div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Website URL</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.websiteUrl ? '-' : displayContractor.websiteUrl}" /></div>
						<div class="col-xs-3 add-margin">Narration</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.narration ? '-' : displayContractor.narration}" /></div>
					</div>

					<h5 class="text-primary" style="font-weight:700; margin:16px 0 10px;">4. Statutory Details</h5>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">GSTIN</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.tinNumber ? '-' : displayContractor.tinNumber}" /></div>
						<div class="col-xs-3 add-margin">PAN No</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.panNumber ? '-' : displayContractor.panNumber}" /></div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">GST Registered State/UT</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.gstRegisteredState ? '-' : displayContractor.gstRegisteredState}" /></div>
						<div class="col-xs-3 add-margin">EPF No</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.epfNumber ? '-' : displayContractor.epfNumber}" /></div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">ESI No</div>
						<div class="col-sm-9 add-margin view-content"><c:out value="${empty displayContractor.esiNumber ? '-' : displayContractor.esiNumber}" /></div>
					</div>

					<h5 class="text-primary" style="font-weight:700; margin:16px 0 10px;">5. Bank Details</h5>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Bank</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.bank ? '-' : displayContractor.bank.name}" /></div>
						<div class="col-xs-3 add-margin">IFSC Code</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displayContractor.ifscCode ? '-' : displayContractor.ifscCode}" /></div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Bank Account Number</div>
						<div class="col-sm-9 add-margin view-content"><c:out value="${empty displayContractor.bankAccount ? '-' : displayContractor.bankAccount}" /></div>
					</div>
				</div>
			</div>

			<jsp:include page="../common/commonworkflowhistory-view.jsp" />
			<jsp:include page="../common/commonworkflowmatrix.jsp" />
			<div class="buttonbottom" align="center">
				<table>
					<tr>
						<td id="actionButtons">
							<c:if test="${mode != 'readOnly'}">
								<input type="submit" id="Approve" class="btn btn-primary btn-wf-primary" value="Approve" />
							</c:if>
							<input type="button" name="button2" id="button2" value='<spring:message code="lbl.close" text="Close"/>' class="btn btn-default" onclick="window.parent.postMessage('close','*');window.close();" />
						</td>
					</tr>
				</table>
			</div>
		</div>
	</div>
</div>
</form:form>
<script>
	$('.btn-wf-primary').click(function() {
		$('#workFlowAction').val(this.id || this.value);
	});
</script>
