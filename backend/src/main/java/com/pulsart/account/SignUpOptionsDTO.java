package com.pulsart.account;

/** What the sign-up form needs to know before someone fills it in. Never the code itself. */
public class SignUpOptionsDTO {

    private final boolean inviteRequired;

    public SignUpOptionsDTO(boolean inviteRequired) {
        this.inviteRequired = inviteRequired;
    }

    public boolean isInviteRequired() {
        return inviteRequired;
    }
}
