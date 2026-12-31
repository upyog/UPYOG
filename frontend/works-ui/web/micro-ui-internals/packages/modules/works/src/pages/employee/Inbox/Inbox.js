import React, { useState, useEffect } from "react";
import { useTranslation } from "react-i18next";
import { Header, BackButton } from "@nudmcdgnpm/digit-ui-react-components";
import WorksDesktopInbox from "../../../components/inbox/WorksDesktopInbox";
import WorksMobileInbox from "../../../components/inbox/WorksMobileInbox";
import { VendorApprovalsPanel } from "../VendorMaster/VendorApprovals";
import "../../../components/inbox/inbox.css";

const Inbox = ({
  parentRoute = "/works-ui/employee/works",
  initialStates = {},
}) => {
  const { t } = useTranslation();
  const tenantId = Digit.ULBService.getCurrentTenantId();

  const [activeInboxTab, setActiveInboxTab] = useState("actionPlans"); // "actionPlans" | "vendorApprovals"
  const [pageOffset, setPageOffset] = useState(initialStates.pageOffset || 0);
  const [pageSize, setPageSize] = useState(initialStates.pageSize || 10);
  const [searchParams, setSearchParams] = useState(initialStates.searchParams || {});
  const [filters, setFilters] = useState(initialStates.filters || {});

  const isMobile = window.Digit?.Utils?.browser?.isMobile();
  const { data: vendorApprovals = [] } = Digit.Hooks.works.useVendorApprovals(tenantId);

  // Reset pagination when search params or filters change
  useEffect(() => {
    setPageOffset(0);
  }, [searchParams, filters]);

  const { isLoading, isError, data, revalidate } = Digit.Hooks.works.useWorksInbox({
    tenantId,
    searchParams,
    filters,
    pagination: {
      limit: pageSize,
      offset: pageOffset,
      sortOrder: "DESC",
    },
  });

  const handleSearch = (newParams) => {
    setSearchParams(newParams);
  };

  const handleClearSearch = () => {
    setSearchParams({});
  };

  const handleFilterChange = (newFilters) => {
    setFilters(newFilters);
  };

  const handlePageSizeChange = (newSize) => {
    setPageSize(newSize);
    setPageOffset(0);
  };

  const fetchNextPage = () => {
    setPageOffset((prev) => prev + pageSize);
  };

  const fetchPrevPage = () => {
    setPageOffset((prev) => Math.max(0, prev - pageSize));
  };

  const actionPlans = data?.ActionPlans || [];
  const totalCount = data?.totalCount || 0;
  const statusCounts = data?.statusCounts || {};
  const statusMap = data?.statusMap || [];

  return (
    <div className="works-inbox-wrapper">
      <div style={{ marginBottom: 12 }}>
        <BackButton>{t("CS_COMMON_BACK", "Back")}</BackButton>
      </div>
      <div className="works-inbox-header">
        <Header>{t("ES_COMMON_INBOX", "Works Inbox")}</Header>
      </div>

      <div className="vm-subnav" style={{ marginBottom: 16 }}>
        <div className="vm-tabs" role="tablist" aria-label="Works Inbox tabs">
          <button
            type="button"
            role="tab"
            aria-selected={activeInboxTab === "actionPlans"}
            className={`vm-tab ${activeInboxTab === "actionPlans" ? "is-active" : ""}`}
            onClick={() => setActiveInboxTab("actionPlans")}
          >
            {t("WORKS_ACTION_PLANS", "Action Plans")}
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={activeInboxTab === "vendorApprovals"}
            className={`vm-tab ${activeInboxTab === "vendorApprovals" ? "is-active" : ""}`}
            onClick={() => setActiveInboxTab("vendorApprovals")}
          >
            {t("WORKS_VM_TAB_APPROVALS", "Vendor Approvals")}
            <span className="vm-badge">{vendorApprovals.length}</span>
          </button>
        </div>
      </div>

      {activeInboxTab === "vendorApprovals" ? (
        <VendorApprovalsPanel />
      ) : isMobile ? (
        <WorksMobileInbox
          data={actionPlans}
          isLoading={isLoading}
          totalCount={totalCount}
          pageSize={pageSize}
          pageOffset={pageOffset}
          onNextPage={fetchNextPage}
          onPrevPage={fetchPrevPage}
          searchParams={searchParams}
          onSearch={handleSearch}
          filters={filters}
          onFilterChange={handleFilterChange}
          statusCounts={statusCounts}
          statusMap={statusMap}
          parentRoute={parentRoute}
        />
      ) : (
        <WorksDesktopInbox
          data={actionPlans}
          isLoading={isLoading}
          totalCount={totalCount}
          pageSize={pageSize}
          pageOffset={pageOffset}
          onPageSizeChange={handlePageSizeChange}
          onNextPage={fetchNextPage}
          onPrevPage={fetchPrevPage}
          searchParams={searchParams}
          onSearch={handleSearch}
          onClearSearch={handleClearSearch}
          filters={filters}
          onFilterChange={handleFilterChange}
          statusCounts={statusCounts}
          statusMap={statusMap}
          parentRoute={parentRoute}
        />
      )}
    </div>
  );
};

export default Inbox;

