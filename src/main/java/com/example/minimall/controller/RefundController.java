package com.example.minimall.controller;
import com.example.minimall.dto.*;
import com.example.minimall.entity.RefundRequest;
import com.example.minimall.exception.LoginFailedException;
import com.example.minimall.service.RefundService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
public class RefundController {
    private final RefundService service;
    public RefundController(RefundService service) { this.service=service; }
    private Long userId(HttpServletRequest request) {
        var session=request.getSession(false);
        if(session==null || !(session.getAttribute("LOGIN_USER_ID") instanceof Long id))
            throw new LoginFailedException("请先登录");
        return id;
    }
    @PostMapping("/orders/{orderNo}/refunds")
    public ResponseEntity<RefundRequest> apply(@PathVariable("orderNo") String no,
            @Valid @RequestBody RefundCreateRequest body,HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.apply(no,userId(request),body));
    }
    @GetMapping("/orders/{orderNo}/refunds")
    public List<RefundRequest> history(@PathVariable("orderNo") String no,HttpServletRequest request) {
        return service.history(no,userId(request));
    }
    @GetMapping("/admin/refunds")
    public RefundPageResponse adminPage(@RequestParam(defaultValue="PENDING") String status,
            @RequestParam(defaultValue="1") int pageNum,@RequestParam(defaultValue="10") int pageSize,
            HttpServletRequest request) {
        return service.adminPage(userId(request),status,pageNum,pageSize);
    }
    @PostMapping("/admin/refunds/{id}/review")
    public RefundRequest review(@PathVariable("id") Long id,@Valid @RequestBody RefundReviewRequest body,
            HttpServletRequest request) {
        return service.review(id,userId(request),body);
    }
}
