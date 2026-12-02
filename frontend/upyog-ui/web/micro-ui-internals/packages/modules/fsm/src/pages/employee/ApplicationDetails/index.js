import React, { Fragment, useEffect, useState } from "react";
import { useTranslation } from "react-i18next";

import {
  BreakLine,
  Card,
  CardSubHeader,
  StatusTable,
  Row,
  SubmitBar,
  Loader,
  CardSectionHeader,
  ConnectingCheckPoints,
  CheckPoint,
  ActionBar,
  Menu,
  LinkButton,
  Toast,
  Rating,
  ActionLinks,
  Header,
  ImageViewer,
  MultiLink,
} from "@nudmcdgnpm/digit-ui-react-components";

import ActionModal from "./Modal";
import TLCaption from "../../../components/TLCaption";

import { useQueryClient } from "@tanstack/react-query";

import { Link, useParams,  } from "react-router-dom";
import { ViewImages } from "../../../components/ViewImages";
import getPDFData from "../../../getPDFData";

const ApplicationDetails = (props) => {
  const tenantId = Digit.ULBService.getCurrentTenantId();
  const state = Digit.ULBService.getStateId();
  const { t } = useTranslation();
  const navigate = Digit.Hooks.useCustomNavigate();
  const queryClient = useQueryClient();
  let { id: applicationNumber } = useParams();
  const [displayMenu, setDisplayMenu] = useState(false);
  const [selectedAction, setSelectedAction] = useState(null);
  const [config, setCurrentConfig] = useState({});
  const [showModal, setShowModal] = useState(false);
  const [showToast, setShowToast] = useState(null);
  const [imageZoom, setImageZoom] = useState(null);
  const [showAllTimeline, setShowAllTimeline] = useState(false);
  const [viewTimeline, setViewTimeline] = useState(false);
  const DSO = Digit.UserService.hasAccess(["FSM_DSO"]) || false;
  const [showOptions, setShowOptions] = useState(false);
  const [showReceiptOptions, setShowReceiptOptions]=useState(false);
  const isMobile = window.Digit.Utils.browser.isMobile();
  const [shownDownloadOptions, setShoowDownloadOptions]=useState(false)
  const { data: storeData } = Digit.Hooks.useStore.getInitData();

  const { tenants } = storeData || {};

  const { data: paymentsHistory } = Digit.Hooks.fsm.usePaymentHistory(tenantId, applicationNumber);

  const { isLoading, isError, data: applicationDetails, error, refetch: refetchApplicationDetails } = Digit.Hooks.fsm.useApplicationDetail(
    t,
    tenantId,
    applicationNumber,
    {},
    "EMPLOYEE"
  );
  const { isLoading: isDataLoading, isSuccess, data: applicationData, refetch: refetchApplicationData } = Digit.Hooks.fsm.useSearch(
    tenantId,
    { applicationNos: applicationNumber },
    { staleTime: Infinity }
  );

  const {
    isLoading: updatingApplication,
    isError: updateApplicationError,
    data: updateResponse,
    error: updateError,
    mutate,
  } = Digit.Hooks.fsm.useApplicationActions(tenantId);

  const workflowDetails = Digit.Hooks.useWorkflowDetails({
    tenantId: applicationDetails?.tenantId || tenantId,
    id: applicationNumber,
    moduleCode:
      applicationData?.paymentPreference === "POST_PAY"
        ? "FSM_POST_PAY_SERVICE"
        : applicationData?.advanceAmount === 0
          ? "PAY_LATER_SERVICE"
          : applicationData?.advanceAmount > 0
            ? "FSM_ADVANCE_PAY_SERVICE"
            : applicationData?.paymentPreference === null &&
              applicationData?.additionalDetails?.tripAmount === 0 &&
              applicationData?.advanceAmount === null
              ? "FSM_ZERO_PAY_SERVICE"
              : "FSM",
    role: "FSM_EMPLOYEE",
    serviceData: applicationDetails,
    getTripData: true,
  });

  useEffect(() => {
    if (showToast) {
      workflowDetails.revalidate();
    }
  }, [showToast]);

  function onActionSelect(action) {
    setSelectedAction(action);
    setDisplayMenu(false);
  }

  useEffect(() => {
    switch (selectedAction) {
      case "SCHEDULE":
      case "DSO_ACCEPT":
      case "ACCEPT":
      case "ASSIGN":
      case "GENERATE_DEMAND":
      case "FSM_GENERATE_DEMAND":
      case "REASSIGN":
      case "COMPLETE":
      case "COMPLETED":
      case "CANCEL":
      case "SENDBACK":
      case "DSO_REJECT":
      case "REJECT":
      case "DECLINE":
      case "REASSING":
      case "UPDATE":
        return setShowModal(true);
      case "SUBMIT":
      case "FSM_SUBMIT":
        // case !DSO && "SCHEDULE":
        return navigate("/upyog-ui/employee/fsm/modify-application/" + applicationNumber);
      case "PAY":
      case "FSM_PAY":
      case "ADDITIONAL_PAY_REQUEST":
        return navigate(`/upyog-ui/employee/payment/collect/FSM.TRIP_CHARGES/${applicationNumber}?workflow=FSM`);
      default:
        break;
    }
  }, [selectedAction]);

  const closeModal = () => {
    setSelectedAction(null);
    setShowModal(false);
  };

  const closeToast = () => {
    setShowToast(null);
  };

  const handleViewTimeline = () => {
    const timelineSection = document.getElementById('timeline');
    if (timelineSection) {
      timelineSection.scrollIntoView({ behavior: 'smooth' });
    }
    setViewTimeline(true);
  };
  const refreshApplicationAndTimeline = () => {
    workflowDetails.revalidate();
    workflowDetails.refetch?.();
    refetchApplicationDetails?.();
    refetchApplicationData?.();
    queryClient.invalidateQueries({ queryKey: ["workFlowDetails"] });
    queryClient.invalidateQueries({ queryKey: ["FSM_APPLICATION_DETAIL"] });
    queryClient.invalidateQueries({ queryKey: ["FSM_SEARCH"] });
    queryClient.invalidateQueries({ queryKey: ["FSM_CITIZEN_SEARCH"] });
  };

  const submitAction = (data) => {
    const actionTaken = selectedAction;
    mutate(data, {
      onError: (error, variables) => {
        setShowToast({ key: "error", action: error });
        setTimeout(closeToast, 5000);
      },
      onSuccess: (data, variables) => {
        setShowToast({ key: "success", action: actionTaken });
        setTimeout(closeToast, 5000);
        refreshApplicationAndTimeline();
        // Follow-up refetch after async backend workflow/trip persistence completes
        setTimeout(refreshApplicationAndTimeline, 1200);
        const inbox = queryClient.getQueryData(["FUNCTION_RESET_INBOX"]);
        inbox?.revalidate?.();
      },
    });
    closeModal();
  };

  function zoomImageWrapper(imageSource, index) {
    setImageZoom(imageSource);
  }

  function onCloseImageZoom() {
    setImageZoom(null);
  }

  const getTimelineCaptions = (checkpoint) => {
    const __comment = checkpoint?.comment?.split("~");
    const reason = __comment ? __comment[0] : null;
    const reason_comment = __comment ? __comment[1] : null;
    if (checkpoint.status === "CREATED") {
      const caption = {
        date: checkpoint?.auditDetails?.created,
        name: checkpoint?.assigner,
        mobileNumber: applicationData?.citizen?.mobileNumber,
        emailId: applicationData?.citizen?.emailId,
        source: applicationData?.source || "",
      };
      return <TLCaption data={caption} />;
    } else if (
      checkpoint.status === "PENDING_APPL_FEE_PAYMENT" ||
      checkpoint.status === "DSO_REJECTED" ||
      checkpoint.status === "CANCELED" ||
      checkpoint.status === "REJECTED"
    ) {
      const caption = {
        date: checkpoint?.auditDetails?.created,
        name: checkpoint?.assigner,
        comment: reason ? t(`ES_ACTION_REASON_${reason}`) : null,
        otherComment: reason_comment ? reason_comment : null,
      };
      return <TLCaption data={caption} />;
    } else if (checkpoint.status === "DSO_INPROGRESS") {
      const caption = {
        name: checkpoint?.assigner,
        mobileNumber: checkpoint?.assigner?.mobileNumber,
        date: `${t("CS_FSM_EXPECTED_DATE")} ${Digit.DateUtils.ConvertTimestampToDate(applicationData?.possibleServiceDate)}`,
      };
      return <TLCaption data={caption} />;
    } else if (checkpoint.status === "COMPLETED") {
      return (
        <div>
          <Rating withText={true} text={t(`ES_FSM_YOU_RATED`)} currentRating={checkpoint.rating} />
          <Link to={`/upyog-ui/employee/fsm/rate-view/${applicationNumber}`}>
            <ActionLinks>{t("CS_FSM_RATE_VIEW")}</ActionLinks>
          </Link>
        </div>
      );
    } else if (
      checkpoint.status === "WAITING_FOR_DISPOSAL" ||
      checkpoint.status === "DISPOSAL_IN_PROGRESS" ||
      checkpoint.status === "DISPOSED" ||
      checkpoint.status === "CITIZEN_FEEDBACK_PENDING"
    ) {
      const caption = {
        date: checkpoint?.auditDetails?.created,
        name: checkpoint?.assigner,
        mobileNumber: checkpoint?.assigner?.mobileNumber,
      };
      if (checkpoint?.numberOfTrips) caption.comment = `${t("NUMBER_OF_TRIPS")}: ${checkpoint?.numberOfTrips}`;
      return <TLCaption data={caption} />;
    }
  };

  const handleDownloadPdf = async () => {
    const tenantInfo = tenants.find((tenant) => tenant.code === applicationDetails?.tenantId);
    const data = getPDFData({ ...applicationData }, tenantInfo, t);
    Digit.Utils.pdf.generate(data);
    setShowOptions(false);
  };

  const downloadFinalPaymentReceipt = async () => {
    const receiptFile = {
      filestoreIds: [paymentsHistory.Payments[0]?.fileStoreId],
    };

    if (!receiptFile?.fileStoreIds?.[0]) {
      const newResponse = await Digit.PaymentService.generatePdf(state, { Payments: [paymentsHistory.Payments[0]] }, "fsm-receipt");
      const fileStore = await Digit.PaymentService.printReciept(state, {
        fileStoreIds: newResponse.filestoreIds[0],
      });
      window.open(fileStore[newResponse.filestoreIds[0]], "_blank");
      setShowOptions(false);
    } else {
      const fileStore = await Digit.PaymentService.printReciept(state, {
        fileStoreIds: receiptFile.filestoreIds[0],
      });
      window.open(fileStore[receiptFile.filestoreIds[0]], "_blank");
      setShowOptions(false);
    }
  };
  const downloadAdvancePaymentReceipt = async () => {
    const paymemntIndex= paymentsHistory.Payments.length===1  ? 0 : 1;
    const receiptFile = {
      filestoreIds: [paymentsHistory.Payments[paymemntIndex]?.fileStoreId],
    };

    if (!receiptFile?.fileStoreIds?.[0]) {
      const newResponse = await Digit.PaymentService.generatePdf(state, { Payments: [paymentsHistory.Payments[paymemntIndex]] }, "fsm-receipt");
      const fileStore = await Digit.PaymentService.printReciept(state, {
        fileStoreIds: newResponse.filestoreIds[0],
      });
      window.open(fileStore[newResponse.filestoreIds[0]], "_blank");
      setShowOptions(false);
    } else {
      const fileStore = await Digit.PaymentService.printReciept(state, {
        fileStoreIds: receiptFile.filestoreIds[0],
      });
      window.open(fileStore[receiptFile.filestoreIds[0]], "_blank");
      setShowOptions(false);
    }
  };
  const [isDisplayDownloadMenu, setIsDisplayDownloadMenu] = useState(false);

  let dowloadOptions =
    paymentsHistory?.Payments?.length > 0
      ? [
        {
          label: t("CS_COMMON_APPLICATION_ACKNOWLEDGEMENT"),
          onClick: handleDownloadPdf,
        },
        {
          label: t("CS_DOWNLOAD_RECEIPT"),
          onClick: ()=> {
            setShowReceiptOptions(true),
            setShowOptions(false)
          }
           
        },
      ]
      : [
        {
          label: t("CS_COMMON_APPLICATION_ACKNOWLEDGEMENT"),
          onClick: handleDownloadPdf,
        },
      ];
      const receiptOptions=paymentsHistory?.Payments.length>1 ? [
        
        {
          label : t("ADVANCE_PAYMENT_RECEIPT"),
          onClick:downloadAdvancePaymentReceipt
        },
        {
          label : t("FINAL_PAYMENT_RECEIPT"),
          onClick:downloadFinalPaymentReceipt
        }
      
      
      ]:
      [
        {
          label : t("ADVANCE_PAYMENT_RECEIPT"),
          onClick:downloadAdvancePaymentReceipt
        },
      ]

  if (isLoading) {
    return <Loader />;
  }
  const toggleTimeline = () => {
    setShowAllTimeline((prev) => !prev);
  }

  // let deepCopy = _.cloneDeep(workflowDetails)
  // let index1 = 0
  // deepCopy?.data?.timeline.map((check,index) => {
  //   if (check.status == "ASSING_DSO" && index1 ==0)
  //   {
  //       let obj= check
  //       obj.status = "PENDING_PAYYY"
  //       index1 +=1
  //       workflowDetails.data.timeline[index].status ="ASSING_DSO_PAY"
  //       workflowDetails.data.timeline.splice(index, 0, obj);
  //   }
  // })

    return (
    <React.Fragment>
      {!isLoading ? (
        <React.Fragment>
        <div className="cardHeaderWithOptions" style={isMobile ? {} : {width:"100%", display:"flex", alignItems:"center"}}>
        <div  className="fsm-application-details-wrapper">
        <Header>{t("CS_FSM_APPLICATION_DETAIL_TITLE_APPLICATION_DETAILS")}</Header>
        </div>
        <div className="fsm-application-details-flex-row">
        {dowloadOptions && dowloadOptions.length > 0 && !showReceiptOptions && (
          <MultiLink
            className="multilinkWrapper"
            onHeadClick={() => setShowOptions(!showOptions)}
            displayOptions={showOptions}
            options={dowloadOptions}
          />
        )}
        
          <LinkButton label={t("VIEW_TIMELINE")} className="fsm-application-details-action-btn" onClick={handleViewTimeline}></LinkButton>

        </div> 
        <div className="fsm-application-details-flex-row-2">
        {receiptOptions && receiptOptions.length > 0 && showReceiptOptions && (
          <MultiLink
            className="multilinkWrapper"
            onHeadClick={() => setShowReceiptOptions(!showReceiptOptions)}
            displayOptions={showReceiptOptions}
            options={receiptOptions}
            
          />
        )}   
        </div>    
      </div>
          <Card className="fsm fsm-registry-inbox-wrapper">
            {/* {!DSO && (
              <LinkButton
                label={<span className="custom-style">{t("ES_APPLICATION_DETAILS_VIEW_AUDIT_TRAIL")}</span>}
                className="custom-style"
                onClick={() => {
                  navigate(props.parentRoute + "/application-audit/" + applicationNumber);
                }}
              />
            )} */}
            {applicationDetails?.applicationDetails.map((detail, index) => (
              <React.Fragment key={index}>
                {index === 0 ? null : ( // <CardSubHeader className="custom-style">{t(detail.title)}</CardSubHeader>
                  <CardSectionHeader className="fsm-application-timeline-header">{t(detail.title)}</CardSectionHeader>
                )}
                <StatusTable>
                  {detail?.values?.map((value, index) => {
                    if (value === null) return;
                    if (value.map === true && value.value !== "N/A") {
                      return <Row key={t(value.title)} label={t(value.title)} text={<img src={t(value.value)} alt="" />} />;
                    }
                    return (
                      <Row
                        key={t(value.title)}
                        label={t(value.title)}
                        text={t(value.value) || "N/A"}
                        last={index === detail?.values?.length - 1}
                        caption={value.caption}
                        className="border-none"
                      />
                    );
                  })}
                </StatusTable>
              </React.Fragment>
            ))}
            {applicationData?.pitDetail?.additionalDetails?.fileStoreId?.CITIZEN?.length && (
              <>
                <CardSectionHeader className="fsm-application-timeline-header">{t("ES_FSM_SUB_HEADING_CITIZEN_UPLOADS")}</CardSectionHeader>
                <ViewImages
                  fileStoreIds={applicationData?.pitDetail?.additionalDetails?.fileStoreId?.CITIZEN}
                  tenantId={state}
                  onClick={(source, index) => zoomImageWrapper(source, index)}
                />
              </>
            )}
            {applicationData?.pitDetail?.additionalDetails?.fileStoreId?.FSM_DSO?.length && (
              <>
                <CardSectionHeader className="fsm-application-timeline-header">{t("ES_FSM_SUB_HEADING_DSO_UPLOADS")}</CardSectionHeader>
                <ViewImages
                  fileStoreIds={applicationData?.pitDetail?.additionalDetails?.fileStoreId?.FSM_DSO}
                  tenantId={tenantId}
                  onClick={(source, index) => zoomImageWrapper(source, index)}
                />
              </>
            )}
            {imageZoom ? <ImageViewer imageSrc={imageZoom} onClose={onCloseImageZoom} /> : null}

            <BreakLine />
            {(workflowDetails?.isLoading || isDataLoading) && <Loader />}
            {!workflowDetails?.isLoading && !isDataLoading && (
              <Fragment>
                <div id="timeline">
                  <CardSectionHeader className="fsm-application-timeline-header">
                    {t("ES_APPLICATION_DETAILS_APPLICATION_TIMELINE")}
                  </CardSectionHeader>
                  {workflowDetails?.data?.timeline && workflowDetails?.data?.timeline?.length === 1 ? (
                    <CheckPoint
                      isCompleted={true}
                      label={t("CS_COMMON_" + workflowDetails?.data?.timeline[0]?.status)}
                      customChild={getTimelineCaptions(workflowDetails?.data?.timeline[0])}
                    />
                  ) : (
                    <ConnectingCheckPoints>
                      {workflowDetails?.data?.timeline &&
                        workflowDetails?.data?.timeline.slice(0, showAllTimeline ? workflowDetails.data.timeline.length : 2).map((checkpoint, index, arr) => {
                          return (
                            <React.Fragment key={index}>
                              <CheckPoint
                                keyValue={index}
                                isCompleted={index === 0}
                                label={t("CS_COMMON_FSM_" + `${checkpoint.performedAction === "UPDATE" ? "UPDATE_" : ""}` + checkpoint.status)}
                                customChild={getTimelineCaptions(checkpoint)}
                              />
                            </React.Fragment>
                          );
                        })}
                    </ConnectingCheckPoints>
                  )}
                  {workflowDetails?.data?.timeline?.length > 2 && (
                    <LinkButton label={showAllTimeline ? t("COLLAPSE") : t("VIEW_TIMELINE")} onClick={toggleTimeline}>
                    </LinkButton>
                  )}
                </div>
              </Fragment>
            )}
          </Card>
          {showModal ? (
            <ActionModal
              t={t}
              action={selectedAction}
              tenantId={tenantId}
              state={state}
              id={applicationNumber}
              closeModal={closeModal}
              submitAction={submitAction}
              actionData={workflowDetails?.data?.timeline}
              module={workflowDetails?.data?.applicationBusinessService}
              applicationDetails={applicationDetails}
            />
          ) : null}
          {showToast && (
            <Toast
              error={showToast.key === "error" ? true : false}
              label={t(showToast.key === "success" ? `ES_FSM_${showToast.action}_UPDATE_SUCCESS` : showToast.action)}
              onClose={closeToast}
            />
          )}
          {!workflowDetails?.isLoading && workflowDetails?.data?.nextActions?.length === 1 && workflowDetails?.data?.nextActions?.[0]?.action !== "RATE" && (
            <ActionBar className="fsm-index-wrapper">
              <SubmitBar
                label={t(`ES_FSM_${workflowDetails?.data?.nextActions[0].action}`)}
                onSubmit={() => onActionSelect(workflowDetails?.data?.nextActions[0].action)}
              />
            </ActionBar>
          )}
          {!workflowDetails?.isLoading && workflowDetails?.data?.nextActions?.length > 1 && (
            <ActionBar className="fsm-index-wrapper">
              {displayMenu && workflowDetails?.data?.nextActions ? (
                <Menu
                  localeKeyPrefix={"ES_FSM"}
                  options={workflowDetails?.data?.nextActions.map((action) => action.action)}
                  t={t}
                  onSelect={onActionSelect}
                />
              ) : null}
              <SubmitBar label={t("ES_COMMON_TAKE_ACTION")} onSubmit={() => setDisplayMenu(!displayMenu)} />
            </ActionBar>
          )}
        </React.Fragment>
      ) : (
        <Loader />
      )}
    </React.Fragment>
  );
};

export default ApplicationDetails;
