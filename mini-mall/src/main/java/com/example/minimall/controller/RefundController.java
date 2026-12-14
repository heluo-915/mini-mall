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
    // 通过构造方法初始化RefundController，并注入所需依赖
    public RefundController(RefundService service) { this.service=service; }
    // 读取当前会话中的登录用户编号
    private Long userId(HttpServletRequest request) {
        var session=request.getSession(false);
        if(session==null || !(session.getAttribute("LOGIN_USER_ID") instanceof Long id))
            throw new LoginFailedException("请先登录");
        return id;
    }
    // 为当前用户的已支付订单提交整单退款申请
    @PostMapping("/orders/{orderNo}/refunds")
    public ResponseEntity<RefundRequest> apply(@PathVariable("orderNo") String no, @Valid @RequestBody RefundCreateRequest body,HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.apply(no,userId(request),body));
    }
    // 查询当前用户指定订单的退款申请历史
    @GetMapping("/orders/{orderNo}/refunds")
    public List<RefundRequest> history(@PathVariable("orderNo") String no,HttpServletRequest request) {
        return service.history(no,userId(request));
    }
    // 按状态和分页条件查询管理员可见的退款申请
    @GetMapping("/admin/refunds")
    public RefundPageResponse adminPage(@RequestParam(defaultValue="PENDING") String status,
            @RequestParam(defaultValue="1") int pageNum,@RequestParam(defaultValue="10") int pageSize,
            HttpServletRequest request) {
        return service.adminPage(userId(request),status,pageNum,pageSize);
    }
    // 提交管理员退款审核或已同意申请的模拟退款重试
    @PostMapping("/admin/refunds/{id}/review")
    public RefundRequest review(@PathVariable("id") Long id,@Valid @RequestBody RefundReviewRequest body,
            HttpServletRequest request) {
        return service.review(id,userId(request),body);
    }
}
