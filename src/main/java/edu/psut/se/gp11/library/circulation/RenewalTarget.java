package edu.psut.se.gp11.library.circulation;

/**
 * What a renewal needs to know before it locks anything: whose loan it is and which copy (FR-21).
 *
 * @param memberNumber the member to lock
 * @param accountId    the login account of that member, to check that members renew only their own loans (NFR-01)
 * @param barcode      the copy to lock
 */
public record RenewalTarget(String memberNumber, Long accountId, String barcode) {
}
