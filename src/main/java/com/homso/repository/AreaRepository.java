
package com.homso.repository;

import com.homso.entity.Area;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AreaRepository
        extends JpaRepository<Area, Long> {

    boolean existsByAreaNameIgnoreCaseAndCityIgnoreCase(
            String areaName, String city);

    List<Area> findByCityIgnoreCaseAndActiveTrue(
            String city);
}
