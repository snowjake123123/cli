package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.crm.enums.RecycleTypeEnum;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;


/**
 * crm_customer_base
 *
 * @author heyangyang
 * @since 2022-11-30
 */
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Getter
@Setter
@TableName("crm_customer_base")
public class CrmCustomerBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @TableId(value = "customer_id", type = IdType.ASSIGN_ID)
    private Long customerId;
    /**
     * 客户编码
     */
    @ApiModelProperty("客户编码")
    private String customerCode;
    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;
    /**
     * 客户简称
     */
    @ApiModelProperty("客户简称")
    private String customerShortName;
    /**
     * 成交状态(字典值 sys_dict_data)
     */
    @ApiModelProperty("成交状态 取接口匹配值")
    private String dealStatus;
    /**
     * 跟进状态(字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态 辅助资料 ")
    private Long traceStatus;
    /**
     * 跟进状态(字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态 辅助资料 ")
    private String traceStatusName;
    /**
     * 客户状态：0:私海客户1:公海客户2:静默客户3:黑名单
     */
    @ApiModelProperty("客户状态：0:私海客户1:公海客户2:静默客户3:黑名单")
    private Integer customerStatus;
    /**
     * 客户等级 1、一级 2、二级 3、三级 4、四级 5、5级
     */
    @ApiModelProperty("客户等级")
    private Integer customerLevel;
    /**
     * 客户来源
     */
    @ApiModelProperty("客户来源")
    private Long customerSource;

    @ApiModelProperty("客户来源名称")
    private String customerSourceName;

    @ApiModelProperty("客户来源方式")
    private String customerSourceType;

    /**
     * 客户类型(字典值 sys_dict_data)
     */
    @ApiModelProperty("客户类型 取接口匹配值")
    private String customerType;

    @ApiModelProperty("客户类型名称")
    private String customerTypeName;
    /**
     * 联系时间
     */
    @ApiModelProperty("联系时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contactTime;

    /**
     * 成交时间
     */
    @ApiModelProperty("成交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date dealTime;

    /**
     * 删除日期
     */
    @ApiModelProperty("删除日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deleteDate;

    /**
     * 业务类型
     */
    @ApiModelProperty("业务类型")
    private Long businessType;

    @ApiModelProperty("业务类型名称")
    private String businessTypeName;

    /**
     * 回收站类型：0 正常数据 1 回收站数据
     */
    @ApiModelProperty("回收站类型：0 正常数据 1 回收站数据 2 合并的回收站数据,不能被删除")
    private Integer recycleType;

    /**
     * 客户档案完善率
     */
    @ApiModelProperty("客户档案完善率")
    private BigDecimal customerCompletionRate;

    /**
     * 组织id
     */
    @ApiModelProperty("组织Id")
    private Long orgId;

    /**
     * 释放原因
     */
    @TableField(exist = false)
    private String followedUpReason;

    @ApiModelProperty("来源：0 新增 1 导入")
    private Integer source;

    @ApiModelProperty("跟单员")
    private String merchandiser;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("是否监管客户:0：非监管 1：监管")
    private Boolean hasSupervise;

    @ApiModelProperty("是否红旗客户：0：非红旗客户 1:红旗客户")
    private Boolean hasRed;

    @ApiModelProperty("客户身份:0：新客户 1：老客户")
    private Integer customerIdentity;
    /**
     * 星级标签Code(字典值 sys_dict_data)
     */
    @ApiModelProperty("星级标签Code")
    private Integer starLevel;

    @ApiModelProperty("星级标签名称")
    private String starLevelName;

    /**
     * 是否回收站数据
     */
    public Boolean isRecycle() {
        return RecycleTypeEnum.RECYCLE.getType().equals(recycleType) || RecycleTypeEnum.RECYCLE_CANNOT_RECOVER.getType().equals(recycleType);
    }
}
