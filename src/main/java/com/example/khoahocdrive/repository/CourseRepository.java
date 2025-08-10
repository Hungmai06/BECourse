package com.example.khoahocdrive.repository;

import com.example.khoahocdrive.models.Category;
import com.example.khoahocdrive.models.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course,Long>, JpaSpecificationExecutor<Course> {
    Optional<Course> findCourseByName(String name);

}
