import React from "react";
import { useTranslation } from "react-i18next";
import { Link, useLocation, useParams } from "react-router-dom";
import { Banner, Card, CardText, SubmitBar, ActionBar } from "@nudmcdgnpm/digit-ui-react-components";
import "./modeOfExecution.css";

const ModeOfExecutionAcknowledgement = ({ parentRoute = "/works-ui/employee/works" }) => {
  const { t } = useTranslation();
  const navigate = Digit.Hooks.useCustomNavigate();
  const location = useLocation();
  const { moeNumber: paramMoeNo } = useParams();

  const state = location?.state || {};
  const moe = state?.moe || {};
  const actionPlan = state?.actionPlan || {};
  const project = state?.project || {};
  const component = state?.component || {};

  const moeId =
    (paramMoeNo ? decodeURIComponent(paramMoeNo) : "") ||
    state?.moeNumber ||
    moe?.applicationNumber ||
    moe?.moeNumber ||
    moe?.id ||
    "";

  const actionPlanNumber =
    moe?.actionPlanNumber || actionPlan?.actionPlanNumber || actionPlan?.applicationNumber || "";
  const projectId = moe?.projectId || project?.projectId || "";
  const componentNumber = moe?.componentNumber || component?.componentNumber || component?.id || "";
  const modeLabel = moe?.modeOfExecution || "";
  const procurementType = moe?.procurementType || "";

  const searchTarget = actionPlanNumber
    ? `${parentRoute}/mode-of-execution?actionPlanNumber=${encodeURIComponent(actionPlanNumber)}`
    : `${parentRoute}/mode-of-execution`;

  return (
    <div style={{ padding: "24px", margin: "0 auto" }}>
      <Card>
        <Banner
          applicationNumber={moeId}
          info={t("WORKS_MOE_ID", "Mode of Execution ID")}
          message={t(
            "WORKS_MOE_SUBMITTED_SUCCESS",
            "Mode of Execution Submitted Successfully"
          )}
          successful={true}
        />

        <CardText style={{ marginTop: "20px", fontSize: "15px", lineHeight: 1.6 }}>
          {t(
            "WORKS_MOE_SUBMITTED_DESC",
            "Your Mode of Execution record has been created successfully. You can return to Mode of Execution Search to continue with other components or return to the Works Inbox."
          )}
        </CardText>

        {(actionPlanNumber || projectId || componentNumber || modeLabel) && (
          <div className="moe-kv-grid" style={{ marginTop: "16px" }}>
            {moeId && (
              <div className="moe-kv-item">
                <span className="moe-kv-item__label">{t("WORKS_MOE_ID", "Mode of Execution ID")}</span>
                <span className="moe-kv-item__val">{moeId}</span>
              </div>
            )}
            {actionPlanNumber && (
              <div className="moe-kv-item">
                <span className="moe-kv-item__label">{t("WORKS_AP_ACTION_ID", "Action Plan ID")}</span>
                <span className="moe-kv-item__val">{actionPlanNumber}</span>
              </div>
            )}
            {projectId && (
              <div className="moe-kv-item">
                <span className="moe-kv-item__label">{t("WORKS_AP_PROJECT_ID", "Project ID")}</span>
                <span className="moe-kv-item__val">{projectId}</span>
              </div>
            )}
            {componentNumber && (
              <div className="moe-kv-item">
                <span className="moe-kv-item__label">{t("WORKS_MOE_COMPONENT", "Component")}</span>
                <span className="moe-kv-item__val">{componentNumber}</span>
              </div>
            )}
            {modeLabel && (
              <div className="moe-kv-item">
                <span className="moe-kv-item__label">{t("WORKS_MOE_MODE_LABEL", "Mode of Execution")}</span>
                <span className="moe-kv-item__val">{modeLabel}</span>
              </div>
            )}
            {procurementType && (
              <div className="moe-kv-item">
                <span className="moe-kv-item__label">{t("WORKS_MOE_PROCUREMENT_TYPE", "Procurement Type")}</span>
                <span className="moe-kv-item__val">{procurementType}</span>
              </div>
            )}
          </div>
        )}

        <div
          style={{
            marginTop: "24px",
            display: "flex",
            flexWrap: "wrap",
            gap: "12px",
            alignItems: "center",
          }}
        >
          <SubmitBar
            label={t("WORKS_MOE_BACK_TO_SEARCH", "Back to Mode of Execution Search")}
            onSubmit={() => navigate(searchTarget)}
          />

          <Link
            to={`${parentRoute}/inbox`}
            style={{
              padding: "10px 20px",
              borderRadius: "6px",
              border: "1.5px solid #584f74",
              color: "#584f74",
              fontWeight: 600,
              textDecoration: "none",
              fontSize: "14px",
            }}
          >
            {t("WORKS_GO_TO_INBOX", "Go to Works Inbox")}
          </Link>

          <Link
            to="/works-ui/employee"
            style={{
              padding: "10px 16px",
              color: "#475569",
              fontWeight: 500,
              textDecoration: "none",
              fontSize: "14px",
            }}
          >
            {t("CORE_COMMON_GO_TO_HOME", "Go to Home")}
          </Link>
        </div>
      </Card>

      <ActionBar>
        <SubmitBar
          label={t("WORKS_GO_TO_INBOX", "Go to Works Inbox")}
          onSubmit={() => navigate(`${parentRoute}/inbox`)}
        />
      </ActionBar>
    </div>
  );
};

export default ModeOfExecutionAcknowledgement;
