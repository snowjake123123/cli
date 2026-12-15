package com.huake.erp.model.system.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * @author jiangzc
 * @since 2024-10-16
 */

@Getter
@Setter
@ApiModel
@TableName(value = "sys_exchange_rate")
public class SysExchangeRate {


    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("id")
    private Long id;

    @TableField(value = "currency_id")
    @ApiModelProperty("币别id")
    private Long currencyId;

    @TableField(value = "currency_name_cn")
    @ApiModelProperty("货币中文名称")
    private String currencyNameCn;

    @TableField(value = "currency_name_en")
    @ApiModelProperty("货币英文简称")
    private String currencyNameEn;

    @TableField(value = "order_num")
    @ApiModelProperty("排序")
    private Integer orderNum;

    @TableField(value = "close_rate")
    @ApiModelProperty("收盘价(实时汇率)")
    private String closeRate;

    @TableField(value = "pre_close_rate")
    @ApiModelProperty("昨日收盘价")
    private String preCloseRate;

    @TableField(value = "rt_update_date")
    @ApiModelProperty("实时汇率修改日期")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date rtUpdateDate;

    @TableField(value = "update_time")
    @ApiModelProperty("数据同步时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    /**
     * 获取币别和汇率
     *
     * @return 币别和汇率
     */
    public String getCloseCurrencyNameRate() {
        return String.join(StrPool.DASHED, currencyNameEn, DateUtil.format(updateTime, DatePattern.NORM_DATE_PATTERN));
    }
}
