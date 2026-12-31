package org.egov.lgd.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class QueryData {

    private final String query;

    private final Object[] params;
}