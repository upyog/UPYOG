import { format } from "date-fns";
import React, { useMemo, useState } from "react";
import { useTranslation } from "react-i18next";
import { MultiLink } from "@nudmcdgnpm/digit-ui-react-components";

const toProxiedUrlIfNeeded = (url) => {
  try {
    const parsed = new URL(url, window.location.origin);
    // On local dev (e.g. localhost:3001), route /edcr and /filestore through Vite's proxy to avoid CORS
    if (
      parsed.origin !== window.location.origin &&
      (parsed.pathname.startsWith("/edcr/") || parsed.pathname.startsWith("/filestore/"))
    ) {
      return `${parsed.pathname}${parsed.search}`;
    }
    return parsed.href;
  } catch (e) {
    return url;
  }
};

const getFilenameFromDisposition = (disposition) => {
  if (!disposition) return null;
  const utf8Match = disposition.match(/filename\*=UTF-8''([^;]+)/i);
  if (utf8Match?.[1]) return decodeURIComponent(utf8Match[1]);
  const asciiMatch = disposition.match(/filename="?([^";]+)"?/i);
  return asciiMatch?.[1] || null;
};

const triggerFileDownload = async (url, fallbackFilename) => {
  if (!url) return;
  const fetchUrl = toProxiedUrlIfNeeded(url);
  try {
    const token = window?.Digit?.UserService?.getUser?.()?.access_token;
    const response = await fetch(fetchUrl, {
      method: "GET",
      headers: token ? { "auth-token": token } : undefined,
    });
    if (!response.ok) throw new Error(`HTTP ${response.status}`);
    const blob = await response.blob();
    const blobUrl = window.URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = blobUrl;
    const headerFilename = getFilenameFromDisposition(response.headers.get("content-disposition"));
    link.download = headerFilename || fallbackFilename || "download";
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    setTimeout(() => window.URL.revokeObjectURL(blobUrl), 1000);
  } catch (e) {
    window.open(url, "_blank", "noopener,noreferrer");
  }
};

const Download = ({ dowloadOptions }) => {
  const [showOptions, setShowOptions] = useState(false);

  return (
    <div>
      <MultiLink
        className="multilinkWrapper obps-use-inbox-table-config-spacing"
        onHeadClick={() => setShowOptions(!showOptions)}
        displayOptions={showOptions}
        // showOptions={setShowOptions}
        options={dowloadOptions}
        optionsStyle={{ right: "10px", top: "unset", margin: "0px", position: "absolute" }}
      />
    </div>
  );
};

const useInboxTableConfig = ({ onPageSizeChange, formState, totalCount, table, dispatch, onSortingByData }) => {
  const GetCell = (value) => <span className="cell-text styled-cell">{value}</span>;
  const GetStatusCell = (value) =>  value === "Accepted" ? <span className="sla-cell-success obps-use-inbox-table-config-container-padding">{value}</span> : <span className="sla-cell-error obps-use-inbox-table-config-container-padding">{value}</span>;
  const { t } = useTranslation();

  const tableColumnConfig = useMemo(() => {
    return [
      {
        Header: t("EDCR_COMMON_TABLE_APPL_NO"),
        disableSortBy: true,
        Cell: ({ row }) => {
          return (
            <div>
              <span className="">{row.original["applicationId"]}</span>
            </div>
          );
        },
      },
      {
        Header: t("CS_APPLICATION_DETAILS_APPLICATION_DATE"),
        accessor: "createdDate",
        Cell: ({ row }) => (row.original?.["date"] ? GetCell(format(new Date(row.original?.["date"]), "dd/MM/yyyy")) : ""),
      },

      {
        Header: t("EDCR_COMMON_TABLE_CITY_LABEL"),
        accessor: (row) => t(row?.locality),
        disableSortBy: true,
      },
      {
        Header: t("EDCR_COMMON_TABLE_APPL_NAME"),
        accessor: (row) => row?.owner,
        disableSortBy: true,
      },
      {
        Header: t("EDCR_COMMON_TABLE_SCRUTINY_NO"),
        disableSortBy: true,
        Cell: ({ row }) => {
          return <div>{row.original?.edcrNumber !== "null" ? <span className="">{row.original["edcrNumber"]}</span> : "NA"}</div>;
        },
      },
      {
        Header: t("EDCR_COMMON_TABLE_COL_STATUS"),
        accessor: (row) => GetStatusCell(row?.status),
        disableSortBy: true,
      },
      {
        Header: t("PT_COMMON_TABLE_COL_ACTION_LABEL"),
        Cell: ({ row }) => {
          return (
            <Download
              dowloadOptions={[
                {
                  label: t("BPA_UPLOADED_PLAN_DXF"),
                  onClick: () =>
                    triggerFileDownload(
                      row.original?.["dxfFileurl"],
                      `${row.original?.["applicationId"] || "plan"}.dxf`
                    ),
                },
                {
                  label: t("EDCR_SCUTINY_REPORT"),
                  onClick: () =>
                    triggerFileDownload(
                      row.original?.["planReportUrl"],
                      `${row.original?.["applicationId"] || "scrutiny-report"}.pdf`
                    ),
                },
              ]}
            />
          );
        },
        disableSortBy: true,
      },
    ];
  });

  return {
    getCellProps: (cellInfo) => {
      return {
        style: {
          padding: "20px 18px",
          fontSize: "16px",
        },
      };
    },
    className: "table edcr-citizen-inbox",
    disableSort: false,
    autoSort: false,
    manualPagination: true,
    initSortId: "createdDate",
    onPageSizeChange: onPageSizeChange,
    currentPage: formState.tableForm?.offset / formState.tableForm?.limit,
    onNextPage: () =>
      dispatch({
        action: "mutateTableForm",
        data: { ...formState.tableForm, offset: parseInt(formState.tableForm?.offset) + parseInt(formState.tableForm?.limit) },
      }),
    onPrevPage: () =>
      dispatch({
        action: "mutateTableForm",
        data: { ...formState.tableForm, offset: parseInt(formState.tableForm?.offset) - parseInt(formState.tableForm?.limit) },
      }),
    pageSizeLimit: formState.tableForm?.limit,
    onSort: onSortingByData,
    totalRecords: totalCount,
    onSearch: formState?.searchForm?.message,
    onLastPage: () =>
      dispatch({
        action: "mutateTableForm",
        data: { ...formState.tableForm, offset: Math.ceil(totalCount / 10) * 10 - parseInt(formState.tableForm?.limit) },
      }),
    onFirstPage: () => dispatch({ action: "mutateTableForm", data: { ...formState.tableForm, offset: 0 } }),
    data: table,
    columns: tableColumnConfig,
  };
};

export default useInboxTableConfig;
