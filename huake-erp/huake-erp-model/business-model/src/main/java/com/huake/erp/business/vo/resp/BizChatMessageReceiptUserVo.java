package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 消息阅读人员明细。
 */
@Getter
@Setter
public class BizChatMessageReceiptUserVo {

    private Long userId;

    private String userName;

    private String userEnName;

    private String userAvatar;

    private Boolean read;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date readTime;
}
