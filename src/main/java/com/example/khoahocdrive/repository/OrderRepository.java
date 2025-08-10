package com.example.khoahocdrive.repository;

import com.example.khoahocdrive.models.Order;
import com.example.khoahocdrive.models.User;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order,Long> {
    List<Order> findByUserUsername(String username);
    List<Order> findByUserId(Long userId);
    @Query(value = """
    SELECT * FROM orders
    WHERE LOWER(description) LIKE LOWER(CONCAT('%', :keyword, '%'))
       OR LOWER(email) LIKE LOWER(CONCAT('%', :keyword, '%'))
       OR LOWER(phone) LIKE LOWER(CONCAT('%', :keyword, '%'))
       OR TO_CHAR(created_at, 'YYYY-MM-DD HH24:MI:SS') LIKE CONCAT('%', :keyword, '%')
""", nativeQuery = true)
    List<Order> findOrder(@Param("keyword") String keyword);
}
