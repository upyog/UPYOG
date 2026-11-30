package org.upyog.wms.constants;

/**
 * Row type in eg_wms_moe_seller. One table serves three purposes:
 *  - COMPARED : rows compared to pick L1 (used by L1 purchase)
 *  - BIDDER   : bidders received against a GeM bid (used by Bid)
 *  - SELECTED : the one vendor awarded the order / contract (is_selected = true)
 */
public enum SellerRole {
    COMPARED,
    BIDDER,
    SELECTED
}
