package com.example.khoahocdrive.controller;

import com.example.khoahocdrive.dto.request.UserCreateRequest;
import com.example.khoahocdrive.dto.request.UserUpdateRequest;
import com.example.khoahocdrive.dto.response.ApiResponse;
import com.example.khoahocdrive.dto.response.PagedResponse;
import com.example.khoahocdrive.dto.response.UserResponse;
import com.example.khoahocdrive.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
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

@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
@Tag(name = "User API")
public class UserController {
    private final UserService userService;
    @PostMapping(value = "/", consumes = "multipart/form-data")
    @Operation(summary = "Create User")
    public ApiResponse<UserResponse> create(@RequestPart("file") MultipartFile file, @RequestPart("data") UserCreateRequest request) throws Exception {
        return userService.createUser(file,request);
    }

    @GetMapping("/")
    @Operation(summary = "Get All User")
    public ApiResponse<PagedResponse<UserResponse>> getAll(@RequestParam int page, @RequestParam int size){
        return userService.getAll(page,size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Find User By Id")
    public ApiResponse<UserResponse>findUserById(@PathVariable Long id){
        return userService.findUserById(id);
    }

    @GetMapping("/s")
    @Operation(summary = "Search User ")
    public ApiResponse<PagedResponse<UserResponse>> findByCredential(@RequestParam String credential){
        return userService.findUserCredential(credential);
    }

    @PutMapping(value = "/{id}", consumes = "multipart/form-data")
    @Operation(summary = "Update User")
    public ApiResponse<UserResponse> updateUser(@PathVariable Long id ,@RequestPart("file") MultipartFile file, @RequestPart("data") UserUpdateRequest request) throws Exception {
        return userService.updateUser(id,file,request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete User By Id")
    public void delete(@PathVariable Long id){
        userService.deleteUser(id);
    }
}
