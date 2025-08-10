package com.example.khoahocdrive.service.Impl;

import com.example.khoahocdrive.dto.request.OrderRequest;
import com.example.khoahocdrive.dto.response.ApiResponse;
import com.example.khoahocdrive.dto.response.OrderDetailResponse;
import com.example.khoahocdrive.dto.response.OrderResponse;
import com.example.khoahocdrive.dto.response.PagedResponse;
import com.example.khoahocdrive.exceptions.ForBiddenException;
import com.example.khoahocdrive.exceptions.ResourceNotFoundException;
import com.example.khoahocdrive.models.Course;
import com.example.khoahocdrive.models.DiscountCode;
import com.example.khoahocdrive.models.Order;
import com.example.khoahocdrive.models.OrderDetail;
import com.example.khoahocdrive.models.User;
import com.example.khoahocdrive.repository.CourseRepository;
import com.example.khoahocdrive.repository.DiscountCodeRepository;
import com.example.khoahocdrive.repository.OrderDetailRepository;
import com.example.khoahocdrive.repository.OrderRepository;
import com.example.khoahocdrive.repository.UserRepository;
import com.example.khoahocdrive.service.OrderService;
import com.example.khoahocdrive.supports.enums.OrderStatus;
import com.example.khoahocdrive.supports.utils.PaginationUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {
    private final DiscountCodeRepository discountCodeRepository;
    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final PaginationUtil paginationUtil;
    @Override
    public ApiResponse<OrderResponse> create(OrderRequest request) {

        List<Course> courses = courseRepository.findAllById(request.getCourseIds());
        if(courses.isEmpty()){
            throw new ResourceNotFoundException("Course not choose");
        }
        BigDecimal total = courses.stream().map(Course::getNewPrice).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal discountPrice = BigDecimal.ZERO;
        DiscountCode discountCode = null;
        if (request.getCouponCode() != null && !request.getCouponCode().isBlank()) {
            System.out.println("code"+ request.getCouponCode());
            discountCode = discountCodeRepository.findDiscountCodeByCode(request.getCouponCode())
                    .orElseThrow(() -> new ResourceNotFoundException("Mã giảm giá không tồn tại"));

            if (discountCode.getStartDate().after(new Date())) {
                throw new ResourceNotFoundException("Mã giảm giá chưa đến thời gian kích hoạt");
            }
            if (discountCode.getExpiredDate().before(new Date())) {
                throw new ResourceNotFoundException("Mã giảm giá đã hết hạn");
            }
            if (total.compareTo(discountCode.getMinimumOrder()) < 0) {
                throw new ResourceNotFoundException("Đơn hàng có giá trị nhỏ hơn mức được áp dụng");
            }

            discountPrice = total.multiply(discountCode.getDiscountPercent()).divide(BigDecimal.valueOf(100));
        }
        BigDecimal finalAmount = total.subtract(discountPrice);

        User user = null;
        if(request.getUserId()!=null){
            user = userRepository.findById(request.getUserId()).orElseThrow(
                    ()-> new ResourceNotFoundException("User not found")
            );
        }

        Order order = Order.builder()
                .phone(request.getPhone())
                .email(request.getEmail())
                .user(user)
                .totalAmount(finalAmount)
                .description(request.getDescription())
                .status(OrderStatus.PENDING)
                .username(request.getFullName())
                .discountCode(discountCode)
                .build();
        List<OrderDetail> orderDetails = new ArrayList<>();
        for(Course course:courses){
            OrderDetail orderDetail = OrderDetail.builder()
                    .order(order)
                    .quantity(1)
                    .course(course)
                    .build();
            orderDetails.add(orderDetail);

        }
        order.setOrderDetails(orderDetails);
        orderRepository.save(order);

        return ApiResponse.<OrderResponse> builder()
                .data(toResponse(order))
                .message("Create order")
                .build();
    }

    @Override
    public ApiResponse<List<OrderResponse>> getAllByUserName(String username) {
        List<Order> orders = orderRepository.findByUserUsername(username);
        List<OrderResponse> orderResponses = orders.stream().map(this::toResponse).toList();
        return ApiResponse.<List<OrderResponse>>builder()
                .message("Get All Order By UserName")
                .data(orderResponses)
                .build();
    }

    @Override
    public ApiResponse<OrderResponse> getById(Long id) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username  = authentication.getName();
        Order order = orderRepository.findById(id).orElseThrow(
                ()-> new ResourceNotFoundException("Order not found")
        );
        if(order.getUser()==null || !order.getUser().getUsername().equals(username)){
            throw new ForBiddenException("You cannot access this order");
        }
        return ApiResponse.<OrderResponse>builder()
                .data(toResponse(order))
                .message("Get Order By Id")
                .build();
    }

    @Override
    public void update(Long orderId, OrderStatus status) {
        Order order = orderRepository.findById(orderId).orElseThrow(
                ()-> new ResourceNotFoundException("Order not found")
        );
        order.setStatus(status);
        orderRepository.save(order);
    }

    @Override
    public ApiResponse<PagedResponse<OrderResponse>> getAll(int page, int size) {
        Pageable pageable = PageRequest.of(page,size);
        Page<Order> orderPage = orderRepository.findAll(pageable);
        List<OrderResponse> orderResponses =orderPage.getContent().stream().map(this::toResponse).toList();
        PagedResponse<OrderResponse>pagedResponse = PagedResponse.<OrderResponse>builder()
                .content(orderResponses)
                .totalPages(orderPage.getTotalPages())
                .totalElements(orderPage.getTotalElements())
                .pageSize(orderPage.getSize())
                .pageNumber(orderPage.getNumber())
                .build();
        return ApiResponse.<PagedResponse<OrderResponse>>builder()
                .data(pagedResponse)
                .message("Get all order")
                .build();
    }

    @Override
    public ApiResponse<PagedResponse<OrderResponse>> findOrder(int page, int size,String keyword) {
        List<Order> orders = orderRepository.findOrder(keyword);
        Pageable pageable = PageRequest.of(page,size);
        Page<Order> orderPage = paginationUtil.toPage(orders,pageable);
        List<OrderResponse> orderResponses = orderPage.stream().map(this::toResponse).toList();

        PagedResponse<OrderResponse> pagedResponse= PagedResponse.<OrderResponse>builder()
                .totalPages(orderPage.getTotalPages())
                .totalElements(orderPage.getTotalElements())
                .pageSize(10)
                .pageNumber(0)
                .content(orderResponses)
                .build();
        return ApiResponse.<PagedResponse<OrderResponse>>builder()
                .message("Look for user information")
                .data(pagedResponse)
                .build();
    }

    private OrderResponse toResponse(Order order) {
        BigDecimal discountPrice = BigDecimal.ZERO;
        List<Course> courses = order.getOrderDetails().stream().map(od->
                courseRepository.findById(od.getCourse().getId()).get()).toList();
        BigDecimal total = courses.stream().map(Course::getNewPrice).reduce(BigDecimal.ZERO,BigDecimal::add);
        if(order.getDiscountCode()!=null){
             discountPrice = total.multiply(order.getDiscountCode().getDiscountPercent()).divide(BigDecimal.valueOf(100));
        }
        return OrderResponse.builder()
                .orderId(order.getId())
                .status(order.getStatus().name())
                .createdAt(order.getCreatedAt())
                .email(order.getEmail())
                .phone(order.getPhone())
                .description(order.getDescription())
                .totalAmount(total)
                .discountAmount(discountPrice)
                .finalAmount(total.subtract(discountPrice))
                .discountCode(order.getDiscountCode() != null ? order.getDiscountCode().getCode() : null)
                .items(order.getOrderDetails().stream().map(od ->
                        OrderDetailResponse.builder()
                                .id(od.getId())
                                .orderId(order.getId())
                                .courseId(od.getCourse().getId())
                                .courseName(od.getCourse().getName())
                                .coursePrice(od.getCourse().getNewPrice())
                                .avatar(od.getCourse().getAvatar())
                                .totalPrice(BigDecimal.valueOf(od.getQuantity()).multiply(od.getCourse().getNewPrice()))
                                .quantity(od.getQuantity())
                                .build()
                ).collect(Collectors.toList()))
                .build();
    }
}
