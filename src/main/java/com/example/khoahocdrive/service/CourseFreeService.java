package com.example.khoahocdrive.service;

import com.example.khoahocdrive.dto.request.CourseFreeRequest;
import com.example.khoahocdrive.dto.response.ApiResponse;
import com.example.khoahocdrive.dto.response.CourseFreeResponse;
import com.example.khoahocdrive.dto.response.PagedResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

public interface CourseFreeService {
    ApiResponse<CourseFreeResponse> create(MultipartFile file,CourseFreeRequest request) throws Exception;
    ApiResponse<CourseFreeResponse>  update(Long id,MultipartFile file, CourseFreeRequest request) throws Exception;
    ApiResponse<CourseFreeResponse>  getCourseFreeById(Long id);
    ApiResponse<PagedResponse<CourseFreeResponse>> getAllByDescription(int page, int size,String description);
    ApiResponse<Set<String>> getDescription();
    void delete(Long id);
}
