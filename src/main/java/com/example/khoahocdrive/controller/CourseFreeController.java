package com.example.khoahocdrive.controller;

import com.example.khoahocdrive.dto.request.CourseFreeRequest;
import com.example.khoahocdrive.dto.response.ApiResponse;
import com.example.khoahocdrive.dto.response.CourseFreeResponse;
import com.example.khoahocdrive.dto.response.PagedResponse;
import com.example.khoahocdrive.service.CourseFreeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/course-free")
@RequiredArgsConstructor
@Tag(name = "API COURSE FREE")
public class CourseFreeController {
    private final CourseFreeService courseFreeService;
    @GetMapping("/{id}")
    @Operation(summary = "Get Course Free By Id")
    public ApiResponse<CourseFreeResponse> getCourseFreeById(@PathVariable Long id){
        return courseFreeService.getCourseFreeById(id);
    }

    @GetMapping("/list-description")
    @Operation(summary = "Get All  Description")
    public ApiResponse<Set<String>> getAllDescription(){
        return courseFreeService.getDescription();
    }
    @GetMapping("/")
    @Operation(summary = "Get All By Description")
    public ApiResponse<PagedResponse<CourseFreeResponse>> getAllByDescription(@RequestParam int page,@RequestParam int size, @RequestParam String description){
        return courseFreeService.getAllByDescription(page,size,description);
    }
    @PostMapping("/")
    @Operation(summary = "Create Course Free")
    public ApiResponse<CourseFreeResponse>create(@RequestPart("file") MultipartFile file, @RequestPart("data") CourseFreeRequest request) throws Exception {
        return courseFreeService.create(file,request);
    }
    @PutMapping("/{id}")
    @Operation(summary = "Update Course Free")
    public ApiResponse<CourseFreeResponse> update(@PathVariable Long id,@RequestPart("file") MultipartFile file, @RequestPart("data") CourseFreeRequest request) throws Exception {
        return courseFreeService.update(id,file,request);
    }
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete By id")
    public void delete(@PathVariable Long id){
        courseFreeService.delete(id);
    }
}
