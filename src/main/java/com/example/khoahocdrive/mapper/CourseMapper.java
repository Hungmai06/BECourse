package com.example.khoahocdrive.mapper;

import com.example.khoahocdrive.dto.response.CourseResponse;
import com.example.khoahocdrive.models.Course;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", builder = @Builder(disableBuilder = true))
public interface CourseMapper{
    @Mapping(source = "category.name", target = "nameCategory")
    @Mapping(source = "author.name", target = "nameAuthor")
    CourseResponse toResponse(Course course);
}
