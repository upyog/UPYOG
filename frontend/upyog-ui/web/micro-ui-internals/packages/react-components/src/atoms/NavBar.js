import React, { useRef, useState, useEffect } from "react";
import { Link, useLocation } from "react-router-dom";
import { useTranslation } from "react-i18next";
import SubMenu from "./SubMenu";
import {
  HomeIcon,
  BPAHomeIcon,
  PersonIcon,
  DocumentIconSolid,
  DropIcon,
  CollectionsBookmarIcons,
  FinanceChartIcon,
  ComplaintIcon,
  SearchIcon,
  CollectionIcon,
  PropertyHouse,
  CaseIcon,
  PTIcon,
  PGRIcon,
  MCollectIcon,
  OBPSIcon,
  WSICon,
  FSMIcon,
  Phone,
  LogoutIcon,
  EditPencilIcon,
  LanguageIcon,
  LoginIcon,
  PTRIcon
} from "./svgindex";
import { BirthIcon, DeathIcon, FirenocIcon } from "..";

const IconsObject = {
  CommonPTIcon: <PTIcon className="icon" />,
  OBPSIcon: <OBPSIcon className="icon" />,
  propertyIcon: <PropertyHouse className="icon" />,
  TLIcon: <CaseIcon className="icon" />,
  PGRIcon: <PGRIcon className="icon" />,
  FSMIcon: <FSMIcon className="icon" />,
  WSIcon: <WSICon className="icon" />,
  BirthIcon: <BirthIcon className="icon" />,
  DeathIcon: <DeathIcon className="icon" />,
  FirenocIcon: <FirenocIcon className="icon" />,
  MCollectIcon: <MCollectIcon className="icon" />,
  BillsIcon: <CollectionIcon className="icon" />,
  home: <HomeIcon className="icon" />,
  announcement: <ComplaintIcon className="icon" />,
  business: <BPAHomeIcon className="icon" />,
  store: <PropertyHouse className="icon" />,
  assignment: <CaseIcon className="icon" />,
  receipt: <CollectionIcon className="icon" />,
  "business-center": <PersonIcon className="icon" />,
  description: <CollectionIcon className="icon" />,
  "water-tap": <DropIcon className="icon" />,
  "collections-bookmark": <CollectionsBookmarIcons className="icon" />,
  "insert-chart": <FinanceChartIcon className="icon" />,
  edcr: <CollectionIcon className="icon" />,
  collections: <CollectionIcon className="icon" />,
  "open-complaints": <ComplaintIcon className="icon" />,
  HomeIcon: <HomeIcon className="icon" />,
  EditPencilIcon: <EditPencilIcon className="icon" />,
  LogoutIcon: <LogoutIcon className="icon" />,
  Phone: <Phone className="icon" />,
  LanguageIcon: <LanguageIcon className="icon" />,
  LoginIcon: <LoginIcon className="icon" />,
  PTRIcon: <PTRIcon />
};
const NavBar = ({ open, toggleSidebar, profileItem, menuItems, onClose, Footer, isEmployee, search, setSearch,isSideBarScroll }) => {
  const node = useRef();
  const location = useLocation();
  const { pathname } = location;
  const { t } = useTranslation();
  Digit.Hooks.useClickOutside(node, open ? onClose : null, open);

  /**
   * Safely scroll sideBarMenu to top after render when isSideBarScroll changes
   * without causing null reference errors.
   */
  useEffect(() => {
    if (isSideBarScroll && !Digit.clikOusideFired) {
      document.getElementById("sideBarMenu")?.scrollTo?.(0, 0);
    }
  }, [isSideBarScroll, open]);

  const resolveMobileIcon = (item) => {
    const link = (item?.link || item?.sidebarURL || "").toLowerCase();
    const moduleKey = (item?.moduleKey || "").toLowerCase();
    const labelText = typeof item?.text === "string" ? item.text.toLowerCase() : "";

    if (link.includes("death-citizen") || moduleKey.includes("death") || labelText === "death") {
      return (
        <svg className="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
          <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" />
          <polyline points="14 2 14 8 20 8" />
          <line x1="12" y1="11" x2="12" y2="17" />
          <line x1="9" y1="14" x2="15" y2="14" />
        </svg>
      );
    }
    if (link.includes("firenoc-home") || moduleKey.includes("firenoc") || labelText.includes("fire noc")) {
      return (
        <svg className="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
          <path d="M12 2l7 3v6c0 5-3.2 8.7-7 11-3.8-2.3-7-6-7-11V5l7-3z" />
          <path d="M12 8.5c1.5 1.8 2.5 3.1 2.5 4.7a2.5 2.5 0 0 1-5 0c0-1.6 1-2.9 2.5-4.7z" />
        </svg>
      );
    }
    if (link.includes("gc-home") || moduleKey === "gc" || labelText.includes("garbage collection")) {
      return (
        <svg className="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
          <polyline points="3 6 5 6 21 6" />
          <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2" />
          <line x1="10" y1="11" x2="10" y2="17" />
          <line x1="14" y1="11" x2="14" y2="17" />
        </svg>
      );
    }
    if (link.includes("gis-home") || moduleKey === "gis" || labelText === "gis") {
      return (
        <svg className="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
          <path d="M12 2a6 6 0 0 0-6 6c0 4.5 6 10 6 10s6-5.5 6-10a6 6 0 0 0-6-6z" />
          <circle cx="12" cy="8" r="2" />
          <path d="M4 19l4-1.5 4 1.5 4-1.5 4 1.5" />
        </svg>
      );
    }
    if (link.includes("pgrai-home") || moduleKey.includes("pgrai") || labelText.includes("pgr-ai")) {
      return (
        <svg className="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
          <rect x="4" y="8" width="16" height="12" rx="3" />
          <line x1="12" y1="3" x2="12" y2="8" />
          <circle cx="12" cy="3" r="1" />
          <circle cx="9" cy="13" r="1.2" fill="currentColor" />
          <circle cx="15" cy="13" r="1.2" fill="currentColor" />
          <line x1="9" y1="17" x2="15" y2="17" />
        </svg>
      );
    }
    if (link.includes("wt-home") || moduleKey === "wt" || moduleKey.includes("request") || labelText.includes("request service")) {
      return (
        <svg className="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
          <path d="M10 4h4" />
          <line x1="12" y1="4" x2="12" y2="7" />
          <path d="M4 17a8 8 0 0 1 16 0Z" />
          <line x1="2" y1="20" x2="22" y2="20" />
        </svg>
      );
    }

    const leftIconArray = item.icon || item.icon?.type?.name;
    return leftIconArray && IconsObject[leftIconArray] ? IconsObject[leftIconArray] : IconsObject.BillsIcon;
  };

  const MenuItem = ({ item }) => {
    let itemComponent;
    if (item.type === "component") {
      itemComponent = item.action;
    } else {
      itemComponent = item.text;
    }
    const leftIcon = resolveMobileIcon(item);
    const Item = () => (
      <span className="menu-item" {...item.populators}>
        {leftIcon}
        <div className="menu-label">{itemComponent}</div>
      </span>
    );

    if (item.type === "external-link") {
      return (
        <a href={item.link}>
          <Item />
        </a>
      );
    }
    if (item.type === "link") {
      if (item.link.indexOf("/digit-ui") === -1 && isEmployee) {
        const getOrigin = window.location.origin;
        return (
          <a href={getOrigin + "/employee/" + item.link}>
            <Item />
          </a>
        );
      }
      return (
        <Link to={item.link}>
          <Item />
        </Link>
      );
    }

    if (item.type === "dynamic") {
      if (isEmployee) {
        return <SubMenu item={item} t={t} toggleSidebar={toggleSidebar} isEmployee={isEmployee} />;
      }
    }
    return <Item />;
  };

  const renderSearch = () => {
    return (
      <div className="sidebar-list">
        <div className="submenu-container">
          <div className="sidebar-link">
            <div className="actions">
              <SearchIcon className="icon" />
              <input
                className="employee-search-input"
                type="text"
                placeholder={t(`ACTION_TEST_SEARCH`)}
                name="search"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
          </div>
        </div>
      </div>
    );
  };
  return (
    <React.Fragment>
      <div>
        <div className="navbar-drawer-backdrop" style={open ? { left: "0px" } : { left: "-100%" }}></div>
        <div ref={node} className="navbar-drawer-menu" style={open ? { transform: "translateX(0)" } : { transform: "translateX(-100%)" }}>
          {profileItem}
          <div className="drawer-list" id="sideBarMenu">
            {isEmployee ? renderSearch() : null}
            {menuItems?.map((item, index) => (
              <div className={`sidebar-list ${pathname === item.link ? "active" : ""}`} key={index}>
                <MenuItem item={item} />
              </div>
            ))}
            <div className={`sidebar-list`}>
              <div className="side-bar-footer">{Footer}</div>
            </div>
          </div>
        </div>
      </div>
    </React.Fragment>
  );
};

export default NavBar;
