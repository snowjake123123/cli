package com.huake.erp.user.vo.resp;

import lombok.Data;

import java.util.Date;

// 第三方登录绑定状态VO
@Data
public class ThirdLoginBindStatusVo {
    private Long userId;
    private Boolean bound;
    private Integer loginType;
    private String identifier;
    private Date bindTime;
}

