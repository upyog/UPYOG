/*
 *    eGov  SmartCity eGovernance suite aims to improve the internal efficiency,transparency,
 *    accountability and the service delivery of the government  organizations.
 *
 *     Copyright (C) 2017  eGovernments Foundation
 *
 *     The updated version of eGov suite of products as by eGovernments Foundation
 *     is available at http://www.egovernments.org
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program. If not, see http://www.gnu.org/licenses/ or
 *     http://www.gnu.org/licenses/gpl.html .
 *
 *     In addition to the terms of the GPL license to be adhered to in using this
 *     program, the following additional terms are to be complied with:
 *
 *         1) All versions of this program, verbatim or modified must carry this
 *            Legal Notice.
 *            Further, all user interfaces, including but not limited to citizen facing interfaces,
 *            Urban Local Bodies interfaces, dashboards, mobile applications, of the program and any
 *            derived works should carry eGovernments Foundation logo on the top right corner.
 *
 *            For the logo, please refer http://egovernments.org/html/logo/egov_logo.png.
 *            For any further queries on attribution, including queries on brand guidelines,
 *            please contact contact@egovernments.org
 *
 *         2) Any misrepresentation of the origin of the material is prohibited. It
 *            is required that all modified versions of this material be marked in
 *            reasonable ways as different from the original version.
 *
 *         3) This license does not grant any rights to any user of the program
 *            with regards to rights under trademark law for use of the trade names
 *            or trademarks of eGovernments Foundation.
 *
 *   In case of any queries, you can reach eGovernments Foundation at contact@egovernments.org.
 *
 */
package org.egov.egf.masters.repository;

import java.util.List;

import org.egov.model.masters.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

/**
 * @author venki
 *
 */

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    public List<Supplier> findByNameLikeIgnoreCaseOrCodeLikeIgnoreCase(String name, String code);
    
    @Query("from Supplier where status.code='Active'")
    public List<Supplier> findByStatus();

    /**
     * Finds a supplier by its code using case-insensitive matching.
     *
     * @param code supplier code to look up
     * @return matching {@link Supplier}, or {@code null} if not found
     */
    public Supplier findByCodeIgnoreCase(String code);

    /**
     * Checks whether any supplier already uses the given code (case-insensitive).
     *
     * @param code supplier code to check
     * @return {@code true} if a matching record exists
     */
    public boolean existsByCodeIgnoreCase(String code);

    /**
     * Checks whether another supplier (excluding the specified ID) already uses the given code.
     *
     * @param code supplier code to check
     * @param id ID of the supplier currently being updated (excluded from the duplicate check)
     * @return {@code true} if another supplier uses the same code
     */
    public boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    /**
     * Checks whether any supplier already uses the given GSTIN/TIN (case-insensitive).
     *
     * @param tinNumber 15-character GSTIN/TIN to check
     * @return {@code true} if a matching record exists
     */
    public boolean existsByTinNumberIgnoreCase(String tinNumber);

    /**
     * Checks whether another supplier (excluding the specified ID) already uses the given GSTIN/TIN.
     *
     * @param tinNumber 15-character GSTIN/TIN to check
     * @param id ID of the supplier currently being updated (excluded from the duplicate check)
     * @return {@code true} if another supplier uses the same GSTIN/TIN
     */
    public boolean existsByTinNumberIgnoreCaseAndIdNot(String tinNumber, Long id);
}
