package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.base.vo.BaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 基础资料(SysBaseDataPageVo)详情页
 *
 * @author kimi
 * @since 2022-12-20
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysBaseDataPageVo", description = "基础资料-详情页")
public class SysBaseDataPageVo extends BaseVo {

    private static final long serialVersionUID = 5638684838588094252L;

    /**
     * 基础资料id
     */
    @ApiModelProperty("基础资料id")
    private Long baseDataId;
    /**
     * 编码
     */
    @ApiModelProperty("编码")
    private String baseDataCode;
    /**
     * 英文名称
     */
    @ApiModelProperty("英文名称")
    private String enName;
    /**
     * 中文名称
     */
    @ApiModelProperty("中文名称")
    private String cnName;
    /**
     * 货币符号
     */
    @ApiModelProperty("货币符号")
    private String currencySymbol;
    /**
     * 税率
     */
    @ApiModelProperty("税率")
    private BigDecimal taxRate;
    /**
     * 税率
     */
    @ApiModelProperty("税率详情")
    private String taxRateDetail;
    /**
     * 基础资料类型
     */
    @ApiModelProperty("基础资料类型")
    private String baseDataType;
    /**
     * 航线
     */
    @ApiModelProperty("航线")
    private String airLine;

    /**
     * 启用禁用状态
     */
    @ApiModelProperty("启用禁用状态")
    private Integer status;
    private Integer sort;

    @ApiModelProperty("是否系统内置")
    private Boolean isBuildIn;

    @ApiModelProperty("国家id")
    private Long countryId;

    @ApiModelProperty("国家名称")
    private String countryName;

    @ApiModelProperty("缩写")
    private String abbreviation;

    @ApiModelProperty("应用单据")
    private String useBillName;
    private String useBill;

}

