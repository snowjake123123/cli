package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.Date;

/**
 * 客户联系记录信息表
 *
 * @author heyangyang
 * @since 2023-04-10
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("crm_contact_record")
@ApiModel(value = "CrmContactRecord对象", description = "客户联系记录信息表")
public class CrmContactRecord extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
     * 联系记录id
     */
    @ApiModelProperty(value = "联系记录id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.CrmContactRecord.recordId}")
    @TableId(value = "record_id", type = IdType.ASSIGN_ID)
    private Long recordId;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    @NotNull(message = "{NotNull.CrmContactRecord.customerId}")
    @TableField("customer_id")
    private Long customerId;

    /**
     * 记录主题
     */
    @ApiModelProperty(value = "记录主题")
    @Size(max = 500, message = "{Size.CrmContactRecord.recordTheme}")
    @TableField("record_theme")
    private String recordTheme;

    /**
     * 联系人id
     */
    @ApiModelProperty(value = "联系人id")
    @TableField("contact_id")
    private Long contactId;

    /**
     * 联系方式; 取辅助资料-联系方式
     */
    @ApiModelProperty(value = "联系方式; 取辅助资料-联系方式")
    @TableField("contact_type")
    private Long contactType;

    /**
     * 联系方式类型名称
     */
    @ApiModelProperty(value = "联系方式类型名称")
    @TableField("contact_type_name")
    private String contactTypeName;

    /**
     * 联系ID(联系方式的具体值)
     */
    @ApiModelProperty(value = "联系ID(联系方式的具体值)")
    @Size(max = 100, message = "{Size.CrmContactRecord.contactNum}")
    @TableField("contact_num")
    private String contactNum;

    /**
     * 跟进方式;调取辅助资料
     */
    @ApiModelProperty(value = "跟进方式id")
    @TableField("follow_up_mode_id")
    private Long followUpModeId;

    /**
     * 跟进方式名称
     */
    @ApiModelProperty(value = "跟进方式名称")
    @TableField("follow_up_mode_name")
    private String followUpModeName;

    /**
     * 是否包含附件
     */
    @ApiModelProperty("是否包含附件")
    private Boolean hasAttachment;

    /**
     * 联系方向;1:进，2:出
     */
    @ApiModelProperty(value = "联系方向;1:进，2:出")
    @Range(min = 1, max = 2, message = "{Range.CrmContactRecord.isInto}")
    @TableField("is_into")
    private Integer isInto;

    @ApiModelProperty("红旗标志")
    private Boolean redFlag = false;

    /**
     * 开始时间;打开页面时的当前时间
     */
    @ApiModelProperty(value = "开始时间;打开页面时的当前时间 时间格式：yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("start_time")
    private Date startTime;

    /**
     * 结束时间
     */
    @ApiModelProperty(value = "结束时间 时间格式：yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("end_time")
    private Date endTime;

    /**
     * 跟进内容
     */
    @ApiModelProperty(value = "跟进内容")
    @TableField("content")
    private String content;

    /**
     * 联系人姓名
     */
    @ApiModelProperty(value = "联系人姓名")
    @TableField("contact_name")
    private String contactName;

    /**
     * 创建人姓名
     */
    @ApiModelProperty(value = "创建人姓名")
    @TableField("create_name")
    private String createName;

}
