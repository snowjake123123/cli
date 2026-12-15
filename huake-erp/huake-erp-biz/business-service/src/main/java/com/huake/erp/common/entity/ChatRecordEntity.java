package com.huake.erp.common.entity;


import lombok.Data;

import java.util.Date;

@Data
public class ChatRecordEntity {
    private Long id;
    private String messageId;
    private Long accountId;
    private String chatId;
    private Integer ack;
    private String author;
    private String body;
    private String type;
    private Boolean fromMe;
    private String fromId;
    private String toId;
    private Long timestamp;
    private Date messageTime;
    private String contactName;
    private String customerName;
    private String whatsappNumber;
}
