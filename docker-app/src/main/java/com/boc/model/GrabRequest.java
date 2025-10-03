package com.boc.model;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import java.time.LocalDate;

@Data
public class GrabRequest {
    @NotBlank(message = "用户名不能为空")
    private String username;
    
    @NotBlank(message = "密码不能为空")
    private String password;
    
    @NotBlank(message = "出发站不能为空")
    private String fromStation;
    
    @NotBlank(message = "到达站不能为空")
    private String toStation;
    
    @NotBlank(message = "乘车日期不能为空")
    private String trainDate;
    
    @NotBlank(message = "车次不能为空")
    private String trainNo;
    
    @NotBlank(message = "座位类型不能为空")
    private String seatType;
    
    private String captchaAnswer;
}

