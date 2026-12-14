package org.upyog.wms.web.models;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** PDF supporting document attached to a Mode of Execution. File itself lives in egov-filestore. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MoeDocument {

    @Size(max = 64)
    private String id;

    @Size(max = 64)
    private String tenantId;

    @Size(max = 64)
    private String moeId;

    /** MDMS DocumentTypeMaster code (ORDER_COPY, COMPARISON_SHEET, BID_DOCUMENT, …). */
    @NotBlank
    @Size(max = 64)
    private String documentType;

    @NotBlank
    @Size(max = 64)
    private String fileStoreId;

    @Size(max = 256)
    private String fileName;

    @Size(max = 256)
    private String documentName;

    private Boolean isActive;

    private AuditDetails auditDetails;
}
