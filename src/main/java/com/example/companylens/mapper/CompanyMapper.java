package com.example.companylens.mapper;

import com.example.companylens.domain.Company;
import com.example.companylens.domain.Officer;
import com.example.companylens.domain.PersonWithSignificantControl;
import com.example.companylens.dto.CompanyDto;
import com.example.companylens.dto.OfficerDto;
import com.example.companylens.dto.PscDto;

import java.util.Arrays;
import java.util.List;

public final class CompanyMapper {

    private CompanyMapper() {
    }

    public static CompanyDto toDto(Company company) {
        return new CompanyDto(
                company.getCompanyNumber(),
                company.getCompanyName(),
                company.getStatus(),
                company.getCompanyType(),
                company.getJurisdiction(),
                company.getIncorporatedOn(),
                company.getDissolvedOn(),
                company.getRegisteredOfficeAddress(),
                splitList(company.getSicCodes()),
                splitList(company.getPreviousNames()),
                company.getOfficers().stream().map(CompanyMapper::toDto).toList(),
                company.getPersonsWithSignificantControl().stream().map(CompanyMapper::toDto).toList(),
                company.getLastFetchedAt(),
                company.getSourceUrl()
        );
    }

    private static OfficerDto toDto(Officer o) {
        return new OfficerDto(
                o.getName(), o.getRole(), o.getAppointedOn(), o.getResignedOn(),
                o.getNationality(), o.getOccupation(), o.getCountryOfResidence(),
                o.getDateOfBirth(), o.getCorrespondenceAddress()
        );
    }

    private static PscDto toDto(PersonWithSignificantControl p) {
        return new PscDto(p.getName(), splitList(p.getNatureOfControl()), p.getNotifiedOn(), p.getCeasedOn());
    }

    private static List<String> splitList(String joined) {
        if (joined == null || joined.isBlank()) {
            return List.of();
        }
        return Arrays.stream(joined.split(";"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
