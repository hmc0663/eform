package com.boc.controller;

import com.boc.model.ApiResponse;
import com.boc.model.GrabRequest;
import com.boc.model.TicketInfo;
import com.boc.service.TicketGrabService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/ticket")
public class TicketController {
    
    @Autowired
    private TicketGrabService ticketGrabService;
    
    @PostMapping("/query")
    public ApiResponse<List<TicketInfo>> queryTickets(@Valid @RequestBody GrabRequest request) {
        try {
            List<TicketInfo> tickets = ticketGrabService.queryTickets(request);
            return ApiResponse.success(tickets);
        } catch (Exception e) {
            log.error("查询车票失败", e);
            return ApiResponse.error("查询车票失败: " + e.getMessage());
        }
    }
    
    @PostMapping("/grab/start")
    public ApiResponse<String> startGrab(@Valid @RequestBody GrabRequest request) {
        try {
            CompletableFuture<Boolean> future = ticketGrabService.startGrab(request);
            return ApiResponse.success("抢票任务已启动");
        } catch (Exception e) {
            log.error("启动抢票失败", e);
            return ApiResponse.error("启动抢票失败: " + e.getMessage());
        }
    }
    
    @PostMapping("/grab/stop/{taskId}")
    public ApiResponse<String> stopGrab(@PathVariable String taskId) {
        try {
            ticketGrabService.stopGrab(taskId);
            return ApiResponse.success("抢票任务已停止");
        } catch (Exception e) {
            log.error("停止抢票失败", e);
            return ApiResponse.error("停止抢票失败: " + e.getMessage());
        }
    }
    
    @GetMapping("/grab/status/{taskId}")
    public ApiResponse<String> getGrabStatus(@PathVariable String taskId) {
        try {
            String status = ticketGrabService.getGrabStatus(taskId);
            return ApiResponse.success(status);
        } catch (Exception e) {
            log.error("获取任务状态失败", e);
            return ApiResponse.error("获取任务状态失败: " + e.getMessage());
        }
    }
    
    @PostMapping("/login")
    public ApiResponse<Boolean> login(@Valid @RequestBody GrabRequest request) {
        try {
            boolean success = ticketGrabService.login(request);
            return ApiResponse.success(success);
        } catch (Exception e) {
            log.error("登录失败", e);
            return ApiResponse.error("登录失败: " + e.getMessage());
        }
    }
}