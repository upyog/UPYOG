<%@ page contentType="text/html;charset=UTF-8" language="java"%>
<%@ include file="/includes/taglibs.jsp"%>

<c:set var="displaySupplier" value="${not empty proposedSupplier ? proposedSupplier : supplier}" />

<form:form role="form" action="/services/EGF/supplier/inbox/${supplier.id}" modelAttribute="supplier" id="supplierInboxForm" cssClass="form-horizontal form-groups-bordered">
<div class="main-content">
	<div class="row">
		<div class="col-md-12">
			<c:if test="${not empty warningMessage}">
				<div class="alert alert-warning" role="alert"><strong><c:out value="${warningMessage}" /></strong></div>
			</c:if>
			<c:if test="${supplier.approvalStatus eq 'PENDING_UPDATE'}">
				<div class="alert alert-info" role="alert">
					<strong>Pending Modification Request:</strong> Reviewing proposed changes for Supplier
					<strong><c:out value="${supplier.code}" /></strong>. Live active data remains unchanged until approved.
				</div>
			</c:if>
			<c:if test="${supplier.approvalStatus eq 'PENDING_CREATE'}">
				<div class="alert alert-info" role="alert">
					<strong>Pending Creation Approval:</strong> Reviewing new Supplier
					<strong><c:out value="${supplier.code}" /></strong>. Subledger key and Active status will be enabled upon approval.
				</div>
			</c:if>

			<div class="panel panel-primary" data-collapsed="0">
				<div class="panel-heading">
					<div class="panel-title">Supplier Approval</div>
				</div>
				<div class="panel-body">
					<h5 class="text-primary" style="font-weight:700; margin:4px 0 10px;">1. Vendor Identity</h5>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Code</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.code ? '-' : displaySupplier.code}" /></div>
						<div class="col-xs-3 add-margin">Name</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.name ? '-' : displaySupplier.name}" /></div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Previous Name</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.previousName ? '-' : displaySupplier.previousName}" /></div>
						<div class="col-xs-3 add-margin">Type</div>
						<div class="col-sm-3 add-margin view-content">
							<c:choose>
								<c:when test="${displaySupplier.supplierType eq 'FIRM'}">Firm</c:when>
								<c:when test="${displaySupplier.supplierType eq 'INDIVIDUALS'}">Individuals</c:when>
								<c:when test="${displaySupplier.supplierType eq 'COMPANY'}">Company</c:when>
								<c:when test="${displaySupplier.supplierType eq 'LLP'}">LLP</c:when>
								<c:otherwise><c:out value="${empty displaySupplier.supplierType ? '-' : displaySupplier.supplierType}" /></c:otherwise>
							</c:choose>
						</div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">
							<c:choose>
								<c:when test="${displaySupplier.supplierType eq 'COMPANY'}">CIN (Corporate Identification Number)</c:when>
								<c:when test="${displaySupplier.supplierType eq 'LLP'}">LLPIN (LLP Identification Number)</c:when>
								<c:otherwise>Registration No</c:otherwise>
							</c:choose>
						</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.registrationNumber ? '-' : displaySupplier.registrationNumber}" /></div>
						<div class="col-xs-3 add-margin">Status</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.status ? '-' : displaySupplier.status.description}" /></div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">MSME (Micro, Small and Medium Enterprises)</div>
						<div class="col-sm-3 add-margin view-content">
							<c:choose>
								<c:when test="${displaySupplier.msme == true}">Yes</c:when>
								<c:when test="${displaySupplier.msme == false}">No</c:when>
								<c:otherwise>-</c:otherwise>
							</c:choose>
						</div>
						<div class="col-xs-3 add-margin">URN</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.urnNumber ? '-' : displaySupplier.urnNumber}" /></div>
					</div>
					<c:if test="${not empty displaySupplier.blacklistReason or not empty displaySupplier.orderReference}">
						<div class="row add-border">
							<div class="col-xs-3 add-margin">Blacklist Reason</div>
							<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.blacklistReason ? '-' : displaySupplier.blacklistReason}" /></div>
							<div class="col-xs-3 add-margin">Order Reference</div>
							<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.orderReference ? '-' : displaySupplier.orderReference}" /></div>
						</div>
					</c:if>

					<h5 class="text-primary" style="font-weight:700; margin:16px 0 10px;">2. Address Details</h5>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Correspondence Address</div>
						<div class="col-sm-3 add-margin view-content">
							<c:choose>
								<c:when test="${not empty displaySupplier.corrAddressLine1 or not empty displaySupplier.corrCity or not empty displaySupplier.corrState or not empty displaySupplier.corrPincode}">
									<c:out value="${displaySupplier.corrAddressLine1}" /><c:if test="${not empty displaySupplier.corrAddressLine2}">, <c:out value="${displaySupplier.corrAddressLine2}" /></c:if><c:if test="${not empty displaySupplier.corrCity}">, <c:out value="${displaySupplier.corrCity}" /></c:if><c:if test="${not empty displaySupplier.corrState}">, <c:out value="${displaySupplier.corrState}" /></c:if><c:if test="${not empty displaySupplier.corrPincode}">, <c:out value="${displaySupplier.corrPincode}" /></c:if>
								</c:when>
								<c:otherwise><c:out value="${empty displaySupplier.correspondenceAddress ? '-' : displaySupplier.correspondenceAddress}" /></c:otherwise>
							</c:choose>
						</div>
						<div class="col-xs-3 add-margin">Permanent Address</div>
						<div class="col-sm-3 add-margin view-content">
							<c:choose>
								<c:when test="${not empty displaySupplier.permAddressLine1 or not empty displaySupplier.permCity or not empty displaySupplier.permState or not empty displaySupplier.permPincode}">
									<c:out value="${displaySupplier.permAddressLine1}" /><c:if test="${not empty displaySupplier.permAddressLine2}">, <c:out value="${displaySupplier.permAddressLine2}" /></c:if><c:if test="${not empty displaySupplier.permCity}">, <c:out value="${displaySupplier.permCity}" /></c:if><c:if test="${not empty displaySupplier.permState}">, <c:out value="${displaySupplier.permState}" /></c:if><c:if test="${not empty displaySupplier.permPincode}">, <c:out value="${displaySupplier.permPincode}" /></c:if>
								</c:when>
								<c:otherwise><c:out value="${empty displaySupplier.paymentAddress ? '-' : displaySupplier.paymentAddress}" /></c:otherwise>
							</c:choose>
							<c:if test="${displaySupplier.sameAsCorrespondence == true}">
								<span class="label label-info" style="margin-left:6px;">Same as Correspondence</span>
							</c:if>
						</div>
					</div>

					<h5 class="text-primary" style="font-weight:700; margin:16px 0 10px;">3. Contact Details</h5>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Contact Person</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.contactPerson ? '-' : displaySupplier.contactPerson}" /></div>
						<div class="col-xs-3 add-margin">Mobile Number</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.mobileNumber ? '-' : displaySupplier.mobileNumber}" /></div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Email</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.email ? '-' : displaySupplier.email}" /></div>
						<div class="col-xs-3 add-margin">Fax Number</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.faxNumber ? '-' : displaySupplier.faxNumber}" /></div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Website URL</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.websiteUrl ? '-' : displaySupplier.websiteUrl}" /></div>
						<div class="col-xs-3 add-margin">Narration</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.narration ? '-' : displaySupplier.narration}" /></div>
					</div>

					<h5 class="text-primary" style="font-weight:700; margin:16px 0 10px;">4. Statutory Details</h5>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">GSTIN</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.tinNumber ? '-' : displaySupplier.tinNumber}" /></div>
						<div class="col-xs-3 add-margin">PAN No</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.panNumber ? '-' : displaySupplier.panNumber}" /></div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">GST Registered State/UT</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.gstRegisteredState ? '-' : displaySupplier.gstRegisteredState}" /></div>
						<div class="col-xs-3 add-margin">EPF No</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.epfNumber ? '-' : displaySupplier.epfNumber}" /></div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">ESI No</div>
						<div class="col-sm-9 add-margin view-content"><c:out value="${empty displaySupplier.esiNumber ? '-' : displaySupplier.esiNumber}" /></div>
					</div>

					<h5 class="text-primary" style="font-weight:700; margin:16px 0 10px;">5. Bank Details</h5>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Bank</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.bank ? '-' : displaySupplier.bank.name}" /></div>
						<div class="col-xs-3 add-margin">IFSC Code</div>
						<div class="col-sm-3 add-margin view-content"><c:out value="${empty displaySupplier.ifscCode ? '-' : displaySupplier.ifscCode}" /></div>
					</div>
					<div class="row add-border">
						<div class="col-xs-3 add-margin">Bank Account Number</div>
						<div class="col-sm-9 add-margin view-content"><c:out value="${empty displaySupplier.bankAccount ? '-' : displaySupplier.bankAccount}" /></div>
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
