package com.pulsart.sharelink;

import com.pulsart.account.Account;
import com.pulsart.commission.Commission;
import com.pulsart.version.SharedVersionDTO;

/** Only what a client needs to see, so no ids and no email address. */
public class SharedCommissionDTO {

    private final String title;
    private final String clientName;
    private final String creativeName;
    private final Commission.Type type;
    private final Commission.Status status;
    private final int revisionsIncluded;
    private final int revisionsUsed;
    private final SharedVersionDTO latestVersion;

    /** latestVersion is null before the first upload. */
    public SharedCommissionDTO(Commission commission, Account creative, SharedVersionDTO latestVersion) {
        this.title = commission.getTitle();
        this.clientName = commission.getClientName();
        this.creativeName = creative.getDisplayName();
        this.type = commission.getType();
        this.status = commission.getStatus();
        this.revisionsIncluded = commission.getRevisionsIncluded();
        this.revisionsUsed = commission.getRevisionsUsed();
        this.latestVersion = latestVersion;
    }

    public String getTitle() {
        return title;
    }

    public String getClientName() {
        return clientName;
    }

    public String getCreativeName() {
        return creativeName;
    }

    public Commission.Type getType() {
        return type;
    }

    public Commission.Status getStatus() {
        return status;
    }

    public int getRevisionsIncluded() {
        return revisionsIncluded;
    }

    public int getRevisionsUsed() {
        return revisionsUsed;
    }

    public SharedVersionDTO getLatestVersion() {
        return latestVersion;
    }
}
