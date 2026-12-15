package com.huake.erp.crm.vo.resp;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 客户查询分类数据返参
 *
 * @author kimi
 * @since 2023-12-15
 **/
@Getter
@Setter
@ApiModel(value = "CrmCountReportDataVo", description = "CrmCountReportDataVo对象")
public class CrmCountReportDataVo {

    @Serial
    private static final long serialVersionUID = -1509997606280244614L;
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @TableId(value = "customer_id", type = IdType.ASSIGN_ID)
    private Long customerId;
    /**
     * 客户来源Id
     */
    @ApiModelProperty("客户来源Id")
    private Long customerSource;
    /**
     * 客户来源名称
     */
    @ApiModelProperty("客户来源名称")
    private String customerSourceName;
    /**
     * 客户来源方式
     */
    @ApiModelProperty("客户来源方式")
    private String customerSourceWay;
    /**
     * 跟进状态 (字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态")
    private String traceStatus;
    /**
     * 跟进状态名称 (字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态名称")
    private String traceStatusName;
    /**
     * 客户类型 (字典值 sys_dict_data)
     */
    @ApiModelProperty("客户类型")
    private String customerType;
    /**
     * 客户类型名称 (字典值 sys_dict_data)
     */
    @ApiModelProperty("客户类型名称")
    private String customerTypeName;

    /**
     * 业务类型名称
     */
    @ApiModelProperty("业务类型名称")
    private String businessTypeName;
    /**
     * 业务类型
     */
    @ApiModelProperty("业务类型")
    private Long businessType;
    /**
     * 区域id
     */
    @ApiModelProperty("区域id")
    private Long region;
    /**
     * 区域名称
     */
    @ApiModelProperty("区域名称")
    private String regionName;

    @ApiModelProperty("客户等级")
    private Integer customerLevel;
    /**
     * 客户等级名称
     */
    @ApiModelProperty("客户等级名称")
    private String customerLevelName;


}
