package com.example.orderservice.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@Slf4j
public class OrderController {

    /**
     * GET /api/orders - Получить все заказы
     */
    @GetMapping
    public ResponseEntity<?> getAllOrders() {
        log.info("Получение всех заказов");
        return ResponseEntity.ok(new Object() {
            public String[] orders = {"Order 1", "Order 2", "Order 3"};
            public String message = "Заказы успешно получены из Order Service";
        });
    }

    /**
     * GET /api/orders/{id} - Получить заказ по ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getOrderById(@PathVariable Long id) {
        log.info("Получение заказа с ID: {}", id);
        return ResponseEntity.ok(new Object() {
            public Long orderId = id;
            public String orderName = "Order #" + id;
            public String status = "ACTIVE";
        });
    }

    /**
     * POST /api/orders - Создать новый заказ
     */
    @PostMapping
    public ResponseEntity<?> createOrder(@RequestBody Object orderData) {
        log.info("Создание нового заказа");
        return ResponseEntity.status(HttpStatus.CREATED).body(new Object() {
            public Long orderId = 1L;
            public String message = "Заказ успешно создан";
            public String status = "CREATED";
        });
    }

    /**
     * PUT /api/orders/{id} - Обновить заказ
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateOrder(@PathVariable Long id, @RequestBody Object orderData) {
        log.info("Обновление заказа с ID: {}", id);
        return ResponseEntity.ok(new Object() {
            public Long orderId = id;
            public String message = "Заказ успешно обновлен";
            public String status = "UPDATED";
        });
    }

    /**
     * DELETE /api/orders/{id} - Удалить заказ
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteOrder(@PathVariable Long id) {
        log.info("Удаление заказа с ID: {}", id);
        return ResponseEntity.noContent().build();
    }
}