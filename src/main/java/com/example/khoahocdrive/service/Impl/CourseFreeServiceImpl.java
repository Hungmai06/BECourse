package com.example.khoahocdrive.service.Impl;

import com.example.khoahocdrive.dto.request.CourseFreeRequest;
import com.example.khoahocdrive.dto.response.ApiResponse;
import com.example.khoahocdrive.dto.response.CourseFreeResponse;
import com.example.khoahocdrive.dto.response.PagedResponse;
import com.example.khoahocdrive.exceptions.ResourceNotFoundException;
import com.example.khoahocdrive.mapper.CourseFreeMapper;
import com.example.khoahocdrive.models.CourseFree;
import com.example.khoahocdrive.repository.CourseFreeRepository;
import com.example.khoahocdrive.service.CourseFreeService;
import com.example.khoahocdrive.service.FileStorageService;
import com.example.khoahocdrive.supports.utils.PaginationUtil;
import lombok.RequiredArgsConstructor;
import org.checkerframework.checker.units.qual.C;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
@RequiredArgsConstructor
public class CourseFreeServiceImpl implements CourseFreeService {
    private final CourseFreeRepository courseFreeRepository;
    private final CourseFreeMapper courseFreeMapper;
    private final PaginationUtil paginationUtil;
    private final FileStorageService fileStorageService;
    @Override
    public ApiResponse<CourseFreeResponse> create(MultipartFile file,CourseFreeRequest request) throws Exception {
        CourseFree courseFree = CourseFree.builder()
                .avatar(fileStorageService.storeFile(file))
                .description(request.getDescription())
                .link(request.getLink())
                .title(request.getTitle())
                .build();
        courseFreeRepository.save(courseFree);
        return ApiResponse.<CourseFreeResponse>builder()
                .message("Create Course Free")
                .data(courseFreeMapper.toResponse(courseFree))
                .build();
    }

    @Override
    public ApiResponse<CourseFreeResponse> update(Long id,MultipartFile file, CourseFreeRequest request) throws Exception {
        CourseFree courseFree = courseFreeRepository.findById(id).orElseThrow(
                ()-> new ResourceNotFoundException("Course Free Not found")
        );
        courseFree.setAvatar(fileStorageService.storeFile(file));
        courseFree.setLink(request.getLink());
        courseFree.setDescription(request.getDescription());
        courseFree.setTitle(request.getTitle());
        courseFreeRepository.save(courseFree);
        return ApiResponse.<CourseFreeResponse>builder()
                .message("Update Course Free")
                .data(courseFreeMapper.toResponse(courseFree))
                .build();
    }

    @Override
    public ApiResponse<CourseFreeResponse> getCourseFreeById(Long id) {
        CourseFree courseFree = courseFreeRepository.findById(id).orElseThrow(
                ()-> new ResourceNotFoundException("Course Free Not found")
        );
        return ApiResponse.<CourseFreeResponse>builder()
                .message("Find Course Free By id")
                .data(courseFreeMapper.toResponse(courseFree))
                .build();
    }

    @Override
    public ApiResponse<PagedResponse<CourseFreeResponse>> getAllByDescription(int page, int size, String description) {
        List<CourseFree> courseFrees = new ArrayList<>();
        if(description!=null && !description.trim().isEmpty()){
            courseFrees = courseFreeRepository.findCourseFreeByDescription(description);
        }else{
            courseFrees = courseFreeRepository.findAll();
        }
        Pageable pageable = PageRequest.of(page,size);
        Page<CourseFree> courseFreePage =  paginationUtil.toPage(courseFrees,pageable);
        List<CourseFreeResponse> courseFreeResponses = courseFrees.stream().map(courseFreeMapper::toResponse).toList();
        PagedResponse<CourseFreeResponse> pagedResponse = PagedResponse.<CourseFreeResponse>builder()
                .content(courseFreeResponses)
                .totalElements(courseFreePage.getTotalElements())
                .pageSize(courseFreePage.getSize())
                .pageNumber(courseFreePage.getNumber())
                .totalPages(courseFreePage.getTotalPages())
                .build();
        return ApiResponse.<PagedResponse<CourseFreeResponse>>builder()
                .data(pagedResponse)
                .message("Get all CourseFree By Description")
                .build();
    }

    @Override
    public ApiResponse<Set<String>> getDescription() {
        List<CourseFree> courseFrees = courseFreeRepository.findAll();
        List<String> descriptionList = courseFrees.stream().map(x->x.getDescription()).toList();
        Set<String> descriptionSet = new TreeSet<>();
        for(String x: descriptionList){
            descriptionSet.add(x);
        }
        return ApiResponse.<Set<String>>builder()
                .data(descriptionSet)
                .message("Get All Description")
                .build();
    }

    @Override
    public void delete(Long id) {
     courseFreeRepository.deleteById(id);
    }
}
