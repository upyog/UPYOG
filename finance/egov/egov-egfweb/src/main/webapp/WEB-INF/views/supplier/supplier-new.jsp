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
<form:form role="form" action="create" modelAttribute="supplier" id="supplierform" cssClass="form-horizontal form-groups-bordered" enctype="multipart/form-data">
<div class="main-content">
	<div class="row">
		<div class="col-md-12">
			<div class="panel panel-primary" data-collapsed="0">
				<div class="panel-heading control-label">
					 <div class="panel-title"><spring:message code="title.supplier.create" text="Supplier Master"/></div>
				</div>
			    <%@ include file="supplier-form.jsp"%>
			    <jsp:include page="../common/commonworkflowmatrix.jsp" />
			    <div class="vm-footer-bar">
			        <a href='javascript:void(0)' class='btn btn-default vm-btn' onclick="javascript:window.parent.postMessage('close','*');"><spring:message code='lbl.close' text="Close"/></a>
			        <button type="button" class="btn btn-default vm-btn" id="button" name="clear" onclick="resetSupplierCreateForm(this.form);"><spring:message code='lbl.clear' text="Clear"/></button>
			        <c:choose>
			            <c:when test="${not empty validActionList}">
			                <c:forEach items="${validActionList}" var="validBtn">
			                    <button type='submit' class='btn vm-btn vm-btn-primary btn-wf-primary' id="${validBtn}" value="${validBtn}">${validBtn}</button>
			                </c:forEach>
			            </c:when>
			            <c:otherwise>
			                <button type='submit' class='btn vm-btn vm-btn-primary' id="buttonSubmit"><spring:message code='lbl.create' text="Create"/></button>
			            </c:otherwise>
			        </c:choose>
			    </div>
		    </div>
		</div>
	</div>
</div>
</form:form>
<script>
	$('#buttonSubmit, .btn-wf-primary').click(function(e) {
		if ($(this).hasClass('btn-wf-primary')) {
			$('#workFlowAction').val(this.id || this.value);
		}
		if (typeof syncSupplierCreateBeforeSubmit === 'function') {
			syncSupplierCreateBeforeSubmit();
		}
		if ($('form').valid() && (typeof validateSupplierCreateForm !== 'function' || validateSupplierCreateForm())) {
		} else {
			e.preventDefault();
		}
	});
</script>
<script src="<cdn:url value='/resources/global/js/egov/patternvalidation.js?rnd=${app_release_no}' context='/services/egi'/>"></script>
<script type="text/javascript" src="<cdn:url value='/resources/app/js/supplierHelper.js?rnd=${app_release_no}' context='/services/EGF'/>"></script>
