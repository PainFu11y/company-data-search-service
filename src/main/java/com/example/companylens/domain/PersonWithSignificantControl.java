package com.example.companylens.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "persons_with_significant_control")
public class PersonWithSignificantControl {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_number", nullable = false)
    private Company company;

    @Column(name = "name", nullable = false)
    private String name;

    /** List joined with "; " */
    @Column(name = "nature_of_control", length = 1000)
    private String natureOfControl;

    @Column(name = "notified_on")
    private LocalDate notifiedOn;

    @Column(name = "ceased_on")
    private LocalDate ceasedOn;

    protected PersonWithSignificantControl() {
    }

    public PersonWithSignificantControl(String name) {
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public Company getCompany() {
        return company;
    }

    public void setCompany(Company company) {
        this.company = company;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getNatureOfControl() {
        return natureOfControl;
    }

    public void setNatureOfControl(String natureOfControl) {
        this.natureOfControl = natureOfControl;
    }

    public LocalDate getNotifiedOn() {
        return notifiedOn;
    }

    public void setNotifiedOn(LocalDate notifiedOn) {
        this.notifiedOn = notifiedOn;
    }

    public LocalDate getCeasedOn() {
        return ceasedOn;
    }

    public void setCeasedOn(LocalDate ceasedOn) {
        this.ceasedOn = ceasedOn;
    }
}
