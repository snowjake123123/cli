package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * (BizExchangeRate)实体类
 *
 * @author sunxk
 * @since 2023-03-14
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "biz_exchange_rate")
@ApiModel(value = "BizExchangeRate", description = "汇率信息表")
public class BizExchangeRate implements Serializable {

    @Serial
    private static final long serialVersionUID = -59833586191993763L;

    @TableId
    @ApiModelProperty("id")
    private Long id;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty(value = "货币中文名称")
    private String currencyNameCn;

    @ApiModelProperty(value = "货币英文简称")
    private String currencyNameEn;

    // 指银行买入客户手中的外币现汇的价格，在客户将所持有的外币现汇兑换为人民币（结汇）时使用
    @ApiModelProperty(value = "现汇买入")
    private BigDecimal spotBuy;

    // 指银行买入客户手中的外币现钞的价格，在客户将所持有的外币现钞兑换为人民币（结汇）时使用。
    @ApiModelProperty(value = "现金买入")
    private BigDecimal cashBuy;

    // 现汇卖出价：指银行卖出外币现汇给客户的价格，在客户将所持有的人民币兑换为外币现汇（售汇）时使用。
    @ApiModelProperty(value = "现汇卖出")
    private BigDecimal spotSell;

    // 指银行卖出外币现钞给客户的价格，在客户将所持有的人民币兑换为外币现钞（售汇）时使用。
    @ApiModelProperty(value = "现金卖出")
    private BigDecimal cashSell;

    @ApiModelProperty(value = "更新日期")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateDate;

    @ApiModelProperty(value = "汇率")
    private String exchangeRate;

    @ApiModelProperty(value = "顺序号")
    private Integer orderNum;


}

