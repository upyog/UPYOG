import React, { useEffect, useState } from "react";
import {
  StandaloneSearchBar,
  Loader,
  CardBasedOptions,
  ComplaintIcon,
  PTIcon,
  CaseIcon,
  DropIcon,
  HomeIcon,
  Calender,
  DocumentIcon,
  HelpIcon,
  WhatsNewCard,
  OBPSIcon,
  WSICon,
} from "@nudmcdgnpm/digit-ui-react-components";
import { useTranslation } from "react-i18next";
import { useLocation } from "react-router-dom";
import { CitizenSideBar } from "../../../components/TopBarSideBar/SideBar/CitizenSideBar";
import StaticCitizenSideBar from "../../../components/TopBarSideBar/SideBar/StaticCitizenSideBar";
// import ChatBot from "./ChatBot";
import UpyogBot from "./UpyogBot";
import HeaderBoxSection from "../../../components/HeaderBoxSection";
import UserActionLayout from "../../../components/UserActionLayout";
import DueRenewalsModal, { resolveBusinessServiceLabel } from "../../../components/DueRenewalsModal";

const Home = ({ layout, linkData }) => {
  const { t } = useTranslation();
  const location = useLocation();
  const navigate = Digit.Hooks.useCustomNavigate();
  const tenantId = Digit.ULBService.getCitizenCurrentTenant(true);
  const [user, setUser] = useState(Digit.UserService.getUser() || null);
  const [UIType, setUIType] = useState({});
  const [searchTerm, setSearchTerm] = useState("");
  const [isDueRenewalsModalOpen, setIsDueRenewalsModalOpen] = useState(false);
  const DEFAULT_REDIRECT_URL = "/upyog-ui/citizen";
  const { data: { stateInfo, uiHomePage } = {}, isLoading } = Digit.Hooks.useStore.getInitData();
  let isMobile = window.Digit.Utils.browser.isMobile();
  if (window.Digit.SessionStorage.get("TL_CREATE_TRADE")) window.Digit.SessionStorage.set("TL_CREATE_TRADE", {});

  const quickServiceCards = returnConstants(t, "quickServiceCards", navigate);

  const SERVICE_THEMES = ["indigo", "amber", "cyan", "violet"];
  const allSearchableServiceCards = React.useMemo(() => {
    if (!linkData || typeof linkData !== "object") return [];
    const quickByUrl = {};
    (quickServiceCards || []).forEach((c) => {
      if (c?.badgeCode) quickByUrl[c.badgeCode.toUpperCase()] = c;
    });

    const cards = [];
    Object.keys(linkData).forEach((key) => {
      const items = linkData[key];
      const first = items?.[0];
      if (!first) return;
      if (first.sidebar !== "digit-ui-links" && first.sidebar !== "upyog-ui-links") return;

      const rawUrl = (first.sidebarURL || first.link || "").replace("/digit-ui/", "/upyog-ui/");
      const transformedKey = Digit.Utils.locale.getTransformedLocale(key);
      const label = getLabel(t, `ACTION_TEST_${transformedKey}`, key.replace(/_/g, " "));
      const shortCode = key
        .replace(/[^a-zA-Z0-9]/g, "")
        .slice(0, 4)
        .toUpperCase();
      const matchedQuick = quickByUrl[shortCode];

      const subLinkLabels = (items || [])
        .map((it) => {
          const translated = it?.i18nKey ? t(it.i18nKey) : "";
          return [it?.name, it?.i18nKey, translated].filter(Boolean).join(" ");
        })
        .join(" ");

      cards.push({
        title: matchedQuick?.title || shortCode,
        badgeCode: matchedQuick?.badgeCode || shortCode,
        theme: matchedQuick?.theme || SERVICE_THEMES[cards.length % SERVICE_THEMES.length],
        subtitle: label,
        text: matchedQuick?.text || getLabel(t, "CITIZEN_SERVICE_EXPLORE_DESC", "Apply, track & pay online"),
        ctaLabel: getLabel(t, "CITIZEN_OPEN_SERVICE", "Open Service"),
        icon: matchedQuick?.icon || shortCode,
        svgIcon: matchedQuick?.svgIcon || (
          <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <rect x="3" y="3" width="7" height="7" rx="1.5" />
            <rect x="14" y="3" width="7" height="7" rx="1.5" />
            <rect x="3" y="14" width="7" height="7" rx="1.5" />
            <rect x="14" y="14" width="7" height="7" rx="1.5" />
          </svg>
        ),
        searchText: `${label} ${key} ${shortCode} ${rawUrl} ${subLinkLabels}`.toLowerCase(),
        onClick: () => {
          if (!rawUrl) return;
          if (rawUrl.includes("/upyog-ui/")) {
            navigate(rawUrl);
          } else {
            window.location.href = rawUrl;
          }
        },
      });
    });

    return cards.sort((a, b) => String(a.subtitle || "").localeCompare(String(b.subtitle || ""), undefined, { sensitivity: "base" }));
  }, [linkData, t]);

  const trimmedSearch = searchTerm.trim().toLowerCase();
  const filteredServiceCards = trimmedSearch
    ? allSearchableServiceCards.filter((card) => card.searchText.includes(trimmedSearch))
    : quickServiceCards;
  const conditionsToDisableNotificationCountTrigger = () => {
    if (Digit.UserService?.getUser()?.info?.type === "EMPLOYEE") return false;
    if (!Digit.UserService?.getUser()?.access_token) return false;
    return true;
  };

  const { data: aggregateData, isLoading: isAggregateLoading } = Digit.Hooks.useCitizenAggregate({
    tenantId,
    config: {
      enabled: conditionsToDisableNotificationCountTrigger(),
    },
  });

  const { data: EventsData, isLoading: EventsDataLoading } = Digit.Hooks.useEvents({
    tenantId,
    variant: "notifications",
    config: {
      enabled: conditionsToDisableNotificationCountTrigger(),
    },
  });

  /* Added below condition inside useEffect because
      When the Home component renders, if !tenantId is true,
      it immediately calls navigate(), which tries to update the BrowserRouter's state 
      while the Home component is still in the middle of rendering.
   */
  useEffect(() => {
    if (
      location.pathname.includes("/citizen/login") ||
      location.pathname.includes("/citizen/register")
    ) {
      return;
    }

    const currentUser = Digit.UserService.getUser();
    const currentLanguage = Digit.StoreData.getCurrentLanguage();

    if (!tenantId || !currentUser?.access_token || !currentLanguage) {
      navigate("/upyog-ui/citizen/login", { replace: true, state: { from: location.pathname + location.search } });
      return;
    }
  }, [tenantId, location.pathname, location.search, navigate]);

  const appBannerWebObj = uiHomePage?.appBannerDesktop;
  const appBannerMobObj = uiHomePage?.appBannerMobile;
  const citizenServicesObj = uiHomePage?.citizenServicesCard;
  const infoAndUpdatesObj = uiHomePage?.informationAndUpdatesCard;
  const whatsAppBannerWebObj = uiHomePage?.whatsAppBannerDesktop;
  const whatsAppBannerMobObj = uiHomePage?.whatsAppBannerMobile;
  const whatsNewSectionObj = uiHomePage?.whatsNewSection;

  const handleClickOnWhatsAppBanner = (obj) => {
    window.open(obj?.navigationUrl);
  };

  /* set citizen details to enable backward compatiable */
  const setCitizenDetail = (userObject, token, tenantId) => {
    let locale = JSON.parse(sessionStorage.getItem("Digit.initData"))?.value?.selectedLanguage;
    localStorage.setItem("Citizen.tenant-id", tenantId);
    localStorage.setItem("tenant-id", tenantId);
    localStorage.setItem("citizen.userRequestObject", JSON.stringify(userObject));
    localStorage.setItem("locale", locale);
    localStorage.setItem("Citizen.locale", locale);
    localStorage.setItem("token", token);
    localStorage.setItem("Citizen.token", token);
    localStorage.setItem("user-info", JSON.stringify(userObject));
    localStorage.setItem("Citizen.user-info", JSON.stringify(userObject));
  };

  useEffect(() => {
    const init = async () => {
      if (window.location.href.includes("code")) {
        let code = window.location.href.split("=")[1].split("&")[0];

        let TokenReq = {
          dlReqRef: localStorage.getItem("code_verfier_register"),
          code: code,
          module: "SSO",
        };

        const { ResponseInfo, UserRequest: info, ...tokens } = await Digit.DigiLockerService.token({ TokenReq });

        setUser({ info, ...tokens });
        setCitizenDetail(info, tokens?.access_token, info?.tenantId);
      }
    };

    init();
  }, []);

  useEffect(() => {
    if (!user) {
      return;
    }
    Digit.SessionStorage.set("citizen.userRequestObject", user);
    Digit.UserService.setUser(user);
    setCitizenDetail(user?.info, user?.access_token, "pg");
    const redirectPath = location.state?.from || DEFAULT_REDIRECT_URL;
    if (!Digit.ULBService.getCitizenCurrentTenant(true)) {
      navigate("/upyog-ui/citizen/login", {
        replace: true,
        state: {
          redirectBackTo: redirectPath,
        },
      });
    } else {
      navigate(redirectPath, { replace: true });
    }
  }, [user]);

  sessionStorage.removeItem("type");
  sessionStorage.removeItem("pincode");
  sessionStorage.removeItem("tenantId");
  sessionStorage.removeItem("localityCode");
  sessionStorage.removeItem("landmark");
  sessionStorage.removeItem("propertyid");

  useEffect(() => {
    const DashboardLayout = {
      case1: {
        bannerView: true,
        welcomeView: false,
        quickServices: false,
        userActions: true,
        summary: false,
      },
      case2: {
        bannerView: false,
        welcomeView: true,
        quickServices: true,
        userActions: true,
        summary: true,
      },
      case3: {
        bannerView: false,
        welcomeView: true,
        quickServices: true,
        userActions: true,
        summary: true,
      },
    };
    setUIType(DashboardLayout.case2);
  }, []);

  const responses = aggregateData?.responses || {};
  const dueRenewalsRaw = responses?.["due-renewals"]?.data?.bills || responses?.["due-renewals"]?.data || [];
  const dueRenewals = Array.isArray(dueRenewalsRaw)
    ? dueRenewalsRaw.filter((b) => Number(b?.totalAmount ?? b?.amount ?? 0) > 0)
    : [];

  const actionHandlers = {
    onOpenDueRenewals: () => setIsDueRenewalsModalOpen(true),
  };

  const userActionCards = buildUserActionCards(aggregateData, t, navigate, tenantId, actionHandlers, EventsData);
  const taskSummaryCards = buildTaskSummaryCards(aggregateData, t, navigate, actionHandlers, EventsData);
  const hasAnyData = userActionCards.length > 0;
  const userName = user?.info?.name || user?.name || "Citizen";

  return isLoading ? (
    <Loader />
  ) : (
    <div className="HomePageContainer">
      <div className="home-bg-watermark" aria-hidden="true">
        <div className="home-bg-watermark__city" />
        <img
          src="/upyog-ui/images/Logo.png"
          alt=""
          className="home-bg-watermark__logo"
        />
        <svg className="home-bg-watermark__crest" viewBox="0 0 400 400" fill="none" xmlns="http://www.w3.org/2000/svg">
          <circle cx="200" cy="200" r="180" stroke="currentColor" strokeWidth="1.5" strokeDasharray="6 6" />
          <circle cx="200" cy="200" r="140" stroke="currentColor" strokeWidth="1.2" />
          <circle cx="200" cy="200" r="100" stroke="currentColor" strokeWidth="1" strokeDasharray="4 8" />
          <circle cx="200" cy="200" r="60" stroke="currentColor" strokeWidth="1.5" />
        </svg>
      </div>
      {/* <div className="SideBarStatic">
        <StaticCitizenSideBar />
      </div> */}
      <div className="HomePageWrapper">
        {UIType?.bannerView && (
          <div className="BannerWithSearch">
            <div className="BannerBoard">
              <h1>UPYOG</h1>
              <p className="BannerSubheader">
                <span>U</span>rban <span>P</span>latform for deliver<span>Y</span> <br />
                of <span>O</span>nline <span>G</span>overnance
              </p>
              <div className="hero-stats">
                <article className="hero-stats__item">
                  <span className="hero-stats__icon">
                    <img src="/upyog-ui/images/bannerIcon1.svg" alt="banner Icon" />
                  </span>

                  <div className="hero-stats__content">
                    <h3 className="hero-stats__count">12</h3>
                    <p className="hero-stats__label">Total Applications</p>
                  </div>
                </article>
                <br />
                <article className="hero-stats__item pending-requests">
                  <span className="hero-stats__icon">
                    <img src="/upyog-ui/images/bannerIcon2.svg" alt="banner Icon" />
                  </span>

                  <div className="hero-stats__content">
                    <h3 className="hero-stats__count">05</h3>
                    <p className="hero-stats__label">Pending Requests</p>
                  </div>
                </article>
                <br />
                <article className="hero-stats__item services">
                  <span className="hero-stats__icon hero-stats__icon--red">
                    <img src="/upyog-ui/images/bannerIcon3.svg" alt="banner Icon" />
                  </span>

                  <div className="hero-stats__content">
                    <h3 className="hero-stats__count">28</h3>
                    <p className="hero-stats__label">Our Services</p>
                  </div>
                </article>
              </div>
            </div>
            <div className="ServicesSection">
              <CardBasedOptions {...returnConstants(t, "allCitizenServicesProps", citizenServicesObj, navigate)} />

              <CardBasedOptions {...returnConstants(t, "allInfoAndUpdatesProps", infoAndUpdatesObj, navigate)} />
            </div>
          </div>
        )}



        {UIType?.summary && (
          <div className="home-summary-section">
            <HeaderBoxSection cards={taskSummaryCards} columns={4} />
          </div>
        )}
        {UIType?.welcomeView && (
          <div className="welcomeBanner">
            {/* <span className="welcomeBanner__badge">
              {getLabel(t, "CITIZEN_DIGITAL_PORTAL", "UPYOG Citizen Digital Portal")}
            </span> */}
            <p>{getLabel(t, "CITIZEN_WELCOME_BACK", "Welcome back")}, {userName}</p>
            <h1>{getLabel(t, "CITIZEN_HERO_HEADING", "What are you working on today?")}</h1>
            <div className="welcomeBanner__searchBox">
              <img src="/upyog-ui/images/search.svg" alt="search icon" />
              <input
                type="text"
                placeholder={getLabel(t, "SEARCH_SERVICES_PLACEHOLDER", "Search by service name...")}
                value={searchTerm}
                onChange={(e) => setSearchTerm(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === "Escape") {
                    setSearchTerm("");
                  } else if (e.key === "Enter" && trimmedSearch) {
                    document.querySelector(".home-services-actions-section")?.scrollIntoView({ behavior: "smooth", block: "start" });
                  }
                }}
              />
              {searchTerm ? (
                <button
                  type="button"
                  onClick={() => setSearchTerm("")}
                >
                  {getLabel(t, "CLEAR", "Clear")}
                </button>
              ) : (
                <button
                  type="button"
                  onClick={() => {
                    document.querySelector(".home-services-actions-section")?.scrollIntoView({ behavior: "smooth", block: "start" });
                  }}
                >
                  {getLabel(t, "ES_COMMON_SEARCH", "Search")}
                </button>
              )}
            </div>

          </div>
        )}
        <div className="home-services-actions-section">
          {UIType?.quickServices && (
            trimmedSearch && filteredServiceCards.length === 0 ? (
              <div className="headerBoxSection">
                <div className="sectionTitle">
                  <h3>{`${getLabel(t, "CITIZEN_SEARCH_RESULTS", "Matching Services")} (0)`}</h3>
                  <button type="button" onClick={() => setSearchTerm("")}>
                    {getLabel(t, "CLEAR", "Clear")}
                  </button>
                </div>
                <p style={{ padding: "16px 4px", color: "#64748b", fontSize: "14px", margin: 0 }}>
                  {getLabel(t, "CITIZEN_NO_MATCHING_SERVICES", "No matching services found. Try a different keyword.")}
                </p>
              </div>
            ) : (
              <HeaderBoxSection
                title={
                  trimmedSearch
                    ? `${getLabel(t, "CITIZEN_SEARCH_RESULTS", "Matching Services")} (${filteredServiceCards.length})`
                    : getLabel(t, "CITIZEN_QUICK_SERVICES", "Quick Services")
                }
                actionLabel={trimmedSearch ? getLabel(t, "CLEAR", "Clear") : undefined}
                onActionClick={trimmedSearch ? () => setSearchTerm("") : undefined}
                cards={filteredServiceCards}
                variant="service"
                columns={4}
              />
            )
          )}
          {UIType?.userActions && (
            isAggregateLoading ? (
              <div className="home-loader-container"><Loader /></div>
            ) : (
              <UserActionLayout cards={userActionCards} showEmpty={!hasAnyData} />
            )
          )}
        </div>



        {false && (whatsAppBannerMobObj || whatsAppBannerWebObj) && (
          <div className="WhatsAppBanner">
            {isMobile ? (
              <img
                src={"https://nugp-assets.s3.ap-south-1.amazonaws.com/nugp+asset/Banner+UPYOG+%281920x500%29B+%282%29.jpg"}
                onClick={() => handleClickOnWhatsAppBanner(whatsAppBannerMobObj)}
                className="w-full"
              />
            ) : (
              <img
                src={"https://nugp-assets.s3.ap-south-1.amazonaws.com/nugp+asset/Banner+UPYOG+%281920x500%29B+%282%29.jpg"}
                onClick={() => handleClickOnWhatsAppBanner(whatsAppBannerWebObj)}
                className="w-full"
              />
            )}
          </div>
        )}

        {false && conditionsToDisableNotificationCountTrigger() ? (
          EventsDataLoading ? (
            <Loader />
          ) : EventsData?.length > 0 ? (
            <div className="WhatsNewSection">
              <div className="headSection">
                <h2>{t(whatsNewSectionObj?.headerLabel)}</h2>
                <p onClick={() => navigate(whatsNewSectionObj?.sideOption?.navigationUrl)}>{t(whatsNewSectionObj?.sideOption?.name)}</p>
              </div>
              <WhatsNewCard {...EventsData?.[0]} />
            </div>
          ) : null
        ) : null}
        {/* <ChatBot /> text bot commented as we are using new speech bot*/}
        <UpyogBot />

        <DueRenewalsModal
          isOpen={isDueRenewalsModalOpen}
          onClose={() => setIsDueRenewalsModalOpen(false)}
          bills={dueRenewals}
          tenantId={tenantId}
          navigate={navigate}
        />
      </div>
    </div>
  );
};

const getLabel = (t, key, fallback) => {
  if (!key) return fallback;
  const translated = t(key);
  if (!translated || translated === key) {
    return fallback;
  }
  return translated;
};

const getModuleIcon = (service = "") => {
  const s = (service || "").toLowerCase();
  if (s.includes("chb")) return "🏛️";
  if (s.includes("pt") || s.includes("property")) return "🏠";
  if (s.includes("adv")) return "📣";
  if (s.includes("pet") || s.includes("ptr")) return "🐾";
  if (s.includes("bpa") || s.includes("obps")) return "🏗️";
  if (s.includes("ws") || s.includes("water") || s.includes("sw")) return "💧";
  if (s.includes("fsm")) return "🚛";
  if (s.includes("tl") || s.includes("trade")) return "📜";
  if (s.includes("fire")) return "🚒";
  if (s.includes("gc") || s.includes("garbage")) return "🗑️";
  if (s.includes("challan")) return "🧾";
  if (s.includes("est")) return "🏢";
  if (s.includes("ndc")) return "📄";
  return "📋";
};

const formatNotifOneLiner = (text = "", fallback = "") => {
  const cleaned = String(text || fallback || "")
    .replace(/\s+/g, " ")
    .trim();
  if (!cleaned) return "";
  return cleaned.length > 78 ? `${cleaned.slice(0, 75)}...` : cleaned;
};

const getNotificationTypeMeta = (notif = {}, t) => {
  const rawType = (
    notif?.type ||
    notif?.category ||
    notif?.eventType ||
    notif?.businessService ||
    notif?.source ||
    ""
  )
    .toString()
    .toUpperCase();

  if (rawType.includes("EVENT")) {
    return {
      status: getLabel(t, "CITIZEN_NOTIF_TYPE_EVENT", "Event"),
      statusVariant: "primary",
      icon: "📅",
      defaultLine: getLabel(t, "CITIZEN_NOTIF_EVENT_LINE", "Upcoming municipal event • Tap to view schedule & details"),
    };
  }
  if (rawType.includes("BILL") || rawType.includes("PAY") || rawType.includes("DUE") || rawType.includes("REMINDER")) {
    return {
      status: getLabel(t, "CITIZEN_NOTIF_TYPE_REMINDER", "Reminder"),
      statusVariant: "warning",
      icon: "💳",
      defaultLine: getLabel(t, "CITIZEN_NOTIF_REMINDER_LINE", "Payment due reminder • Complete payment before due date"),
    };
  }
  if (rawType.includes("BROADCAST") || rawType.includes("NOTICE") || rawType.includes("ANNOUNCEMENT")) {
    return {
      status: getLabel(t, "CITIZEN_NOTIF_TYPE_NOTICE", "Notice"),
      statusVariant: "neutral",
      icon: "📢",
      defaultLine: getLabel(t, "CITIZEN_NOTIF_NOTICE_LINE", "Public municipal advisory and citizen notice"),
    };
  }
  if (rawType.includes("APPROV") || rawType.includes("SUCCESS") || rawType.includes("PAID")) {
    return {
      status: getLabel(t, "CITIZEN_NOTIF_TYPE_APPROVED", "Approved"),
      statusVariant: "success",
      icon: "✅",
      defaultLine: getLabel(t, "CITIZEN_NOTIF_APPROVED_LINE", "Your application request has been processed"),
    };
  }
  if (rawType.includes("SYSTEM") || rawType.includes("UPDATE") || rawType.includes("STATUS")) {
    return {
      status: getLabel(t, "CITIZEN_NOTIF_TYPE_UPDATE", "Update"),
      statusVariant: "info",
      icon: "🔔",
      defaultLine: getLabel(t, "CITIZEN_NOTIF_UPDATE_LINE", "Application status & service update available"),
    };
  }
  return {
    status: getLabel(t, "CITIZEN_NOTIF_TYPE_ALERT", "Alert"),
    statusVariant: "info",
    icon: "🔔",
    defaultLine: getLabel(t, "CITIZEN_NOTIF_DEFAULT_LINE", "Recent update on your citizen services account"),
  };
};

const getTransformedLocale = (label) => {
  if (typeof label === "number") return label;
  label = label?.trim();
  return label && label.toUpperCase().replace(/[.:-\s/]/g, "_");
};

const inferNotificationHeading = (notif = {}, matchedEvent = {}, t) => {
  const src = { ...matchedEvent, ...notif };
  const rawHeader =
    src?.header ||
    (src?.eventType === "SYSTEMGENERATED" && src?.name ? getTransformedLocale(src.name) : src?.name) ||
    src?.title ||
    src?.eventCategory ||
    src?.businessService ||
    "";

  if (rawHeader) {
    const transformed = getTransformedLocale(rawHeader);
    const directTranslation = t(rawHeader);
    if (directTranslation && directTranslation !== rawHeader) return directTranslation;
    if (transformed) {
      const transformedTranslation = t(transformed);
      if (transformedTranslation && transformedTranslation !== transformed) return transformedTranslation;
    }
    return rawHeader;
  }

  const desc = (src?.description || src?.eventNotificationText || src?.message || src?.text || "").toLowerCase();
  if (desc.includes("property") || desc.includes("pt-") || desc.includes("assessment")) return t("ACTION_TEST_PROPERTY_TAX", "Property Tax");
  if (desc.includes("trade") || desc.includes("tl-") || desc.includes("license")) return t("ACTION_TEST_TRADE_LICENSE", "Trade License");
  if (desc.includes("water") || desc.includes("ws/") || desc.includes("sewerage") || desc.includes("sw/")) return t("ACTION_TEST_WATER_AND_SEWERAGE", "Water & Sewerage");
  if (desc.includes("challan") || desc.includes("pg-ch")) return t("UC_COMMON_HEADER_SEARCH", "mCollect Challan");
  if (desc.includes("hall") || desc.includes("chb")) return t("CHB_COMMUNITY_HALL_BOOKING", "Community Hall Booking");
  if (desc.includes("pet") || desc.includes("ptr")) return t("PTR_PET_REGISTRATION", "Pet Registration");
  if (desc.includes("complaint") || desc.includes("grievance") || desc.includes("pgr")) return t("ES_PGR_HEADER_COMPLAINT", "Public Grievance");
  if (desc.includes("bpa") || desc.includes("building") || desc.includes("permit")) return t("ACTION_TEST_OBPS", "Building Plan Approval");

  return t("Notice");
};

const buildNotificationItems = (aggregateData, eventsData = [], t, navigate, tenantId, handlers = {}) => {
  const responses = aggregateData?.responses || {};
  const notifsRaw = responses?.["notifications"]?.data?.notifications || responses?.["notifications"]?.data || [];
  const apiNotifs = Array.isArray(notifsRaw) ? notifsRaw : [];
  const liveEvents = Array.isArray(eventsData) ? eventsData : [];

  const dueRenewalsRaw = responses?.["due-renewals"]?.data?.bills || responses?.["due-renewals"]?.data || [];
  const dueRenewals = Array.isArray(dueRenewalsRaw)
    ? dueRenewalsRaw.filter((b) => Number(b?.totalAmount ?? b?.amount ?? 0) > 0)
    : [];

  const recentAppsRaw = responses?.["recent-applications"]?.data?.applications || responses?.["recent-applications"]?.data || [];
  const recentApps = Array.isArray(recentAppsRaw) ? recentAppsRaw : [];

  // Prefer liveEvents (from useEvents({ variant: "notifications" })) so headings match /citizen/engagement/notifications
  const sourceList = liveEvents.length > 0 ? liveEvents : apiNotifs;

  if (sourceList.length > 0) {
    return sourceList.slice(0, 4).map((notif) => {
      const matchedEvent =
        liveEvents.find(
          (ev) =>
            (ev?.id && notif?.id && ev.id === notif.id) ||
            (ev?.uuid && notif?.uuid && ev.uuid === notif.uuid) ||
            (ev?.description && (notif?.description || notif?.message) && ev.description === (notif.description || notif.message))
        ) || {};
      const mergedNotif = { ...matchedEvent, ...notif };
      const typeMeta = getNotificationTypeMeta(mergedNotif, t);
      const title = inferNotificationHeading(notif, matchedEvent, t);

      const rawDesc =
        mergedNotif?.description ||
        mergedNotif?.eventNotificationText ||
        mergedNotif?.subTitle ||
        mergedNotif?.message ||
        mergedNotif?.summary ||
        mergedNotif?.text ||
        mergedNotif?.eventDetails?.address ||
        "";
      const translatedDesc = rawDesc ? getLabel(t, rawDesc, rawDesc) : "";
      const ts =
        mergedNotif?.auditDetails?.lastModifiedTime ||
        mergedNotif?.auditDetails?.createdTime ||
        mergedNotif?.createdTime ||
        mergedNotif?.date;
      const dateStr = ts ? new Date(ts).toLocaleDateString("en-IN", { day: "2-digit", month: "short" }) : "";

      const baseOneLiner = formatNotifOneLiner(translatedDesc, typeMeta.defaultLine);
      const subTitle = dateStr && !baseOneLiner.includes(dateStr) ? `${baseOneLiner} • ${dateStr}` : baseOneLiner;

      return {
        title,
        subTitle,
        status: typeMeta.status,
        statusVariant: typeMeta.statusVariant,
        icon: mergedNotif?.businessService ? getModuleIcon(mergedNotif.businessService) : getModuleIcon(title) !== "📋" ? getModuleIcon(title) : typeMeta.icon,
        onClick: () => {
          if (mergedNotif?.eventType === "EVENTSONGROUND" && mergedNotif?.id) {
            navigate(`/upyog-ui/citizen/engagement/events/details/${mergedNotif.id}`);
          } else if (mergedNotif?.redirectUrl) {
            navigate(mergedNotif.redirectUrl.replace("/digit-ui/", "/upyog-ui/"));
          } else if (mergedNotif?.actions?.[0]?.actionUrl) {
            navigate(mergedNotif.actions[0].actionUrl.replace("/digit-ui/", "/upyog-ui/"));
          } else {
            navigate("/upyog-ui/citizen/engagement/notifications");
          }
        },
      };
    });
  }

  const fallbackItems = [];

  if (dueRenewals.length > 0) {
    const topBill = dueRenewals[0];
    const svcLabel = topBill?.businessService
      ? getLabel(t, topBill.businessService.toUpperCase(), topBill.businessService)
      : getLabel(t, "BILL_PAYMENT", "Bill Payment");
    const amt = topBill?.totalAmount !== undefined ? `₹${topBill.totalAmount}` : "";
    fallbackItems.push({
      title: `${svcLabel} ${getLabel(t, "PAYMENT_REMINDER", "Payment Reminder")}`,
      subTitle: formatNotifOneLiner(
        `${amt ? `Pending bill of ${amt}` : "Pending utility bill"} for ${topBill?.consumerCode || svcLabel} • Tap to pay online`
      ),
      status: getLabel(t, "CITIZEN_NOTIF_TYPE_REMINDER", "Reminder"),
      statusVariant: "warning",
      icon: getModuleIcon(topBill?.businessService || "pt"),
      onClick: () => {
        if (handlers?.onOpenDueRenewals) handlers.onOpenDueRenewals();
        else navigate("/upyog-ui/citizen/engagement/notifications");
      },
    });
  }

  if (recentApps.length > 0) {
    const topApp = recentApps[0];
    const appSvc = topApp?.serviceName
      ? getLabel(t, topApp.serviceName, topApp.serviceName)
      : topApp?.businessService
        ? getLabel(t, topApp.businessService, topApp.businessService)
        : getLabel(t, "APPLICATION", "Application");
    const appNo = topApp?.applicationNumber || topApp?.consumerCode || topApp?.id || "";
    const appStatus = topApp?.status ? getLabel(t, topApp.status, topApp.status) : getLabel(t, "SUBMITTED", "Submitted");
    fallbackItems.push({
      title: `${appSvc} ${getLabel(t, "STATUS_UPDATE", "Status Update")}`,
      subTitle: formatNotifOneLiner(`Application ${appNo} is currently ${appStatus} • Track progress`),
      status: getLabel(t, "CITIZEN_NOTIF_TYPE_UPDATE", "Update"),
      statusVariant: "info",
      icon: getModuleIcon(topApp?.businessService || topApp?.serviceName || "pt"),
      onClick: () => {
        if (topApp?.redirectUrl) navigate(topApp.redirectUrl.replace("/digit-ui/", "/upyog-ui/"));
        else navigate("/upyog-ui/citizen/engagement/notifications");
      },
    });
  }

  fallbackItems.push(
    {
      title: getLabel(t, "CITIZEN_NOTIF_PT_REBATE_TITLE", "Property Tax Rebate Window"),
      subTitle: getLabel(
        t,
        "CITIZEN_NOTIF_PT_REBATE_DESC",
        "Pay your annual property tax early online to avail rebate benefits"
      ),
      status: getLabel(t, "CITIZEN_NOTIF_TYPE_NOTICE", "Notice"),
      statusVariant: "primary",
      icon: "🏠",
      onClick: () => navigate("/upyog-ui/citizen/engagement/notifications"),
    },
    {
      title: getLabel(t, "CITIZEN_NOTIF_SERVICE_PORTAL_TITLE", "Citizen Digital Services Update"),
      subTitle: getLabel(
        t,
        "CITIZEN_NOTIF_SERVICE_PORTAL_DESC",
        "Track applications, download receipts & receive instant SMS alerts"
      ),
      status: getLabel(t, "CITIZEN_NOTIF_TYPE_ALERT", "Alert"),
      statusVariant: "neutral",
      icon: "🔔",
      onClick: () => navigate("/upyog-ui/citizen/engagement/notifications"),
    }
  );

  return fallbackItems.slice(0, 3);
};

const buildBillRedirectUrl = (bill, fallbackTenantId) => {
  const resolvedTenant = bill?.tenantId || fallbackTenantId || Digit?.ULBService?.getCitizenCurrentTenant(true);
  if (bill?.redirectUrl) {
    const baseUrl = bill.redirectUrl.replace("/digit-ui/", "/upyog-ui/");
    if (!resolvedTenant || /[?&]tenantId=/.test(baseUrl)) {
      return baseUrl;
    }
    const separator = baseUrl.includes("?") ? "&" : "?";
    return `${baseUrl}${separator}tenantId=${encodeURIComponent(resolvedTenant)}`;
  }
  if (bill?.consumerCode && bill?.businessService) {
    return `/upyog-ui/citizen/payment/pay?consumerCode=${bill.consumerCode}&tenantId=${resolvedTenant}&businessService=${bill.businessService}`;
  }
  return "/upyog-ui/citizen";
};

const buildUserActionCards = (aggregateData, t, navigate, tenantId, handlers = {}, eventsData = []) => {
  const responses = aggregateData?.responses || {};

  const dueRenewalsRaw = responses?.["due-renewals"]?.data?.bills || responses?.["due-renewals"]?.data || [];
  const dueRenewals = Array.isArray(dueRenewalsRaw)
    ? dueRenewalsRaw.filter((b) => Number(b?.totalAmount ?? b?.amount ?? 0) > 0)
    : [];

  const recentAppsRaw = responses?.["recent-applications"]?.data?.applications || responses?.["recent-applications"]?.data || [];
  const recentApps = Array.isArray(recentAppsRaw) ? recentAppsRaw : [];

  const notifs = buildNotificationItems(aggregateData, eventsData, t, navigate, tenantId, handlers);

  const draftsRaw = responses?.["draft-applications"]?.data?.drafts || responses?.["draft-applications"]?.data || [];
  const drafts = Array.isArray(draftsRaw) ? draftsRaw : [];

  const eventsRaw = responses?.["upcoming-events"]?.data?.events || responses?.["upcoming-events"]?.data || [];
  const events = Array.isArray(eventsRaw) ? eventsRaw : [];

  const cards = [];

  if (dueRenewals.length > 0) {
    cards.push({
      title: getLabel(t, "CITIZEN_DUE_RENEWALS", "Due Renewals"),
      viewAllLabel: getLabel(t, "COMMON_VIEW_ALL", "View All"),
      onViewAll: () => {
        if (handlers?.onOpenDueRenewals) {
          handlers.onOpenDueRenewals();
        } else if (dueRenewals[0]) {
          navigate(buildBillRedirectUrl(dueRenewals[0], tenantId));
        } else {
          navigate("/upyog-ui/citizen");
        }
      },
      footerLabel: getLabel(t, "CITIZEN_VIEW_ALL_BILLS", "View All Due Bills"),
      onFooterClick: () => {
        if (handlers?.onOpenDueRenewals) {
          handlers.onOpenDueRenewals();
        } else if (dueRenewals[0]) {
          navigate(buildBillRedirectUrl(dueRenewals[0], tenantId));
        } else {
          navigate("/upyog-ui/citizen");
        }
      },
      items: dueRenewals.slice(0, 4).map((bill) => {
        const dateStr = bill?.dueDate ? new Date(bill.dueDate).toLocaleDateString("en-IN", { day: "2-digit", month: "short", year: "numeric" }) : "";
        const svcLabel = resolveBusinessServiceLabel(t, bill?.businessService);
        return {
          title: svcLabel,
          subTitle: `${bill?.consumerCode || bill?.billNumber || ""}${dateStr ? ` • Due: ${dateStr}` : ""}`,
          status: bill?.totalAmount !== undefined ? `₹ ${bill.totalAmount}` : getLabel(t, "DUE", "Due"),
          statusVariant: (bill?.totalAmount || 0) > 0 ? "warning" : "success",
          icon: getModuleIcon(bill?.businessService),
          onClick: () => {
            navigate(buildBillRedirectUrl(bill, tenantId));
          },
        };
      }),
    });
  }

  if (recentApps.length > 0) {
    cards.push({
      title: getLabel(t, "CITIZEN_RECENT_APPLICATIONS", "Recent Applications"),
      viewAllLabel: recentApps.length > 3 ? getLabel(t, "COMMON_VIEW_ALL", "View All") : undefined,
      onViewAll: () => navigate("/upyog-ui/citizen"),
      footerLabel: getLabel(t, "CITIZEN_MY_APPLICATIONS", "Go to My Applications"),
      onFooterClick: () => navigate("/upyog-ui/citizen"),
      items: recentApps.slice(0, 4).map((app) => ({
        title: app?.serviceName ? getLabel(t, app.serviceName, app.serviceName) : app?.businessService ? getLabel(t, app.businessService, app.businessService) : app?.title || getLabel(t, "APPLICATION", "Application"),
        subTitle: app?.applicationNumber || app?.consumerCode || app?.id || "",
        status: app?.status ? getLabel(t, app.status, app.status) : app?.state ? getLabel(t, app.state, app.state) : getLabel(t, "SUBMITTED", "Submitted"),
        statusVariant: (app?.status || "").toLowerCase().includes("paid") || (app?.status || "").toLowerCase().includes("approved") ? "success" : (app?.status || "").toLowerCase().includes("reject") ? "warning" : "info",
        icon: getModuleIcon(app?.businessService || app?.serviceName || app?.module),
        onClick: () => {
          if (app?.redirectUrl) navigate(app.redirectUrl.replace("/digit-ui/", "/upyog-ui/"));
        },
      })),
    });
  }

  if (notifs.length > 0) {
    cards.push({
      title: getLabel(t, "CITIZEN_NOTIFICATIONS", "Notifications"),
      viewAllLabel: getLabel(t, "COMMON_VIEW_ALL", "View All"),
      onViewAll: () => navigate("/upyog-ui/citizen/engagement/notifications"),
      footerLabel: getLabel(t, "CITIZEN_ALL_NOTIFICATIONS", "View All Notifications"),
      onFooterClick: () => navigate("/upyog-ui/citizen/engagement/notifications"),
      items: notifs.slice(0, 4),
    });
  }

  if (drafts.length > 0 && cards.length < 3) {
    cards.push({
      title: getLabel(t, "CITIZEN_DRAFT_APPLICATIONS", "Draft Applications"),
      viewAllLabel: drafts.length > 3 ? getLabel(t, "COMMON_VIEW_ALL", "View All") : undefined,
      onViewAll: () => navigate("/upyog-ui/citizen"),
      footerLabel: getLabel(t, "CITIZEN_CONTINUE_DRAFT", "Continue Draft Applications"),
      onFooterClick: () => navigate("/upyog-ui/citizen"),
      items: drafts.slice(0, 4).map((draft) => ({
        title: draft?.serviceName ? getLabel(t, draft.serviceName, draft.serviceName) : draft?.title || getLabel(t, "DRAFT_APPLICATION", "Draft Application"),
        subTitle: draft?.draftId || draft?.consumerCode || draft?.id || "",
        status: getLabel(t, "DRAFT", "Draft"),
        statusVariant: "neutral",
        icon: getModuleIcon(draft?.businessService || draft?.serviceName || draft?.module),
        onClick: () => {
          if (draft?.redirectUrl) navigate(draft.redirectUrl.replace("/digit-ui/", "/upyog-ui/"));
        },
      })),
    });
  }

  if (events.length > 0 && cards.length < 3) {
    cards.push({
      title: getLabel(t, "CITIZEN_UPCOMING_EVENTS", "Upcoming Events"),
      viewAllLabel: events.length > 3 ? getLabel(t, "COMMON_VIEW_ALL", "View All") : undefined,
      onViewAll: () => navigate("/upyog-ui/citizen/engagement/events"),
      footerLabel: getLabel(t, "CITIZEN_VIEW_EVENTS", "View All Upcoming Events"),
      onFooterClick: () => navigate("/upyog-ui/citizen/engagement/events"),
      items: events.slice(0, 3).map((ev) => {
        const evDate = ev?.eventDetails?.fromDate ? new Date(ev.eventDetails.fromDate) : ev?.date ? new Date(ev.date) : null;
        return {
          title: ev?.name || ev?.title || getLabel(t, "EVENT", "Event"),
          subTitle: ev?.eventDetails?.address || ev?.subTitle || ev?.location || "",
          date: evDate ? { day: `${evDate.getDate()}`, month: evDate.toLocaleString("default", { month: "short" }).toUpperCase() } : undefined,
          cta: getLabel(t, "REGISTER", "Register"),
          onClick: () => {
            if (ev?.redirectUrl) navigate(ev.redirectUrl.replace("/digit-ui/", "/upyog-ui/"));
            else navigate("/upyog-ui/citizen/engagement/events");
          },
        };
      }),
    });
  }

  return cards;
};

const buildTaskSummaryCards = (aggregateData, t, navigate, handlers = {}, eventsData = []) => {
  const responses = aggregateData?.responses || {};
  const quickSummary = responses?.["quick-summary"]?.data || {};

  const dueRenewalsRaw = responses?.["due-renewals"]?.data?.bills || responses?.["due-renewals"]?.data || [];
  const dueRenewals = Array.isArray(dueRenewalsRaw)
    ? dueRenewalsRaw.filter((b) => Number(b?.totalAmount ?? b?.amount ?? 0) > 0)
    : [];

  const recentAppsRaw = responses?.["recent-applications"]?.data?.applications || responses?.["recent-applications"]?.data || [];
  const recentApps = Array.isArray(recentAppsRaw) ? recentAppsRaw : [];

  const draftsRaw = responses?.["draft-applications"]?.data?.drafts || responses?.["draft-applications"]?.data || [];
  const drafts = Array.isArray(draftsRaw) ? draftsRaw : [];

  const notifsRaw = responses?.["notifications"]?.data?.notifications || responses?.["notifications"]?.data || [];
  const apiNotifs = Array.isArray(notifsRaw) ? notifsRaw : [];
  const liveEvents = Array.isArray(eventsData) ? eventsData : [];
  const resolvedNotifs = buildNotificationItems(aggregateData, eventsData, t, navigate, undefined, handlers);
  const notifsCount = apiNotifs.length || liveEvents.length || quickSummary?.notifications || resolvedNotifs.length || 0;

  const pendingBillsCount = dueRenewals.filter((b) => (b?.totalAmount || 0) > 0).length;

  return [
    {
      title: getLabel(t, "CITIZEN_PENDING_ACTION", "Pending Action"),
      value: quickSummary?.taskAssigned || 0,
      actionLabel: getLabel(t, "VIEW_PENDING_ACTIONS", "View pending actions"),
      badgeIcon: "📋",
      accent: "indigo",
      onClick: () => navigate("/upyog-ui/citizen"),
    },
    {
      title: getLabel(t, "CITIZEN_PENDING_PAYMENT", "Pending Payment"),
      value: pendingBillsCount || quickSummary?.pendingPayment || 0,
      actionLabel: getLabel(t, "PAY_NOW", "Pay now"),
      badgeIcon: "💳",
      accent: "amber",
      onClick: () => {
        if (handlers?.onOpenDueRenewals) {
          handlers.onOpenDueRenewals();
        } else if (dueRenewals[0]) {
          navigate(buildBillRedirectUrl(dueRenewals[0]));
        } else {
          navigate("/upyog-ui/citizen");
        }
      },
    },
    {
      title: getLabel(t, "CITIZEN_RECENT_APPLICATIONS", "Recent Applications"),
      value: recentApps.length || quickSummary?.totalApplications || 0,
      actionLabel: getLabel(t, "VIEW_APPLICATIONS", "View applications"),
      badgeIcon: "📂",
      accent: "emerald",
      onClick: () => navigate("/upyog-ui/citizen"),
    },
    {
      title: getLabel(t, "ACTION_TEST_VERIFICATION_SEARCH", "Verification Search"),
      value: getLabel(t, "VERIFY_CERTIFICATE", "Verify"),
      actionLabel: getLabel(t, "SEARCH_CERTIFICATE", "Search certificate"),
      badgeIcon: "🔍",
      accent: "rose",
      onClick: () => navigate("/upyog-ui/citizen/verificationsearch-home"),
    },
  ];
};

function returnConstants(t, type, fn, navigate) {
  const nav = navigate || fn;
  switch (type) {
    case "allCitizenServicesProps":
      return {
        header: t(fn?.headerLabel),
        sideOption: {
          name: t(fn?.sideOption?.name),
          onClick: () => nav(fn?.sideOption?.navigationUrl.replace("/digit-ui/", "/upyog-ui/")),
        },
        options: [
          {
            name: t(fn?.props?.[0]?.label),
            Icon: <ComplaintIcon />,
            onClick: () => nav(fn?.props?.[0]?.navigationUrl.replace("/digit-ui/", "/upyog-ui/")),
          },
          {
            name: t(fn?.props?.[1]?.label),
            Icon: <PTIcon className="fill-path-primary-main" />,
            onClick: () => nav(fn?.props?.[1]?.navigationUrl.replace("/digit-ui/", "/upyog-ui/")),
          },
          {
            name: t(fn?.props?.[2]?.label),
            Icon: <CaseIcon className="fill-path-primary-main" />,
            onClick: () => nav(fn?.props?.[2]?.navigationUrl.replace("/digit-ui/", "/upyog-ui/")),
          },
          {
            name: t(fn?.props?.[3]?.label),
            Icon: <WSICon />,
            onClick: () => nav(fn?.props?.[3]?.navigationUrl.replace("/digit-ui/", "/upyog-ui/")),
          },
        ],
        styles: { display: "flex", flexWrap: "wrap", justifyContent: "flex-start", width: "100%", marginRight: "16px" },
      };
    case "allInfoAndUpdatesProps":
      return {
        header: t(fn?.headerLabel),
        sideOption: {
          name: t(fn?.sideOption?.name),
          onClick: () => nav(fn?.sideOption?.navigationUrl.replace("/digit-ui/", "/upyog-ui/")),
        },
        options: [
          {
            name: t(fn?.props?.[0]?.label),
            Icon: <HomeIcon />,
            onClick: () => nav(fn?.props?.[0]?.navigationUrl.replace("/digit-ui/", "/upyog-ui/")),
          },
          {
            name: t(fn?.props?.[1]?.label),
            Icon: <Calender />,
            onClick: () => nav(fn?.props?.[1]?.navigationUrl.replace("/digit-ui/", "/upyog-ui/")),
          },
          {
            name: t(fn?.props?.[2]?.label),
            Icon: <DocumentIcon />,
            onClick: () => nav(fn?.props?.[2]?.navigationUrl.replace("/digit-ui/", "/upyog-ui/")),
          },
          {
            name: t(fn?.props?.[3]?.label),
            Icon: <DocumentIcon />,
            onClick: () => nav(fn?.props?.[3]?.navigationUrl.replace("/digit-ui/", "/upyog-ui/")),
          },
        ],
        styles: { display: "flex", flexWrap: "wrap", justifyContent: "flex-start", width: "100%" },
      };
    case "quickServiceCards":
      return [
        {
          title: getLabel(t, "PT", "PT"),
          badgeCode: "PT",
          theme: "indigo",
          text: getLabel(t, "CITIZEN_QUICK_PT_DESC", "View & manage property tax"),
          subtitle: getLabel(t, "ACTION_TEST_PROPERTY_TAX", "Property ID and Taxation"),
          ctaLabel: getLabel(t, "CITIZEN_OPEN_SERVICE", "Open Service"),
          icon: "PT",
          svgIcon: (
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M3 10.5L12 3l9 7.5" />
              <path d="M5 9.5V19a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V9.5" />
              <path d="M9 20v-6h6v6" />
            </svg>
          ),
          onClick: () => nav("/upyog-ui/citizen/pt-home"),
        },
        {
          title: getLabel(t, "TL", "TL"),
          badgeCode: "TL",
          theme: "amber",
          text: getLabel(t, "CITIZEN_QUICK_TL_DESC", "Apply for trade licence"),
          subtitle: getLabel(t, "ACTION_TEST_TRADE_LICENSE", "Trade License Issuance and Payment"),
          ctaLabel: getLabel(t, "CITIZEN_OPEN_SERVICE", "Open Service"),
          icon: "TL",
          svgIcon: (
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <rect x="3" y="4" width="18" height="16" rx="2" />
              <path d="M7 8h10" />
              <path d="M7 12h6" />
              <circle cx="16.5" cy="14.5" r="2.5" />
            </svg>
          ),
          onClick: () => nav("/upyog-ui/citizen/tl-home"),
        },
        {
          title: getLabel(t, "WS", "WS"),
          badgeCode: "WS",
          theme: "cyan",
          text: getLabel(t, "CITIZEN_QUICK_WS_DESC", "Water & sewerage connections & bills"),
          subtitle: getLabel(t, "ACTION_TEST_WATER_AND_SEWERAGE", "Water and Sewerage Connection Management"),
          ctaLabel: getLabel(t, "CITIZEN_OPEN_SERVICE", "Open Service"),
          icon: "WS",
          svgIcon: (
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M12 2.69l5.66 5.66a8 8 0 1 1-11.31 0z" />
              <path d="M9.5 14a3.5 3.5 0 0 0 5 0" />
            </svg>
          ),
          onClick: () => nav("/upyog-ui/citizen/ws-home"),
        },
        {
          title: "+",
          badgeCode: "28+",
          theme: "violet",
          text: getLabel(t, "CITIZEN_QUICK_EXPAND_SERVICES", "Expand all services"),
          subtitle: getLabel(t, "COMMON_VIEW_ALL", "View All"),
          ctaLabel: getLabel(t, "CITIZEN_BROWSE_CATALOG", "Explore All"),
          icon: "+",
          svgIcon: (
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <rect x="3" y="3" width="7" height="7" rx="1.5" />
              <rect x="14" y="3" width="7" height="7" rx="1.5" />
              <rect x="3" y="14" width="7" height="7" rx="1.5" />
              <path d="M14 17.5h7M17.5 14v7" />
            </svg>
          ),
          onClick: () => nav("/upyog-ui/citizen/all-services"),
        },
      ];
    default:
      return;
  }
}

export default Home;

