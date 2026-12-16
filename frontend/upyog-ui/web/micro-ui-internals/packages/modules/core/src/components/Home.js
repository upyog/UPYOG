import {
  BackButton,
  BillsIcon,
  CitizenHomeCard,
  CitizenInfoLabel,
  FSMIcon,
  Loader,
  MCollectIcon,
  OBPSIcon,
  PGRIcon,
  PTIcon,
  TLIcon,
  WSICon,
  PTRIcon,
  CHBIcon
} from "@nudmcdgnpm/digit-ui-react-components";
import React, { useState } from "react";
import { Link } from "react-router-dom";
import { useTranslation } from "react-i18next";
import EmployeeDashboard from "./EmployeeDashboard";

/* 
Feature :: Citizen All service screen cards
*/
export const processLinkData = (newData, code, t) => {
  const obj = newData?.[`${code}`];
  if (obj) {
    obj.map((link) => {
      (link.link = link["navigationURL"]), (link.i18nKey = t(link["name"]));
    });
  }
  const newObj = {
    links: obj?.reverse(),
    header: Digit.Utils.locale.getTransformedLocale(`ACTION_TEST_${code}`),
    iconName: `CITIZEN_${code}_ICON`,
  };
  if (code === "FSM") {
    const roleBasedLoginRoutes = [
      {
        role: "FSM_DSO",
        from: "/upyog-ui/citizen/fsm/dso-dashboard",
        dashoardLink: "CS_LINK_DSO_DASHBOARD",
        loginLink: "CS_LINK_LOGIN_DSO",
      },
    ];
    //RAIN-7297
    roleBasedLoginRoutes.map(({ role, from, loginLink, dashoardLink }) => {
      if (Digit.UserService.hasAccess(role))
        newObj?.links?.push({
          link: from,
          i18nKey: t(dashoardLink),
        });
      else
        newObj?.links?.push({
          link: `/upyog-ui/citizen/login`,
          state: { role: "FSM_DSO", from },
          i18nKey: t(loginLink),
        });
    });
  }

  return newObj;
};
const iconSelector = (code = "") => {
  const key = (code || "").toLowerCase();
  if (key === "pt" || key.includes("property")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M3 10.5L12 3l9 7.5" />
        <path d="M5 9.5V19a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V9.5" />
        <path d="M9 20v-6h6v6" />
      </svg>
    );
  }
  if (key === "ws" || key.includes("water") || key.includes("sewerage")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M12 2.69l5.66 5.66a8 8 0 1 1-11.31 0z" />
        <path d="M8.5 15.5c1.2 1 2.8 1 4 0s2.8-1 3.5 0" />
      </svg>
    );
  }
  if (key === "tl" || key.includes("trade")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M3 9l2-5h14l2 5" />
        <path d="M3 9c0 1.7 1.3 3 3 3s3-1.3 3-3c0 1.7 1.3 3 3 3s3-1.3 3-3c0 1.7 1.3 3 3 3s3-1.3 3-3" />
        <path d="M5 12v8h14v-8" />
        <path d="M10 16h4v4h-4z" />
      </svg>
    );
  }
  if (key === "obps" || key === "bpa" || key === "obpas" || key.includes("building")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <circle cx="12" cy="5" r="2" />
        <path d="M10.5 6.8L5 21" />
        <path d="M13.5 6.8L19 21" />
        <path d="M7 15h10" />
      </svg>
    );
  }
  if (key === "pgrai" || key.includes("pgrai")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <rect x="4" y="8" width="16" height="12" rx="3" />
        <line x1="12" y1="3" x2="12" y2="8" />
        <circle cx="12" cy="3" r="1" />
        <circle cx="9" cy="13" r="1.2" fill="currentColor" />
        <circle cx="15" cy="13" r="1.2" fill="currentColor" />
        <line x1="9" y1="17" x2="15" y2="17" />
      </svg>
    );
  }
  if (key === "pgr" || key.includes("grievance")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M4 13v-1a8 8 0 0 1 16 0v1" />
        <rect x="2" y="12" width="4" height="6" rx="2" />
        <rect x="18" y="12" width="4" height="6" rx="2" />
        <path d="M20 18v1a3 3 0 0 1-3 3h-4" />
      </svg>
    );
  }
  if (key === "fsm" || key.includes("desludg")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <rect x="1" y="7" width="13" height="8" rx="4" />
        <path d="M14 10h4l3 3v3h-7v-6z" />
        <circle cx="5.5" cy="18" r="2" />
        <circle cx="17.5" cy="18" r="2" />
      </svg>
    );
  }
  if (key.includes("mcollect") || key === "mc") {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <ellipse cx="12" cy="6" rx="7" ry="3" />
        <path d="M5 6v6c0 1.66 3.13 3 7 3s7-1.34 7-3V6" />
        <path d="M5 12v6c0 1.66 3.13 3 7 3s7-1.34 7-3v-6" />
      </svg>
    );
  }
  if (key.includes("bill") || key.includes("payment")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <rect x="4" y="2" width="16" height="20" rx="2" />
        <line x1="8" y1="6" x2="16" y2="6" />
        <line x1="8" y1="11" x2="16" y2="11" />
        <line x1="8" y1="16" x2="12" y2="16" />
      </svg>
    );
  }
  if (key === "ptr" || key.includes("pet")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <circle cx="7.5" cy="7.5" r="1.8" />
        <circle cx="12" cy="5.5" r="1.8" />
        <circle cx="16.5" cy="7.5" r="1.8" />
        <circle cx="19" cy="12" r="1.6" />
        <path d="M12 11.5c-3 0-5.5 2.5-5.5 5.2 0 1.6 1.2 2.8 2.8 2.8 1 0 1.8-.4 2.7-.4s1.7.4 2.7.4c1.6 0 2.8-1.2 2.8-2.8 0-2.7-2.5-5.2-5.5-5.2z" />
      </svg>
    );
  }
  if (key === "chb" || key.includes("hall") || key.includes("venue")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <rect x="3" y="4" width="18" height="17" rx="2" />
        <line x1="16" y1="2" x2="16" y2="6" />
        <line x1="8" y1="2" x2="8" y2="6" />
        <line x1="3" y1="9" x2="21" y2="9" />
      </svg>
    );
  }
  if (key === "ads" || key === "adv" || key.includes("advert")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M3 11l14-5v12L3 13v-2z" />
        <path d="M7 14l1.5 5a1.5 1.5 0 0 0 2.9-.8L10 13.5" />
        <path d="M20 8c1.3 1.3 1.3 4.7 0 6" />
      </svg>
    );
  }
  if (key.includes("birth")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M4 12h15a7 7 0 0 1-14 0z" />
        <path d="M19 12V5a7 7 0 0 0-7 7" />
        <circle cx="8" cy="20" r="2" />
        <circle cx="16" cy="20" r="2" />
      </svg>
    );
  }
  if (key.includes("death")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" />
        <polyline points="14 2 14 8 20 8" />
        <line x1="12" y1="11" x2="12" y2="17" />
        <line x1="9" y1="14" x2="15" y2="14" />
      </svg>
    );
  }
  if (key.includes("fire") || key === "noc") {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M12 2l7 3v6c0 5-3.2 8.7-7 11-3.8-2.3-7-6-7-11V5l7-3z" />
        <path d="M12 8.5c1.5 1.8 2.5 3.1 2.5 4.7a2.5 2.5 0 0 1-5 0c0-1.6 1-2.9 2.5-4.7z" />
      </svg>
    );
  }
  if (key === "gc" || key.includes("garbage")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <polyline points="3 6 5 6 21 6" />
        <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2" />
        <line x1="10" y1="11" x2="10" y2="17" />
        <line x1="14" y1="11" x2="14" y2="17" />
      </svg>
    );
  }
  if (key === "gis") {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M12 2a6 6 0 0 0-6 6c0 4.5 6 10 6 10s6-5.5 6-10a6 6 0 0 0-6-6z" />
        <circle cx="12" cy="8" r="2" />
        <path d="M4 19l4-1.5 4 1.5 4-1.5 4 1.5" />
      </svg>
    );
  }
  if (key === "est" || key === "estate") {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <circle cx="7.5" cy="15.5" r="4.5" />
        <path d="M10.7 12.3L21 2" />
        <path d="M17 6l3 3" />
        <path d="M14 9l2.5 2.5" />
      </svg>
    );
  }
  if (key === "ew" || key.includes("ewaste")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M9 2v5" />
        <path d="M15 2v5" />
        <path d="M6 7h12v4a6 6 0 0 1-12 0V7z" />
        <path d="M12 17v5" />
      </svg>
    );
  }
  if (key === "ndc" || key.includes("nodue")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <circle cx="12" cy="9" r="6" />
        <polyline points="9.5 9 11.2 10.8 14.8 7.2" />
        <path d="M8.5 14L7 22l5-2.5L17 22l-1.5-8" />
      </svg>
    );
  }
  if (key === "cnd") {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M3 21h10" />
        <path d="M6 21V4l14 3h-14" />
        <line x1="17" y1="7" x2="17" y2="13" />
        <rect x="14" y="13" width="6" height="5" rx="1" />
      </svg>
    );
  }
  if (key === "sv" || key.includes("vending")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M4 9a8 8 0 0 1 16 0Z" />
        <line x1="12" y1="9" x2="12" y2="14" />
        <rect x="5" y="14" width="14" height="4" rx="1" />
        <circle cx="8" cy="20" r="1.8" />
        <circle cx="16" cy="20" r="1.8" />
      </svg>
    );
  }
  if (key === "wt" || key.includes("request")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M10 4h4" />
        <line x1="12" y1="4" x2="12" y2="7" />
        <path d="M4 17a8 8 0 0 1 16 0Z" />
        <line x1="2" y1="20" x2="22" y2="20" />
      </svg>
    );
  }
  if (key.includes("verification")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <circle cx="10.5" cy="10.5" r="6.5" />
        <line x1="21" y1="21" x2="15.2" y2="15.2" />
        <polyline points="8 10.5 10 12.5 13.5 8.8" />
      </svg>
    );
  }
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <rect x="3" y="3" width="7" height="7" rx="1.5" />
      <rect x="14" y="3" width="7" height="7" rx="1.5" />
      <rect x="3" y="14" width="7" height="7" rx="1.5" />
      <rect x="14" y="14" width="7" height="7" rx="1.5" />
    </svg>
  );
};

const moduleColorMap = {
  PT: { color: "#4F46E5", bg: "#EEF2FF", border: "#C7D2FE" },
  WS: { color: "#0284C7", bg: "#E0F2FE", border: "#BAE6FD" },
  TL: { color: "#059669", bg: "#ECFDF5", border: "#A7F3D0" },
  OBPS: { color: "#EA580C", bg: "#FFF7ED", border: "#FED7AA" },
  BPA: { color: "#EA580C", bg: "#FFF7ED", border: "#FED7AA" },
  OBPAS: { color: "#EA580C", bg: "#FFF7ED", border: "#FED7AA" },
  PGR: { color: "#E11D48", bg: "#FFF1F2", border: "#FECDD3" },
  PGRAI: { color: "#A21CAF", bg: "#FAE8FF", border: "#F0ABFC" },
  MCollect: { color: "#CA8A04", bg: "#FEFCE8", border: "#FEF08A" },
  mCollect: { color: "#CA8A04", bg: "#FEFCE8", border: "#FEF08A" },
  PTR: { color: "#B45309", bg: "#FEF3C7", border: "#FDE68A" },
  FSM: { color: "#0891B2", bg: "#ECFEFF", border: "#A5F3FC" },
  Ewaste: { color: "#16A34A", bg: "#F0FDF4", border: "#BBF7D0" },
  EWASTE: { color: "#16A34A", bg: "#F0FDF4", border: "#BBF7D0" },
  EW: { color: "#16A34A", bg: "#F0FDF4", border: "#BBF7D0" },
  ADS: { color: "#DC2626", bg: "#FEF2F2", border: "#FECACA" },
  ADV: { color: "#DC2626", bg: "#FEF2F2", border: "#FECACA" },
  CHB: { color: "#9333EA", bg: "#FAF5FF", border: "#E9D5FF" },
  Bills: { color: "#2563EB", bg: "#EFF6FF", border: "#BFDBFE" },
  Payment: { color: "#2563EB", bg: "#EFF6FF", border: "#BFDBFE" },
  EST: { color: "#1D4ED8", bg: "#EFF6FF", border: "#BFDBFE" },
  NDC: { color: "#10B981", bg: "#ECFDF5", border: "#A7F3D0" },
  GC: { color: "#15803D", bg: "#DCFCE7", border: "#86EFAC" },
  GIS: { color: "#0369A1", bg: "#E0F2FE", border: "#7DD3FC" },
  WT: { color: "#4338CA", bg: "#E0E7FF", border: "#C7D2FE" },
  SV: { color: "#0F766E", bg: "#CCFBF1", border: "#99F6E4" },
  CND: { color: "#D97706", bg: "#FFFBEB", border: "#FDE68A" },
  BIRTH: { color: "#DB2777", bg: "#FDF2F8", border: "#FBCFE8" },
  DEATH: { color: "#475569", bg: "#F1F5F9", border: "#CBD5E1" },
  FIRENOC: { color: "#DC2626", bg: "#FEF2F2", border: "#FECACA" },
  VERIFICATIONSEARCH: { color: "#0284C7", bg: "#E0F2FE", border: "#BAE6FD" },
};

const FALLBACK_PALETTE = [
  { color: "#4F46E5", bg: "#EEF2FF", border: "#C7D2FE" },
  { color: "#059669", bg: "#ECFDF5", border: "#A7F3D0" },
  { color: "#0284C7", bg: "#E0F2FE", border: "#BAE6FD" },
  { color: "#9333EA", bg: "#FAF5FF", border: "#E9D5FF" },
  { color: "#EA580C", bg: "#FFF7ED", border: "#FED7AA" },
  { color: "#E11D48", bg: "#FFF1F2", border: "#FECDD3" },
];

const resolveModuleTheme = (code = "", index = 0) => {
  const upper = (code || "").toUpperCase();
  if (moduleColorMap[code]) return moduleColorMap[code];
  if (moduleColorMap[upper]) return moduleColorMap[upper];
  return FALLBACK_PALETTE[index % FALLBACK_PALETTE.length];
};

const modulePriorityOrder = [
  "PT",
  "WS",
  "TL",
  "OBPS",
  "BPA",
  "OBPAS",
  "PGR",
  "MCOLLECT",
  "MCollect",
  "mCollect",
  "PTR",
  "FSM",
  "EWASTE",
  "Ewaste",
  "EW",
  "ADV",
  "ADS",
  "CHB",
];

const getModulePriority = (code = "") => {
  const upper = (code || "").toUpperCase();
  const index = modulePriorityOrder.findIndex((m) => m.toUpperCase() === upper);
  return index !== -1 ? index : 999;
};

const CitizenHome = ({ modules = [], getCitizenMenu, fetchedCitizen, isLoading }) => {
  const { t } = useTranslation();
  const [searchTerm, setSearchTerm] = useState("");
  const [activeCategory, setActiveCategory] = useState("ALL");

  if (isLoading) {
    return <Loader />;
  }

  const sortedModules = [...modules].sort((a, b) => {
    const priorityA = getModulePriority(a?.code);
    const priorityB = getModulePriority(b?.code);
    if (priorityA !== priorityB) {
      return priorityA - priorityB;
    }
    return (a?.code || "").localeCompare(b?.code || "");
  });

  // Pre-process modules with their link data
  const processedModules = sortedModules
    .filter((mod) => mod)
    .map(({ code }) => {
      const mdmsDataObj = fetchedCitizen ? processLinkData(getCitizenMenu, code, t) : undefined;
      const rawLinks = mdmsDataObj?.links?.filter((ele) => ele?.link)?.sort((x, y) => (x?.orderNumber || 0) - (y?.orderNumber || 0)) || [];
      const links = rawLinks.map((item) => ({
        ...item,
        sidebarURL: item.sidebarURL ? item.sidebarURL.replace("digit-ui", "upyog-ui") : item.sidebarURL,
        navigationURL: item.navigationURL ? item.navigationURL.replace("digit-ui", "upyog-ui") : item.navigationURL,
        link: item.link ? item.link.replace("digit-ui", "upyog-ui") : item.link,
      }));
      const rawHeader = mdmsDataObj?.header;
      const header = rawHeader ? (t(rawHeader) !== rawHeader ? t(rawHeader) : rawHeader.replace("ACTION_TEST_", "").replace(/_/g, " ")) : code;
      const theme = resolveModuleTheme(code, sortedModules.findIndex((m) => m?.code === code));

      return {
        code,
        header,
        links,
        theme,
        isInfo: code === "OBPS" || code === "BPA" || code === "OBPAS",
      };
    })
    .filter((mod) => mod.links.length > 0);

  const totalAllServicesCount = processedModules.reduce((sum, m) => sum + m.links.length, 0);

  // Categories for pills with counts
  const categories = [
    { code: "ALL", label: t("ALL_SERVICES", "All Services"), count: totalAllServicesCount },
    ...processedModules.map((m) => ({ code: m.code, label: m.header, count: m.links.length })),
  ];

  // Filter based on search query & active category
  const filteredModules = processedModules
    .filter((mod) => activeCategory === "ALL" || mod.code === activeCategory)
    .map((mod) => {
      if (!searchTerm.trim()) return mod;
      const term = searchTerm.toLowerCase().trim();
      const matchesHeader = mod.header?.toLowerCase().includes(term);
      const matchedLinks = mod.links.filter((l) => (l.i18nKey || l.name || "").toLowerCase().includes(term));
      if (matchesHeader) return mod;
      if (matchedLinks.length > 0) return { ...mod, links: matchedLinks };
      return null;
    })
    .filter(Boolean);

  const totalFilteredServices = filteredModules.reduce((sum, m) => sum + m.links.length, 0);

  return (
    <div className="citizen-all-services-page">
      {/* Top Header Card */}
      <div className="services-header-card">
        <div className="header-top-row">
          <div className="header-left">
            <BackButton />
            <div className="header-title-wrap">
              <h1 className="page-main-title">{t("CITIZEN_ALL_SERVICES_TITLE", "All Citizen Services")}</h1>
              <p className="page-sub-title">
                {t(
                  "CITIZEN_ALL_SERVICES_SUBTITLE",
                  "Browse, apply and pay for municipal services, licenses, permits and certificates online."
                )}
              </p>
            </div>
          </div>

          <div className="header-search-wrap">
            <div className="search-input-group">
              <svg className="search-svg-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
              </svg>
              <input
                type="text"
                value={searchTerm}
                onChange={(e) => setSearchTerm(e.target.value)}
                placeholder={t("SEARCH_SERVICES_PLACEHOLDER", "Search by service name...")}
                className="search-input-field"
              />
              {searchTerm && (
                <button
                  type="button"
                  onClick={() => setSearchTerm("")}
                  className="search-clear-button"
                  title={t("CLEAR", "Clear")}
                >
                  ✕
                </button>
              )}
            </div>
          </div>
        </div>

        {/* Category Pills Strip */}
        <div className="category-pills-bar">
          {categories.map((cat) => (
            <button
              key={cat.code}
              type="button"
              className={`cat-pill-btn ${activeCategory === cat.code ? "cat-pill-btn--active" : ""}`}
              onClick={() => setActiveCategory(cat.code)}
            >
              <span>{cat.label}</span>
              <span className="pill-counter">{cat.count}</span>
            </button>
          ))}
        </div>
      </div>

      {/* Results Overview Bar */}
      <div className="services-meta-bar">
        <div className="meta-left">
          <span className="meta-text">
            {t("SHOWING_RESULTS", "Showing")}{" "}
            <strong className="meta-highlight">{totalFilteredServices}</strong> {totalFilteredServices === 1 ? t("SERVICE", "service") : t("SERVICES", "services")}{" "}
            {t("IN", "in")}{" "}
            <strong className="meta-highlight">{filteredModules.length}</strong> {filteredModules.length === 1 ? t("CATEGORY", "category") : t("CATEGORIES", "categories")}
          </span>
          {searchTerm && (
            <span className="meta-filter-tag">
              {t("SEARCH_QUERY", "Search")}: "{searchTerm}"
              <button type="button" onClick={() => setSearchTerm("")} className="tag-remove-btn">✕</button>
            </span>
          )}
          {activeCategory !== "ALL" && (
            <span className="meta-filter-tag">
              {t("CATEGORY", "Category")}: {categories.find((c) => c.code === activeCategory)?.label}
              <button type="button" onClick={() => setActiveCategory("ALL")} className="tag-remove-btn">✕</button>
            </span>
          )}
        </div>
        {(searchTerm || activeCategory !== "ALL") && (
          <button
            type="button"
            onClick={() => {
              setSearchTerm("");
              setActiveCategory("ALL");
            }}
            className="reset-all-filters-btn"
          >
            {t("RESET_ALL_FILTERS", "Reset all filters")}
          </button>
        )}
      </div>

      {/* Services Grid */}
      {filteredModules.length > 0 ? (
        <div className="all-services-cards-grid">
          {filteredModules.map((mod) => (
            <div
              key={mod.code}
              className="module-service-card"
              style={{
                "--mod-color": mod.theme.color,
                "--mod-bg": mod.theme.bg,
                "--mod-border": mod.theme.border,
              }}
            >
              <div className="module-card-header">
                <div
                  className={`module-card-icon module-theme-${mod.code?.toLowerCase() || "default"}`}
                >
                  {iconSelector(mod.code)}
                </div>
                <div className="module-card-meta">
                  <h2 className="module-card-title">{mod.header}</h2>
                  <span className="module-card-count">
                    {mod.links.length} {mod.links.length === 1 ? t("SERVICE", "service") : t("SERVICES", "services")}
                  </span>
                </div>
              </div>

              <div className="module-links-list">
                {mod.links.map((linkItem, i) => {
                  const isExternal =
                    linkItem?.parentModule?.toUpperCase() === "BIRTH" ||
                    linkItem?.parentModule?.toUpperCase() === "DEATH" ||
                    linkItem?.parentModule?.toUpperCase() === "FIRENOC";

                  const linkContent = (
                    <>
                      <div className="link-item-left">
                        <span className={`link-item-dot link-dot-${mod.code?.toLowerCase() || "default"}`} />
                        <span className="link-item-text">{linkItem.i18nKey}</span>
                      </div>
                      <svg className="link-item-chevron" viewBox="0 0 20 20" fill="currentColor">
                        <path fillRule="evenodd" d="M7.293 14.707a1 1 0 010-1.414L10.586 10 7.293 6.707a1 1 0 011.414-1.414l4 4a1 1 0 010 1.414l-4 4a1 1 0 01-1.414 0z" clipRule="evenodd" />
                      </svg>
                    </>
                  );

                  return (
                    <div key={linkItem?.id || i} className="module-link-row">
                      {isExternal ? (
                        <a href={linkItem.link} className="module-service-link">
                          {linkContent}
                        </a>
                      ) : (
                        <Link to={{ pathname: linkItem.link, state: linkItem.state }} className="module-service-link">
                          {linkContent}
                        </Link>
                      )}
                    </div>
                  );
                })}
              </div>

              {mod.isInfo && (
                <div className="module-card-info">
                  <CitizenInfoLabel
                    className="citizen-info-label-flush"
                    info={t("CS_FILE_APPLICATION_INFO_LABEL")}
                    text={t(`BPA_CITIZEN_HOME_STAKEHOLDER_INCLUDES_INFO_LABEL`)}
                  />
                </div>
              )}
            </div>
          ))}
        </div>
      ) : (
        <div className="services-empty-view">
          <div className="empty-icon-circle">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" className="empty-icon-svg">
              <path strokeLinecap="round" strokeLinejoin="round" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
            </svg>
          </div>
          <h3 className="empty-title">{t("NO_SERVICES_FOUND", "No matching services found")}</h3>
          <p className="empty-desc">
            {t("NO_SERVICES_FOUND_DESC", "We couldn't find any services matching your criteria. Try searching with different keywords or clear the filters.")}
          </p>
          <button
            type="button"
            onClick={() => {
              setSearchTerm("");
              setActiveCategory("ALL");
            }}
            className="empty-reset-btn"
          >
            {t("VIEW_ALL_SERVICES", "View All Services")}
          </button>
        </div>
      )}
    </div>
  );
};


const EmployeeHome = ({ modules }) => {
  const { t } = useTranslation();
  if (window.Digit.SessionStorage.get("PT_CREATE_EMP_TRADE_NEW_FORM")) window.Digit.SessionStorage.set("PT_CREATE_EMP_TRADE_NEW_FORM", {});

  return (
    <div className="employee-app-container">
      <EmployeeDashboard modules={modules} />
    </div>
  );
};

export const AppHome = ({ userType, modules, getCitizenMenu, fetchedCitizen, isLoading }) => {
  if (userType === "citizen") {
    return <CitizenHome modules={modules} getCitizenMenu={getCitizenMenu} fetchedCitizen={fetchedCitizen} isLoading={isLoading} />;
  }
  return <EmployeeHome modules={modules} />;
};
