package com.example.userservice.controller;

import com.example.userservice.dto.UserDto;
import com.example.userservice.service.UserService;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.hateoas.CollectionModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Users", description = "API для управления пользователями")
public class UserController {

    private final UserService service;

    /**
     * GET /api/users - Получить всех пользователей
     * С Circuit Breaker для защиты от падения сервиса
     */
    @GetMapping
    @CircuitBreaker(name = "user-service-cb", fallbackMethod = "getAllUsersFallback")
    @Operation(summary = "Получить всех пользователей",
            description = "Возвращает список всех пользователей с HATEOAS ссылками")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Список пользователей получен успешно"),
            @ApiResponse(responseCode = "503", description = "Сервис недоступен (fallback ответ)")
    })
    public ResponseEntity<CollectionModel<UserDto>> getAll() {
        log.info("Получение всех пользователей");
        List<UserDto> users = service.findAll();

        // Добавляем HATEOAS ссылки к каждому пользователю
        users.forEach(user -> user.add(
                linkTo(methodOn(UserController.class).getById(user.getId())).withSelfRel()
        ));

        // Создаем CollectionModel с HATEOAS ссылками
        CollectionModel<UserDto> collectionModel = CollectionModel.of(users,
                linkTo(methodOn(UserController.class).getAll()).withSelfRel(),
                linkTo(methodOn(UserController.class).getAll()).withRel("users")
        );

        return ResponseEntity.ok(collectionModel);
    }

    /**
     * Fallback метод для getAll() в случае отказа
     */
    public ResponseEntity<CollectionModel<UserDto>> getAllUsersFallback(Exception e) {
        log.warn("Circuit breaker активирован для getAll(). Возвращаем пустой список");
        CollectionModel<UserDto> emptyCollection = CollectionModel.of(List.of(),
                linkTo(methodOn(UserController.class).getAll()).withSelfRel()
        );
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(emptyCollection);
    }

    /**
     * GET /api/users/{id} - Получить пользователя по ID
     */
    @GetMapping("/{id}")
    @CircuitBreaker(name = "user-service-cb", fallbackMethod = "getUserByIdFallback")
    @Operation(summary = "Получить пользователя по ID",
            description = "Возвращает пользователя с указанным ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Пользователь найден"),
            @ApiResponse(responseCode = "500", description = "Пользователь не найден"),
            @ApiResponse(responseCode = "503", description = "Сервис недоступен (fallback ответ)")
    })
    public ResponseEntity<UserDto> getById(
            @Parameter(description = "ID пользователя", example = "1")
            @PathVariable Long id) {
        log.info("Получение пользователя с ID: {}", id);
        UserDto user = service.findById(id);

        // Добавляем HATEOAS ссылки
        user.add(linkTo(methodOn(UserController.class).getById(id)).withSelfRel());
        user.add(linkTo(methodOn(UserController.class).getAll()).withRel("all-users"));
        user.add(linkTo(methodOn(UserController.class).update(id, null)).withRel("update"));
        user.add(linkTo(methodOn(UserController.class).delete(id)).withRel("delete"));

        return ResponseEntity.ok(user);
    }

    /**
     * Fallback метод для getById() в случае отказа
     */
    public ResponseEntity<UserDto> getUserByIdFallback(Long id, Exception e) {
        log.warn("Circuit breaker активирован для getById({}). Сервис недоступен", id);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
    }

    /**
     * POST /api/users - Создать нового пользователя
     */
    @PostMapping
    @CircuitBreaker(name = "user-service-cb", fallbackMethod = "createUserFallback")
    @Operation(summary = "Создать нового пользователя",
            description = "Создает нового пользователя в системе")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Пользователь успешно создан"),
            @ApiResponse(responseCode = "503", description = "Сервис недоступен (fallback ответ)")
    })
    public ResponseEntity<UserDto> create(
            @Parameter(description = "Данные пользователя")
            @RequestBody UserDto dto) {
        log.info("Создание пользователя: {}", dto.getUsername());
        UserDto createdUser = service.create(dto);

        // Добавляем HATEOAS ссылки
        createdUser.add(linkTo(methodOn(UserController.class).getById(createdUser.getId())).withSelfRel());
        createdUser.add(linkTo(methodOn(UserController.class).getAll()).withRel("all-users"));

        return ResponseEntity.status(HttpStatus.CREATED).body(createdUser);
    }

    /**
     * Fallback метод для create() в случае отказа
     */
    public ResponseEntity<UserDto> createUserFallback(UserDto dto, Exception e) {
        log.warn("Circuit breaker активирован для create(). Сервис недоступен");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
    }

    /**
     * PUT /api/users/{id} - Обновить пользователя
     */
    @PutMapping("/{id}")
    @CircuitBreaker(name = "user-service-cb", fallbackMethod = "updateUserFallback")
    @Operation(summary = "Обновить пользователя",
            description = "Обновляет существующего пользователя")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Пользователь успешно обновлен"),
            @ApiResponse(responseCode = "503", description = "Сервис недоступен (fallback ответ)")
    })
    public ResponseEntity<UserDto> update(
            @Parameter(description = "ID пользователя", example = "1")
            @PathVariable Long id,
            @Parameter(description = "Обновленные данные пользователя")
            @RequestBody UserDto dto) {
        log.info("Обновление пользователя с ID: {}", id);
        UserDto updatedUser = service.update(id, dto);

        // Добавляем HATEOAS ссылки
        updatedUser.add(linkTo(methodOn(UserController.class).getById(id)).withSelfRel());
        updatedUser.add(linkTo(methodOn(UserController.class).getAll()).withRel("all-users"));
        updatedUser.add(linkTo(methodOn(UserController.class).delete(id)).withRel("delete"));

        return ResponseEntity.ok(updatedUser);
    }

    /**
     * Fallback метод для update() в случае отказа
     */
    public ResponseEntity<UserDto> updateUserFallback(Long id, UserDto dto, Exception e) {
        log.warn("Circuit breaker активирован для update({}). Сервис недоступен", id);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
    }

    /**
     * DELETE /api/users/{id} - Удалить пользователя
     */
    @DeleteMapping("/{id}")
    @CircuitBreaker(name = "user-service-cb", fallbackMethod = "deleteUserFallback")
    @Operation(summary = "Удалить пользователя",
            description = "Удаляет пользователя с указанным ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Пользователь успешно удален"),
            @ApiResponse(responseCode = "503", description = "Сервис недоступен (fallback ответ)")
    })
    public ResponseEntity<Void> delete(
            @Parameter(description = "ID пользователя", example = "1")
            @PathVariable Long id) {
        log.info("Удаление пользователя с ID: {}", id);
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Fallback метод для delete() в случае отказа
     */
    public ResponseEntity<Void> deleteUserFallback(Long id, Exception e) {
        log.warn("Circuit breaker активирован для delete({}). Сервис недоступен", id);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
    }
}