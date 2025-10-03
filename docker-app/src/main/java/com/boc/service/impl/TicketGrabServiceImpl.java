package com.boc.service.impl;

import com.boc.config.Ticket12306Properties;
import com.boc.model.GrabRequest;
import com.boc.model.TicketInfo;
import com.boc.service.TicketGrabService;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.client.CookieStore;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
public class TicketGrabServiceImpl implements TicketGrabService {
    
    @Autowired
    private HttpClient httpClient;
    
    @Autowired
    private CookieStore cookieStore;
    
    @Autowired
    private Ticket12306Properties properties;
    
    private final Map<String, AtomicInteger> grabTasks = new ConcurrentHashMap<>();
    private final Map<String, Boolean> taskStatus = new ConcurrentHashMap<>();
    
    @Override
    public boolean login(GrabRequest request) {
        try {
            // 清理之前的cookie
            cookieStore.clear();
            
            // 获取登录页面
            String loginPageUrl = properties.getBaseUrl() + "/otn/login/init";
            HttpGet loginGet = new HttpGet(loginPageUrl);
            httpClient.execute(loginGet, response -> {
                log.info("访问登录页面成功");
                return null;
            });
            
            // 这里简化验证码处理，实际需要处理验证码识别
            if (!StringUtils.hasText(request.getCaptchaAnswer())) {
                log.warn("需要验证码答案");
                return false;
            }
            
            // 验证验证码
            String checkCaptchaUrl = properties.getBaseUrl() + properties.getCheckCaptchaUrl();
            HttpPost checkCaptchaPost = new HttpPost(checkCaptchaUrl);
            
            Map<String, String> captchaParams = new HashMap<>();
            captchaParams.put("answer", request.getCaptchaAnswer());
            captchaParams.put("login_site", "E");
            captchaParams.put("rand", "sjrand");
            
            StringEntity captchaEntity = new StringEntity(
                new org.json.JSONObject(captchaParams).toString(), 
                "UTF-8"
            );
            captchaEntity.setContentType("application/json");
            checkCaptchaPost.setEntity(captchaEntity);
            
            boolean captchaValid = httpClient.execute(checkCaptchaPost, response -> {
                String result = org.apache.http.util.EntityUtils.toString(response.getEntity());
                org.json.JSONObject jsonResult = new org.json.JSONObject(result);
                return "0".equals(jsonResult.getString("result_code"));
            });
            
            if (!captchaValid) {
                log.error("验证码验证失败");
                return false;
            }
            
            // 执行登录
            String loginUrl = properties.getBaseUrl() + properties.getLoginUrl();
            HttpPost loginPost = new HttpPost(loginUrl);
            
            Map<String, String> loginParams = new HashMap<>();
            loginParams.put("username", request.getUsername());
            loginParams.put("password", request.getPassword());
            loginParams.put("appid", "otn");
            
            StringEntity loginEntity = new StringEntity(
                new org.json.JSONObject(loginParams).toString(), 
                "UTF-8"
            );
            loginEntity.setContentType("application/json");
            loginPost.setEntity(loginEntity);
            
            boolean loginSuccess = httpClient.execute(loginPost, response -> {
                String result = org.apache.http.util.EntityUtils.toString(response.getEntity());
                org.json.JSONObject loginJson = new org.json.JSONObject(result);
                return loginJson.getInt("result_code") == 0;
            });
            
            if (loginSuccess) {
                log.info("用户 {} 登录成功", request.getUsername());
            } else {
                log.error("用户 {} 登录失败", request.getUsername());
            }
            
            return loginSuccess;
            
        } catch (Exception e) {
            log.error("登录过程发生异常", e);
            return false;
        }
    }
    
    @Override
    public List<TicketInfo> queryTickets(GrabRequest request) {
        try {
            String queryUrl = String.format(
                "%s%s?leftTicketDTO.train_date=%s&leftTicketDTO.from_station=%s&leftTicketDTO.to_station=%s&purpose_codes=ADULT",
                properties.getBaseUrl(), properties.getQueryUrl(), 
                request.getTrainDate(), request.getFromStation(), request.getToStation()
            );
            
            HttpGet queryGet = new HttpGet(queryUrl);
            return httpClient.execute(queryGet, response -> {
                String result = org.apache.http.util.EntityUtils.toString(response.getEntity());
                org.json.JSONObject jsonResult = new org.json.JSONObject(result);
                org.json.JSONObject data = jsonResult.getJSONObject("data");
                org.json.JSONArray resultArray = data.getJSONArray("result");
                
                List<TicketInfo> tickets = new ArrayList<>();
                for (int i = 0; i < resultArray.length(); i++) {
                    String ticketStr = resultArray.getString(i);
                    TicketInfo ticket = parseTicketInfo(ticketStr);
                    if (ticket != null) {
                        tickets.add(ticket);
                    }
                }
                return tickets;
            });
            
        } catch (Exception e) {
            log.error("查询车票失败", e);
            return Collections.emptyList();
        }
    }
    
    @Async
    @Override
    public CompletableFuture<Boolean> startGrab(GrabRequest request) {
        String taskId = UUID.randomUUID().toString();
        grabTasks.put(taskId, new AtomicInteger(0));
        taskStatus.put(taskId, true);
        
        log.info("开始抢票任务: {}", taskId);
        
        return CompletableFuture.supplyAsync(() -> {
            try {
                // 先登录
                if (!login(request)) {
                    log.error("登录失败，无法开始抢票");
                    return false;
                }
                
                Random random = new Random();
                int attempt = 0;
                
                while (attempt < properties.getMaxRetryCount() && taskStatus.get(taskId)) {
                    attempt++;
                    grabTasks.get(taskId).set(attempt);
                    
                    log.debug("抢票任务 {} 第 {} 次尝试", taskId, attempt);
                    
                    // 查询车票
                    List<TicketInfo> tickets = queryTickets(request);
                    for (TicketInfo ticket : tickets) {
                        if (request.getTrainNo().equals(ticket.getTrainNo()) && 
                            ticket.isAvailable() && 
                            hasSeat(ticket, request.getSeatType())) {
                            
                            log.info("检测到有票，开始下单...");
                            // 这里实现下单逻辑
                            if (submitOrder(ticket, request)) {
                                log.info("抢票成功！");
                                return true;
                            }
                        }
                    }
                    
                    // 随机等待
                    Thread.sleep(properties.getRetryInterval() + random.nextInt(2000));
                }
                
            } catch (Exception e) {
                log.error("抢票任务异常", e);
            } finally {
                grabTasks.remove(taskId);
                taskStatus.remove(taskId);
            }
            
            return false;
        });
    }
    
    @Override
    public void stopGrab(String taskId) {
        taskStatus.put(taskId, false);
        grabTasks.remove(taskId);
        log.info("停止抢票任务: {}", taskId);
    }
    
    @Override
    public String getGrabStatus(String taskId) {
        AtomicInteger attempts = grabTasks.get(taskId);
        if (attempts != null) {
            return String.format("任务进行中，已尝试 %d 次", attempts.get());
        }
        return "任务不存在或已完成";
    }
    
    private TicketInfo parseTicketInfo(String ticketStr) {
        try {
            String[] fields = ticketStr.split("\\|");
            if (fields.length < 30) {
                return null;
            }
            
            TicketInfo ticket = new TicketInfo();
            ticket.setSecretStr(fields[0]);
            ticket.setTrainNo(fields[3]);
            ticket.setFromStation(fields[6]);
            ticket.setToStation(fields[7]);
            ticket.setStartTime(fields[8]);
            ticket.setArriveTime(fields[9]);
            ticket.setDuration(fields[10]);
            
            // 解析座位信息
            Map<String, String> seatInfo = new HashMap<>();
            seatInfo.put("business", fields[32]);  // 商务座
            seatInfo.put("first", fields[31]);     // 一等座
            seatInfo.put("second", fields[30]);    // 二等座
            seatInfo.put("hardSeat", fields[29]);  // 硬座
            seatInfo.put("hardSleeper", fields[28]);// 硬卧
            seatInfo.put("softSleeper", fields[23]);// 软卧
            ticket.setSeatInfo(seatInfo);
            
            // 检查是否有票
            ticket.setAvailable(hasAvailableSeat(seatInfo));
            
            return ticket;
            
        } catch (Exception e) {
            log.error("解析车票信息失败", e);
            return null;
        }
    }
    
    private boolean hasAvailableSeat(Map<String, String> seatInfo) {
        return seatInfo.values().stream()
                .anyMatch(seat -> StringUtils.hasText(seat) && 
                         !"无".equals(seat) && !"".equals(seat));
    }
    
    private boolean hasSeat(TicketInfo ticket, String seatType) {
        String seatCode = getSeatCode(seatType);
        String seatCount = ticket.getSeatInfo().get(seatCode);
        return StringUtils.hasText(seatCount) && 
               !"无".equals(seatCount) && !"".equals(seatCount);
    }
    
    private String getSeatCode(String seatType) {
        switch (seatType) {
            case "商务座": return "business";
            case "一等座": return "first";
            case "二等座": return "second";
            case "硬座": return "hardSeat";
            case "硬卧": return "hardSleeper";
            case "软卧": return "softSleeper";
            default: return null;
        }
    }
    
    private boolean submitOrder(TicketInfo ticket, GrabRequest request) {
        // 实现下单逻辑
        // 这里需要调用12306的下单接口
        log.info("提交订单: {} {}", ticket.getTrainNo(), request.getSeatType());
        return true;
    }
}