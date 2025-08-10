package com.example.khoahocdrive.service.Impl;

import com.example.khoahocdrive.dto.request.CourseRequest;
import com.example.khoahocdrive.dto.response.ApiResponse;
import com.example.khoahocdrive.dto.response.CourseResponse;
import com.example.khoahocdrive.dto.response.PagedResponse;
import com.example.khoahocdrive.exceptions.InvalidDataException;
import com.example.khoahocdrive.exceptions.ResourceNotFoundException;
import com.example.khoahocdrive.mapper.CourseMapper;
import com.example.khoahocdrive.models.Author;
import com.example.khoahocdrive.models.Category;
import com.example.khoahocdrive.models.Course;
import com.example.khoahocdrive.models.Order;
import com.example.khoahocdrive.models.OrderDetail;
import com.example.khoahocdrive.repository.AuthorRepository;
import com.example.khoahocdrive.repository.CategoryRepository;
import com.example.khoahocdrive.repository.CourseRepository;
import com.example.khoahocdrive.repository.OrderDetailRepository;
import com.example.khoahocdrive.repository.OrderRepository;
import com.example.khoahocdrive.service.CourseService;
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
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements CourseService {
    private final CourseRepository courseRepository;
    private final CourseMapper courseMapper;
    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;
    private final FileStorageService fileStorageService;
    private final PaginationUtil paginationUtil;
    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;
    @Override
    public ApiResponse<CourseResponse> findCourseById(Long id) {
        Course course = courseRepository.findById(id).orElseThrow(
                ()-> new ResourceNotFoundException("Course not found")
        );
        return ApiResponse.<CourseResponse>builder()
                .message("Find Course By id")
                .data(courseMapper.toResponse(course))
                .build();
    }

    @Override
    public ApiResponse<CourseResponse> create(MultipartFile file,CourseRequest request) throws Exception {
        Optional<Course> optionalCourse = courseRepository.findCourseByName(request.getName());
       if(optionalCourse.isPresent()){
           throw new InvalidDataException("Course existed");
       }
        Author author = authorRepository.findAuthorByName(request.getAuthorName()).orElseThrow(
                ()-> new ResourceNotFoundException("Author not found")
        );
        Category category = categoryRepository.findCategoryByName(request.getCategoryName()).orElseThrow(
                ()-> new ResourceNotFoundException(("Category not found"))
        );
        String fileUrl = fileStorageService.storeFile(file);
        String htmlDescription = convertSectionsToHtml(request.getDescription());
       Course course = Course.builder()
               .name(request.getName())
               .author(author)
               .linkDrive(request.getLinkDrive())
               .linkTest(request.getLinkTest())
               .description(htmlDescription)
               .newPrice(request.getNewPrice())
               .oldPrice(request.getOldPrice())
               .avatar(fileUrl)
               .category(category)
               .build();
       courseRepository.save(course);
       CourseResponse courseResponse = courseMapper.toResponse(course);
       courseResponse.setNameAuthor(author.getName());
       courseResponse.setNameCategory(category.getName());
        return ApiResponse.<CourseResponse>builder()
                .data(courseResponse)
                .message("Create course successfully")
                .build();
    }

    @Override
    public ApiResponse<CourseResponse> update(Long id,MultipartFile file, CourseRequest request) throws Exception {
        Course course = courseRepository.findById(id).orElseThrow(
                ()->new ResourceNotFoundException("Course not found")
        );

        if(file != null && !file.isEmpty()){
            String newImageUrl = fileStorageService.storeFile(file);
            course.setAvatar(newImageUrl);
        }
        Author author = authorRepository.findAuthorByName(request.getAuthorName()).orElseThrow(
                ()-> new ResourceNotFoundException("Author not found")
        );
        Category category = categoryRepository.findCategoryByName(request.getCategoryName()).orElseThrow(
                ()-> new ResourceNotFoundException(("Category not found"))
        );
        String htmlDescription = convertSectionsToHtml(request.getDescription());
        course.setAuthor(author);
        course.setCategory(category);
        course.setDescription(htmlDescription);
        course.setName(request.getName());
        course.setLinkDrive(request.getLinkDrive());
        course.setLinkTest(request.getLinkTest());
        course.setNewPrice(request.getNewPrice());
        course.setOldPrice(request.getOldPrice());
        courseRepository.save(course);
        return ApiResponse.<CourseResponse>builder()
                .message("Update Course")
                .data(courseMapper.toResponse(course))
                .build();
    }

    @Override
    public ApiResponse<PagedResponse<CourseResponse>> getAll(int page, int size) {
        Pageable pageable = PageRequest.of(page,size);
        Page<Course> courses = courseRepository.findAll(pageable);
        List<CourseResponse> courseResponses = courses.stream().map(courseMapper::toResponse).toList();
        PagedResponse<CourseResponse> courseResponsePagedResponse = PagedResponse.<CourseResponse>builder()
                .content(courseResponses)
                .pageNumber(courses.getNumber())
                .pageSize(courses.getSize())
                .totalElements(courses.getTotalElements())
                .totalPages(courses.getTotalPages())
                .build();
        return ApiResponse.<PagedResponse<CourseResponse>>builder()
                .data(courseResponsePagedResponse)
                .message("Get all course")
                .build();
    }

    @Override
    public ApiResponse<PagedResponse<CourseResponse>> getAllByCategoryId(int page, int size, String name) {
        Pageable pageable = PageRequest.of(page,size);

        Category category = categoryRepository.findCategoryByName(name).orElseThrow(
                ()-> new ResourceNotFoundException("Category not found")
        );
        Set<Course> courseSet = category.getCourses();
        List<Course> courseList = new ArrayList<>(courseSet);
        Page<Course> courses = paginationUtil.toPage(courseList,pageable);
        List<CourseResponse> courseResponses = courses.stream().map(courseMapper::toResponse).toList();
        PagedResponse<CourseResponse> courseResponsePagedResponse = PagedResponse.<CourseResponse>builder()
                .content(courseResponses)
                .pageNumber(courses.getNumber())
                .pageSize(courses.getSize())
                .totalElements(courses.getTotalElements())
                .totalPages(courses.getTotalPages())
                .build();
        return ApiResponse.<PagedResponse<CourseResponse>>builder()
                .data(courseResponsePagedResponse)
                .message("Get all course")
                .build();
    }

    @Override
    public void delete(Long id) {
         courseRepository.deleteById(id);
    }

    @Override
    public ApiResponse<List<CourseResponse>> getMyCourse(Long userId) {
        List<Order> orders = orderRepository.findByUserId(userId);
        List<Course> courses = orders.stream()
                .flatMap(order -> order.getOrderDetails().stream())
                .map(OrderDetail::getCourse)
                .filter(Objects::nonNull)
                .distinct() // nếu muốn loại trùng (requires equals/hashCode in Course)
                .toList();
        List<CourseResponse> courseResponses = courses.stream().map(courseMapper::toResponse).toList();
        return ApiResponse.<List<CourseResponse>>builder()
                .message("Get My Course")
                .data(courseResponses)
                .build();
    }
    private String convertSectionsToHtml(List<CourseRequest.Section> sections) {
        if (sections == null || sections.isEmpty()) return "";

        StringBuilder sb = new StringBuilder();
        for (CourseRequest.Section s : sections) {
            sb.append("<div class='description-block'>");
            sb.append("<h3>").append(s.getTitle()).append("</h3>");
            sb.append("<p>").append(s.getContent().replace("\n", "<br/>")).append("</p>");
            sb.append("</div>");
        }
        return sb.toString();
    }
}
