package com.huake.erp.fms.vo.resp;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 收款认领公告列表
 *
 * @author kimi
 * @since 2023-05-27
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "FmsCollectionClaimPublishListVo", description = "收款认领公告列表")
public class FmsCollectionClaimPublishListVo {
    /**
     * 主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long orderId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String orderCode;
    /**
     * 到账日期
     */
    @ApiModelProperty("到账日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiveDate;
    /**
     * 到账金额
     */
    @ApiModelProperty("到账金额")
    private BigDecimal arrivalAmount;
    /**
     * 到账币别名称
     */
    @ApiModelProperty("到账币别名称")
    private String currencyName;
    /**
     * 付款国家名称
     */
    @ApiModelProperty("付款国家名称")
    private String paymentCountryName;
    /**
     * 收款账户
     */
    @ApiModelProperty("收款账户")
    private String accountName;

}
