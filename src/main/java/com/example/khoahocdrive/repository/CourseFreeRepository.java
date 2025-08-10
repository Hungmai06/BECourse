package com.example.khoahocdrive.repository;

import com.example.khoahocdrive.models.CourseFree;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseFreeRepository extends JpaRepository<CourseFree, Long> {
    List<CourseFree> findCourseFreeByDescription(String description);
}
