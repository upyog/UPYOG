package org.egov.egf.masters.inbox;

import java.util.Collections;
import java.util.List;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.egov.infra.workflow.inbox.InboxRenderService;
import org.egov.model.masters.Contractor;
import org.springframework.stereotype.Service;

/**
 * Inbox render service for {@link Contractor} master approval workflows.
 *
 * <p>Discovered by {@code InboxRenderServiceDelegate} using the Spring bean name
 * {@code "ContractorInboxRenderService"} to surface pending Contractor create and
 * modification requests in the Finance Inbox ({@code /services/EGF/inbox}).</p>
 */
@Service("ContractorInboxRenderService")
public class ContractorInboxRenderService implements InboxRenderService<Contractor> {

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Fetches active (non-completed) Contractor workflow items assigned to the given owner positions.
     *
     * @param owners list of HRMS position IDs belonging to the logged-in user; may be {@code null} or empty
     * @return list of {@link Contractor} records whose workflow state status is not {@code END} ({@code 2}),
     *         or an empty list if {@code owners} is {@code null} or empty
     */
    @Override
    public List<Contractor> getAssignedWorkflowItems(final List<Long> owners) {
        if (owners == null || owners.isEmpty()) {
            return Collections.emptyList();
        }
        final String jpql = "SELECT c FROM Contractor c "
                + "WHERE c.state.ownerPosition IN :owners "
                + "AND c.state.status <> 2";
        return entityManager.createQuery(jpql, Contractor.class)
                .setParameter("owners", owners)
                .getResultList();
    }

    /**
     * Returns draft Contractor workflow items for the given owner positions.
     *
     * <p>Always returns an empty list because legacy approved contractors have {@code state_id = NULL}
     * and must not be surfaced as drafts.</p>
     *
     * @param owners list of HRMS position IDs belonging to the logged-in user
     * @return always an empty list
     */
    @Override
    public List<Contractor> getDraftWorkflowItems(final List<Long> owners) {
        // Legacy approved contractors have state_id = NULL; do not surface them as drafts.
        return Collections.emptyList();
    }
}

