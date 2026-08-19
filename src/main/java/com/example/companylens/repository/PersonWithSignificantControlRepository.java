package com.example.companylens.repository;

import com.example.companylens.domain.PersonWithSignificantControl;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonWithSignificantControlRepository extends JpaRepository<PersonWithSignificantControl, Long> {
}
