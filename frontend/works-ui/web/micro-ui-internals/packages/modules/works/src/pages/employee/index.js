import React from "react";
import { Routes, Route, Navigate } from "react-router-dom";
import { PrivateRoute } from "@nudmcdgnpm/digit-ui-react-components";
import ThemeProvider from "../../components/theme/ThemeProvider";
import CreateActionPlan from "./ActionPlan/CreateActionPlan";
import Inbox from "./Inbox/Inbox";
import ApplicationDetails from "./ActionPlan/ApplicationDetails";
import SearchApplication from "./ActionPlan/SearchApplication";
import ActionPlanAcknowledgement from "./ActionPlan/ActionPlanAcknowledgement";
import ModeOfExecutionSearch from "./ModeOfExecution/ModeOfExecutionSearch";
import ModeOfExecution from "./ModeOfExecution/ModeOfExecution";
import ModeOfExecutionDetails from "./ModeOfExecution/ModeOfExecutionDetails";
import ModeOfExecutionAcknowledgement from "./ModeOfExecution/ModeOfExecutionAcknowledgement";
import VendorSearch from "./VendorMaster/VendorSearch";
import VendorForm from "./VendorMaster/VendorForm";
import VendorDetails from "./VendorMaster/VendorDetails";
import VendorApprovals from "./VendorMaster/VendorApprovals";

const EmployeeApp = ({ path }) => {
    const basePath = path?.includes("/inbox") ? path.replace(/\/inbox.*$/, "") : (path || "/works-ui/employee/works");
    return (
        <ThemeProvider>
            <Routes>
                <Route path="inbox" element={<PrivateRoute><Inbox parentRoute={basePath} /></PrivateRoute>} />
                <Route path="search-application" element={<PrivateRoute><SearchApplication parentRoute={basePath} /></PrivateRoute>} />
                <Route path="application-details/:id" element={<PrivateRoute><ApplicationDetails parentRoute={basePath} /></PrivateRoute>} />
                <Route path="create-action-plan" element={<PrivateRoute><CreateActionPlan parentRoute={basePath} /></PrivateRoute>} />
                <Route path="mode-of-execution" element={<PrivateRoute><ModeOfExecutionSearch parentRoute={basePath} /></PrivateRoute>} />
                <Route path="mode-of-execution/acknowledgement" element={<PrivateRoute><ModeOfExecutionAcknowledgement parentRoute={basePath} /></PrivateRoute>} />
                <Route path="mode-of-execution/acknowledgement/:moeNumber" element={<PrivateRoute><ModeOfExecutionAcknowledgement parentRoute={basePath} /></PrivateRoute>} />
                <Route path="mode-of-execution/details/:componentId" element={<PrivateRoute><ModeOfExecutionDetails parentRoute={basePath} /></PrivateRoute>} />
                <Route path="mode-of-execution/:componentId" element={<PrivateRoute><ModeOfExecution parentRoute={basePath} /></PrivateRoute>} />
                <Route path="vendor-master" element={<PrivateRoute><VendorSearch parentRoute={basePath} /></PrivateRoute>} />
                <Route path="vendor-master/create" element={<PrivateRoute><VendorForm parentRoute={basePath} mode="create" /></PrivateRoute>} />
                <Route path="vendor-master/modify/:code" element={<PrivateRoute><VendorForm parentRoute={basePath} mode="edit" /></PrivateRoute>} />
                <Route path="vendor-master/details/:code" element={<PrivateRoute><VendorDetails parentRoute={basePath} /></PrivateRoute>} />
                <Route path="vendor-master/approvals" element={<PrivateRoute><VendorApprovals parentRoute={basePath} /></PrivateRoute>} />
                <Route path="acknowledgement" element={<PrivateRoute><ActionPlanAcknowledgement parentRoute={basePath} /></PrivateRoute>} />
                <Route path="acknowledgement/:applicationNumber" element={<PrivateRoute><ActionPlanAcknowledgement parentRoute={basePath} /></PrivateRoute>} />
                <Route path="*" element={<Navigate to={`${basePath}/inbox`} replace />} />
            </Routes>
        </ThemeProvider>
    );
};

export default EmployeeApp;