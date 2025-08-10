package com.example.khoahocdrive.mapper;

import com.example.khoahocdrive.dto.response.CourseFreeResponse;
import com.example.khoahocdrive.models.CourseFree;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", builder = @Builder(disableBuilder = true))
public interface CourseFreeMapper {
    CourseFreeResponse toResponse(CourseFree courseFree);
}
