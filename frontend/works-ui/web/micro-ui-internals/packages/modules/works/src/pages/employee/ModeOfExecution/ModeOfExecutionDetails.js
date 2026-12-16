import React from "react";
import { useTranslation } from "react-i18next";
import { useParams, useLocation } from "react-router-dom";
import { Header, BackButton } from "@nudmcdgnpm/digit-ui-react-components";
import ApplicationDetailsTemplate from "../../../../../templates/ApplicationDetails";

const ModeOfExecutionDetails = () => {
  const { t } = useTranslation();
  const tenantId = Digit.ULBService.getCurrentTenantId();
  const { componentId } = useParams();
  const location = useLocation();

  const searchParams = new URLSearchParams(location.search);
  const projectId =
    searchParams.get("projectIds") ||
    searchParams.get("projectId") ||
    location.state?.project?.projectId ||
    location.state?.modeOfExecution?.projectId ||
    "";

  const componentNumber = componentId ? decodeURIComponent(componentId) : "";
  const initialRecord = location.state?.modeOfExecution || null;

  const {
    isLoading,
    isError,
    data: moeDetails,
  } = Digit.Hooks.works.useModeOfExecutionDetails({
    tenantId,
    componentNumber,
    projectId,
    initialRecord,
  });

  const applicationNumber =
    moeDetails?.applicationData?.applicationNumber || componentNumber;

  return (
    <div style={{ padding: "16px 24px 80px" }}>
      <div style={{ marginBottom: "12px" }}>
        <BackButton>{t("CS_COMMON_BACK", "Back")}</BackButton>
      </div>

      <Header styles={{ fontSize: "28px", marginBottom: "16px" }}>
        {t("WORKS_MOE_DETAILS_TITLE", "Mode of Execution Details")}
      </Header>

      {isError ? (
        <div
          style={{
            padding: "24px",
            background: "#fff",
            borderRadius: "8px",
            border: "1px solid #fecaca",
            color: "#b91c1c",
          }}
        >
          {t("WORKS_MOE_DETAILS_LOAD_ERROR", "Failed to load Mode of Execution details.")}
        </div>
      ) : !isLoading && !moeDetails ? (
        <div
          style={{
            padding: "24px",
            background: "#fff",
            borderRadius: "8px",
            border: "1px solid #e2e8f0",
            color: "#475569",
          }}
        >
          {t("WORKS_MOE_DETAILS_NOT_FOUND", "No Mode of Execution record found for this component.")}
        </div>
      ) : (
        <ApplicationDetailsTemplate
          applicationDetails={moeDetails}
          isLoading={isLoading}
          isDataLoading={isLoading}
          applicationData={moeDetails?.applicationData}
          workflowDetails={{ data: {}, isLoading: false }}
          businessService="WMS_MODE_OF_EXECUTION"
          moduleCode="WORKS"
          id={applicationNumber}
          showTimeLine={false}
        />
      )}
    </div>
  );
};

export default ModeOfExecutionDetails;
