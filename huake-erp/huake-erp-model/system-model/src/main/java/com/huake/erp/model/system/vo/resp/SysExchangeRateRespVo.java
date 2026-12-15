package com.huake.erp.model.system.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 各币别兑当前组织本位币的展示汇率。
 *
 * @author 杨海生
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel("组织本位币汇率响应")
public class SysExchangeRateRespVo {

    /**
     * 原始牌价记录主键，虚拟 CNY 行为空。
     */
    @ApiModelProperty("牌价记录id，虚拟CNY行为空")
    private Long id;

    /**
     * 系统汇率支持枚举中的币别编号，CNY 为 0。
     */
    @ApiModelProperty("币别编号")
    private Long currencyId;

    /**
     * 源币别中文名称。
     */
    @ApiModelProperty("货币中文名称")
    private String currencyNameCn;

    /**
     * 源币别英文简称。
     */
    @ApiModelProperty("货币英文简称")
    private String currencyNameEn;

    /**
     * 汇率列表展示顺序，沿用系统支持币别顺序。
     */
    @ApiModelProperty("排序")
    private Integer orderNum;

    /**
     * 一单位源币兑当前组织本位币的现汇率，保留七位小数，缺失时为空。
     */
    @ApiModelProperty("兑当前组织本位币的现汇率")
    private String closeRate;

    /**
     * 一单位源币兑当前组织本位币的昨收价，保留七位小数，缺失时为空。
     */
    @ApiModelProperty("兑当前组织本位币的昨收价")
    private String preCloseRate;

    /**
     * 两跳牌价中较早的更新时间，CNY 行使用本位币牌价时间，格式为北京时间。
     */
    @ApiModelProperty("汇率更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date rtUpdateDate;

    /**
     * 源币牌价同步日期，CNY 行使用本位币牌价同步日期，格式为北京时间。
     */
    @ApiModelProperty("数据同步日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;
}
