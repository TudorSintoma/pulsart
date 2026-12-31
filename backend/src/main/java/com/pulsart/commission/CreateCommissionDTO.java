package com.pulsart.commission;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** What the browser sends to create a commission. */
public class CreateCommissionDTO {

    @NotBlank(message = "Title is required")
    @Size(max = 150, message = "Title can have at most 150 characters")
    private String title;

    @NotBlank(message = "Client name is required")
    @Size(max = 100, message = "Client name can have at most 100 characters")
    private String clientName;

    @NotNull(message = "Type is required")
    private Commission.Type type;

    @NotNull(message = "Number of revisions is required")
    @Min(value = 0, message = "Revisions cannot be negative")
    @Max(value = 50, message = "Revisions can be at most 50")
    private Integer revisionsIncluded;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getClientName() {
        return clientName;
    }

    public void setClientName(String clientName) {
        this.clientName = clientName;
    }

    public Commission.Type getType() {
        return type;
    }

    public void setType(Commission.Type type) {
        this.type = type;
    }

    public Integer getRevisionsIncluded() {
        return revisionsIncluded;
    }

    public void setRevisionsIncluded(Integer revisionsIncluded) {
        this.revisionsIncluded = revisionsIncluded;
    }
}
