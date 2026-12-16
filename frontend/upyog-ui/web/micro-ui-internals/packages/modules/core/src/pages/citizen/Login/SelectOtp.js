import React, { useState, Fragment, useEffect } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import { ButtonSelector, CardText, FormStep, LinkButton, OTPInput, CardLabelError } from "@nudmcdgnpm/digit-ui-react-components";
import useInterval from "../../../hooks/useInterval";

const SelectOtp = ({ config, otp, onOtpChange, onResend, onSelect, t, error, userType = "citizen", canSubmit }) => {
  const navigate = useNavigate();
  const location = useLocation();
  const [timeLeft, setTimeLeft] = useState(30);
  const TYPE_REGISTER = { type: "register" };
  const TYPE_LOGIN = { type: "login" };
  const [errorRegister, setErrorRegister] = useState(false)
  const getUserType = () => Digit.UserService.getType();
  const [digilockerAuthentication, setdigilockerAuthentication] = useState(false)
  let newData = {}
  useInterval(
    () => {
      setTimeLeft(timeLeft - 1);
    },
    timeLeft > 0 ? 1000 : null
  );
  useEffect(() => {
    const handleDigiLocker = async () => {
      if (window.location.href.includes("code")) {
        let code = window.location.href.split("=")[1].split("&")[0];
        let TokenReq = {
          code_verifier: localStorage.getItem('code_verfier_register'),
          code: code, module: "SSO",
          redirect_uri: "https://upyog-test.niua.org/upyog-ui/citizen/login/otp",
        };
        console.log("token", code, TokenReq, localStorage.getItem("code_verfier_register"));
        const data = await Digit.DigiLockerService.token({ TokenReq });
        console.log("data_token", data);
        registerUser(data);
        function formatDate(dateStr) {
          if (!dateStr || dateStr.length !== 8) return dateStr;
          const day = dateStr.substring(0, 2);
          const month = dateStr.substring(2, 4);
          const year = dateStr.substring(4, 8);
          return `${day}/${month}/${year} ⁠`;
        }
        const user = {
          access_token: data?.TokenRes?.access_token,
          tenantId: "pg",
          digilockerid: data?.TokenRes?.digilockerid,
          name: data?.TokenRes?.name,
          dob: formatDate(data?.TokenRes?.dob),
          gender: data?.TokenRes?.gender,
          mobileNumber: data?.TokenRes.mobile,
        };
        const authData = await Digit.DigiLockerService.oauth(user);
        console.log("authData", authData);
        const setCitizenDetail = (authData) => {
          let locale = JSON.parse(sessionStorage.getItem("Digit.initData"))?.value?.selectedLanguage;
          localStorage.setItem("Citizen.tenant-id", authData?.UserRequest?.tenantId);
          localStorage.setItem("tenant-id", authData?.UserRequest?.tenantId);
          localStorage.setItem("citizen.userRequestObject", JSON.stringify(authData?.UserRequest));
          localStorage.setItem("locale", locale);
          localStorage.setItem("Citizen.locale", locale);
          localStorage.setItem("token", authData?.access_token);
          localStorage.setItem("user-info", JSON.stringify(authData?.UserRequest));
          localStorage.setItem("Citizen.token", authData?.access_token);
          localStorage.setItem("Citizen.user-info", JSON.stringify(authData?.UserRequest));
        };
        if (authData) {
          setCitizenDetail(authData);
          const userInfo = { ...authData, info: authData?.UserRequest };
          Digit.UserService.setUser(userInfo);
          window.location.href = "https://upyog-test.niua.org/upyog-ui/citizen";
        }
      } else if (window.location.href.includes("error=")) {
        window.location.href = window.location.href.split("/otp")[0];
      }

    };
    handleDigiLocker();
  }, [])
  const registerUser = async (response) => {
    console.log("registerUser", response?.TokenRes?.mobile)
    const data = {
      dob: response?.TokenRes?.dob.substring(0, 2) + "/" + response?.TokenRes?.dob.substring(2, 4) + "/" + response?.TokenRes?.dob.substring(4, 8),
      mobileNumber: response?.TokenRes?.mobile,
      name: response?.TokenRes?.name,
      tenantId: "pg",
      userType: getUserType(),
    };
    sessionStorage.setItem("userName", response?.TokenRes?.mobile)
    console.log("datadatadata", data, sessionStorage.getItem("userName"))
    const [res, err] = await sendOtp({ otp: { ...data, ...TYPE_REGISTER } });
    if (!err) {
      navigate(`/otp`, { replace: true, state: { from: getFromLocation(location.state, searchParams) } });
      return;
    }
    else {
      const [res, err] = await sendOtp({ otp: { ...data, ...TYPE_LOGIN } })
      sessionStorage.setItem("userName", response?.TokenRes?.mobile)
    }
  };
  const handleResendOtp = () => {
    onResend();
    setTimeLeft(2);
  };
  const sendOtp = async (data) => {
    try {
      const res = await Digit.UserService.sendOtp(data, "pg");
      return [res, null];
    } catch (err) {
      return [null, err];
    }
  };
  if (userType === "employee") {
    return (
      <Fragment>
        <OTPInput length={6} onChange={onOtpChange} value={otp} />
        {timeLeft > 0 ? (
          <CardText>{`${t("CS_RESEND_ANOTHER_OTP")} ${timeLeft} ${t("CS_RESEND_SECONDS")}`}</CardText>
        ) : (
          <p className="card-text-button" onClick={handleResendOtp}>
            {t("CS_RESEND_OTP")}
          </p>
        )}
        {!error && <CardLabelError>{t("CS_INVALID_OTP")}</CardLabelError>}
      </Fragment>
    );
  }

  const handleBack = () => {
    const basePath = location.pathname.replace(/\/otp\/?$/, "");
    navigate(basePath || "/upyog-ui/citizen/login", { state: location.state });
  };

  const handleEnterSubmit = (e) => {
    if (e.key !== "Enter" || e.target.tagName === "BUTTON") return;
    if (String(otp || "").length === 6 && canSubmit !== false) {
      e.preventDefault();
      onSelect();
    }
  };

  return (
    <div onKeyDown={handleEnterSubmit}>
      <button type="button" className="login-back-btn" onClick={handleBack}>
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
          <line x1="19" y1="12" x2="5" y2="12" />
          <polyline points="12 19 5 12 12 5" />
        </svg>
        <span>{t("CS_COMMON_BACK")}</span>
      </button>
      <div className="login-form-header">
        <h2>{t("OTP Verification")}</h2>
        <p>
          {config?.texts?.cardText}
        </p>
      </div>
      <OTPInput length={6} onChange={onOtpChange} value={otp} />
      {timeLeft > 0 ? (
        <CardText>{`${t("CS_RESEND_ANOTHER_OTP")} ${timeLeft} ${t("CS_RESEND_SECONDS")}`}</CardText>
      ) : (
        <p className="card-text-button" onClick={handleResendOtp}>
          {t("CS_RESEND_OTP")}
        </p>
      )}
      {!error && <CardLabelError>{t("CS_INVALID_OTP")}</CardLabelError>}
      {errorRegister && <CardLabelError>{t("CS_ALREADY_REGISTERED")}</CardLabelError>}
      <div className="login-actions login-actions-spacer">
        <button
          type="button"
          className="login-primary-button"
          // disabled={checkDisbaled()}
          disabled={false}
          onClick={() => onSelect()}
        >
          {t("Submit")}
        </button>
      </div>

      <p className="login-security">
        <span className="login-security-icon" aria-hidden="true">
          <img src={"/upyog-ui/images/secure.svg"} alt="secure" />
        </span>
        {"Your information is safe and secure with us."}
      </p>
    </div>
  );
};

export default SelectOtp;
