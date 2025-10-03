package com.boc.model;
@Data
public class TicketInfo {
    private String secretStr;
    private String trainNo;
    private String fromStation;
    private String toStation;
    private String startTime;
    private String arriveTime;
    private String duration;
    private Map<String, String> seatInfo;
    private boolean available;
}

