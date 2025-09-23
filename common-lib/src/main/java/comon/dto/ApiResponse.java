package comon.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse{
    private String code;
    private String message;
    private long timestamp = System.currentTimeMillis();

   
}