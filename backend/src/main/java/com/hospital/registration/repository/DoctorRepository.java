package com.hospital.registration.repository;

import com.hospital.registration.model.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, UUID> {

    @Query("SELECT d FROM Doctor d WHERE d.department.id = :departmentId")
    List<Doctor> findByDepartmentId(@Param("departmentId") UUID departmentId);

    @Query("SELECT d FROM Doctor d ORDER BY d.name")
    List<Doctor> findAllOrderByName();

    List<Doctor> findByActiveTrue();
}
