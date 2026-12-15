package com.huake.erp.user.entity;

import cn.hutool.core.text.CharSequenceUtil;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class IpLocation implements Serializable {

    @Serial
    private static final long serialVersionUID = -7626876504782790102L;

    @ApiModelProperty("ip地址")
    private String ip;

    @ApiModelProperty("国家")
    private String country;

    @ApiModelProperty("省")
    private String province;

    @ApiModelProperty("市")
    private String city;

    @ApiModelProperty("服务商")
    private String isp;

    /**
     * 省市信息是否可信：仅本地 ip2region 权威库直接给出省市时为 true；
     * 来自外部兜底定位服务（百度地图 IP 定位）或本地库无省市时均为 false。
     * false 时省市只用于记录展示，不得参与登录常用地风控比对。
     */
    @ApiModelProperty("省市信息是否可信（本地权威库给出省市时为true）")
    private boolean provinceCityReliable;
    
    @ApiModelProperty("区域id-城市id")
    private Long areaId;
    
    @ApiModelProperty("区域名称- 表中name，英文名")
    private String name;

    public String getIp() {
        return CharSequenceUtil.blankToDefault(ip, "");
    }

    public String getCountry() {
        return CharSequenceUtil.blankToDefault(country, "");
    }

    public String getProvince() {
        return CharSequenceUtil.blankToDefault(province, "");
    }

    public String getCity() {
        return CharSequenceUtil.blankToDefault(city, "");
    }

    public String getIsp() {
        return CharSequenceUtil.blankToDefault(isp, "");
    }

    public boolean isProvinceCityReliable() {
        return provinceCityReliable;
    }

    public void setProvinceCityReliable(boolean provinceCityReliable) {
        this.provinceCityReliable = provinceCityReliable;
    }
}
