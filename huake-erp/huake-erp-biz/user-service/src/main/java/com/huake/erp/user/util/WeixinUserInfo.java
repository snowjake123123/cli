package com.huake.erp.user.util;

import lombok.Data;

import java.util.List;

@Data
public class WeixinUserInfo {
    private String openId;

    private String nickname;

    private Integer sex;

    private String country;

    private String province;

    private String city;

    private String headImgUrl;
    
    private List privilegeList;
}
