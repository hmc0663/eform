package com.boc.service;

import com.boc.model.GrabRequest;
import com.boc.model.TicketInfo;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface TicketGrabService {
    
    /**
     * 登录12306
     */
    boolean login(GrabRequest request);
    
    /**
     * 查询车票
     */
    List<TicketInfo> queryTickets(GrabRequest request);
    
    /**
     * 开始抢票
     */
    CompletableFuture<Boolean> startGrab(GrabRequest request);
    
    /**
     * 停止抢票
     */
    void stopGrab(String taskId);
    
    /**
     * 获取抢票状态
     */
    String getGrabStatus(String taskId);
}