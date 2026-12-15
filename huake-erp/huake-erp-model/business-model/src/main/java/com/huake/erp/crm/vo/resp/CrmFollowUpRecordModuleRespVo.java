package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 跟进记录分页返回数据
 *
 * @author heyangyang
 * @since 2023-04-13
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmFollowUpRecordModuleRespVo", description = "CrmFollowUpRecordModuleRespVo")
@NoArgsConstructor
@AllArgsConstructor
public class CrmFollowUpRecordModuleRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long id;

    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;

    /**
     * 主题
     */
    @ApiModelProperty("主题")
    private String subject;

    /**
     * 记录类型；0:查询全部 1：邮件记录，2：联系记录 3: 指导建议
     */
    @ApiModelProperty("记录类型；1：邮件记录，2：联系记录")
    private Integer recordType;

    /**
     * 跟进方式 客户跟进方式 + 邮件跟进
     */
    @ApiModelProperty("跟进方式 客户跟进方式 + 邮件跟进")
    private String followUpModeName;

    /**
     * 跟进来源 客户跟进方式 + 邮件跟进
     */
    @ApiModelProperty("跟进来源 0 工作邮箱 1 专用邮箱 2 团队邮箱 3 个人邮箱 + 联系记录的跟进来源")
    private String contactTypeName;

    /**
     * 联系方向;1:进，2:出
     */
    @ApiModelProperty(value = "联系方向;1:进，2:出")
    private Integer isInto;

    /**
     * 跟进人(创建人)
     */
    @ApiModelProperty("跟进人(创建人)")
    private String followUpName;

    /**
     * 所属部门
     */
    @ApiModelProperty("所属部门")
    private String deptName;

    /**
     * 创建时间
     */
    @ApiModelProperty("跟进时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date createTime;

    /**
     * 创建人
     */
    @ApiModelProperty("创建人")
    private Long createBy;

    /**
     * 联系人
     */
    @ApiModelProperty("联系人")
    private String contactName;

    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;

    /**
     * 客户编码
     */
    @ApiModelProperty("客户编码")
    private String customerCode;

    /**
     * 客户状态
     */
    @ApiModelProperty("客户状态：0:常规状态1:公海池2:客户池3:黑名单")
    private Integer customerStatus;

    /**
     * 国家
     */
    @ApiModelProperty("国家")
    private String countryName;

    /**
     * 分管人
     */
    @ApiModelProperty("分管人")
    private String chargeUserName;

    /**
     * 客户成交状态 未成交 0, 已成交 1
     */
    @ApiModelProperty("客户成交状态 未成交 0, 已成交 1")
    private String dealStatus;

    /**
     * 成交状态名称 (字典值 sys_dict_data)
     */
    @ApiModelProperty("成交状态名称")
    private String dealStatusName;

    /**
     * 客户来源
     */
    @ApiModelProperty("客户来源名称")
    private String customerSourceName;

    /**
     * 跟进状态(字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态 取值接口：/dict/data/type/crm_follow_up_status")
    private String traceStatus;

    /**
     * 跟进状态(字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态名称")
    private String traceStatusName;

    /**
     * 客户等级 1、一级 2、二级 3、三级 4、四级 5、5级
     */
    @ApiModelProperty("客户等级")
    private Integer customerLevel;

    /**
     * 客户类型名称
     */
    @ApiModelProperty("客户类型名称")
    private String customerTypeName;

    /**
     * 业务类型名称
     */
    @ApiModelProperty("业务类型")
    private String businessTypeName;

}
