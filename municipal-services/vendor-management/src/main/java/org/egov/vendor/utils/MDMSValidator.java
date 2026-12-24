package org.egov.vendor.utils;

import com.jayway.jsonpath.JsonPath;
import lombok.extern.slf4j.Slf4j;
import org.egov.tracer.model.CustomException;
import org.egov.vendor.web.models.VendorAdditionalDetails;
import org.egov.vendor.web.models.VendorAdditionalDetailsRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class MDMSValidator {

    /**
     * method to validate the mdms data in the request
     *
     * @param assetRequest
     */
    public void validateMdmsData(VendorAdditionalDetailsRequest assetRequest, Object mdmsData) {
        if (assetRequest == null || assetRequest.getVendorAdditionalDetails() == null) {
            throw new CustomException("INVALID_REQUEST", "Vendor details are mandatory");
        }

        Map<String, List<String>> masterData = getAttributeValues(mdmsData);
        String[] mandatoryMasters = {
                VendorConstants.VENDOR_CLASSIFICATION,
                VendorConstants.VENDOR_ENTITY_TYPE,
                VendorConstants.VENDOR_STATUS,
                VendorConstants.VENDOR_INTEGRATION_MODE
        };
        validateIfMasterPresent(mandatoryMasters, masterData);

        VendorAdditionalDetails vendor = assetRequest.getVendorAdditionalDetails();
        validateCode(VendorConstants.VENDOR_CLASSIFICATION, vendor.getVendorType(), masterData);
        validateCode(VendorConstants.VENDOR_ENTITY_TYPE, vendor.getEntityType(), masterData);
        validateCode(VendorConstants.VENDOR_STATUS, vendor.getStatus(), masterData);
        validateCode(VendorConstants.VENDOR_INTEGRATION_MODE, vendor.getIntegrationMode(), masterData);
    }


    /**
     * Fetches all the values of particular attribute as map of field name to
     * list
     * <p>
     * takes all the masters from each module and adds them in to a single map
     * <p>
     * note : if two masters from different modules have the same name then it
     * <p>
     * will lead to overriding of the earlier one by the latest one added to the
     * map
     *
     * @return Map of MasterData name to the list of code in the MasterData
     */
    public Map<String, List<String>> getAttributeValues(Object mdmsData) {

        List<String> modulepaths = Collections.singletonList(VendorConstants.ASSET_JSONPATH_CODE);
        final Map<String, List<String>> mdmsResMap = new HashMap<>();
        modulepaths.forEach(modulepath -> {
            try {
                mdmsResMap.putAll(JsonPath.read(mdmsData, modulepath));
            } catch (Exception e) {
                throw new CustomException(VendorErrorConstants.INVALID_TENANT_ID_MDMS_KEY,
                        VendorErrorConstants.INVALID_TENANT_ID_MDMS_MSG);
            }
        });
        return mdmsResMap;
    }

    /**
     * Validates if MasterData is properly fetched for the given MasterData
     * names
     *
     * @param masterNames
     * @param codes
     */
    private void validateIfMasterPresent(String[] masterNames, Map<String, List<String>> codes) {
        Map<String, String> errorMap = new HashMap<>();
        for (String masterName : masterNames) {
            if (CollectionUtils.isEmpty(codes.get(masterName))) {
                errorMap.put("MDMS DATA ERROR ", "Unable to fetch " + masterName + " codes from MDMS");
            }
        }
        if (!errorMap.isEmpty())
            throw new CustomException(errorMap);
    }

    private void validateCode(String masterName, String value, Map<String, List<String>> masterData) {
        if (value == null || value.isBlank()) {
            throw new CustomException("INVALID_MDMS_VALUE", masterName + " value is mandatory");
        }
        boolean valid = masterData.get(masterName).stream()
                .anyMatch(code -> code != null && code.equalsIgnoreCase(value.trim()));
        if (!valid) {
            throw new CustomException("INVALID_MDMS_VALUE",
                    "Invalid or inactive " + masterName + " value: " + value);
        }
    }

}
