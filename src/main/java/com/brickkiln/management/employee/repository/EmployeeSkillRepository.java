package com.brickkiln.management.employee.repository;

import com.brickkiln.management.employee.entity.EmployeeSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmployeeSkillRepository extends JpaRepository<EmployeeSkill, Long> {

    List<EmployeeSkill> findByEmployeeId(Long employeeId);

    void deleteByEmployeeIdAndSkillName(Long employeeId, String skillName);
}
