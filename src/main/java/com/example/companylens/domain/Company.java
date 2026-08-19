package com.example.companylens.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "companies")
public class Company {

    @Id
    @Column(name = "company_number", nullable = false, updatable = false, length = 32)
    private String companyNumber;

    @Column(name = "company_name")
    private String companyName;

    @Column(name = "status")
    private String status;

    @Column(name = "company_type")
    private String companyType;

    @Column(name = "jurisdiction")
    private String jurisdiction;

    @Column(name = "incorporated_on")
    private LocalDate incorporatedOn;

    @Column(name = "dissolved_on")
    private LocalDate dissolvedOn;

    @Column(name = "registered_office_address", length = 1000)
    private String registeredOfficeAddress;

    /** SIC codes, joined with "; ". */
    @Column(name = "sic_codes", length = 1000)
    private String sicCodes;

    /** Previous names, joined with "; ". */
    @Column(name = "previous_names", length = 2000)
    private String previousNames;

    @Column(name = "source_url", length = 500)
    private String sourceUrl;

    @Column(name = "last_fetched_at")
    private Instant lastFetchedAt;

    @OneToMany(mappedBy = "company", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<Officer> officers = new ArrayList<>();

    @OneToMany(mappedBy = "company", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<PersonWithSignificantControl> personsWithSignificantControl = new ArrayList<>();

    protected Company() {
    }

    public Company(String companyNumber) {
        this.companyNumber = companyNumber;
    }

    public void replaceOfficers(List<Officer> newOfficers) {
        this.officers.clear();
        for (Officer o : newOfficers) {
            o.setCompany(this);
            this.officers.add(o);
        }
    }

    public void replacePersonsWithSignificantControl(List<PersonWithSignificantControl> newPscs) {
        this.personsWithSignificantControl.clear();
        for (PersonWithSignificantControl p : newPscs) {
            p.setCompany(this);
            this.personsWithSignificantControl.add(p);
        }
    }

    public String getCompanyNumber() {
        return companyNumber;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCompanyType() {
        return companyType;
    }

    public void setCompanyType(String companyType) {
        this.companyType = companyType;
    }

    public String getJurisdiction() {
        return jurisdiction;
    }

    public void setJurisdiction(String jurisdiction) {
        this.jurisdiction = jurisdiction;
    }

    public LocalDate getIncorporatedOn() {
        return incorporatedOn;
    }

    public void setIncorporatedOn(LocalDate incorporatedOn) {
        this.incorporatedOn = incorporatedOn;
    }

    public LocalDate getDissolvedOn() {
        return dissolvedOn;
    }

    public void setDissolvedOn(LocalDate dissolvedOn) {
        this.dissolvedOn = dissolvedOn;
    }

    public String getRegisteredOfficeAddress() {
        return registeredOfficeAddress;
    }

    public void setRegisteredOfficeAddress(String registeredOfficeAddress) {
        this.registeredOfficeAddress = registeredOfficeAddress;
    }

    public String getSicCodes() {
        return sicCodes;
    }

    public void setSicCodes(String sicCodes) {
        this.sicCodes = sicCodes;
    }

    public String getPreviousNames() {
        return previousNames;
    }

    public void setPreviousNames(String previousNames) {
        this.previousNames = previousNames;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public Instant getLastFetchedAt() {
        return lastFetchedAt;
    }

    public void setLastFetchedAt(Instant lastFetchedAt) {
        this.lastFetchedAt = lastFetchedAt;
    }

    public List<Officer> getOfficers() {
        return officers;
    }

    public List<PersonWithSignificantControl> getPersonsWithSignificantControl() {
        return personsWithSignificantControl;
    }
}
