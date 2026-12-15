package com.huake.erp.bo.vo;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.bo.dto.BoClueBaseDto;
import com.huake.erp.bo.entity.BoClueBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * @Author: rex
 * @Description: Vo
 * @Date: 2025-03-05
 */
@ApiModel("商机线索base Vo")
@Setter
@Getter
@ToString(callSuper = true)
@Accessors(chain = true)
public class BoClueBaseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5050250798772777383L;
    @ExcelProperty(value = "行号", index = 0)
    private Integer rowIndex;
    /**
     * 线索主键id
     */
    @TableId
    @ApiModelProperty(name = "clueId", value = "线索主键id")
    private Long clueId;

    /**
     * 商机线索编码
     */
    @ApiModelProperty(name = "clueType", value = "商机线索编码")
    private String clueCode;

    /**
     * 商机线索类型：1私海 2公海
     */
    @ApiModelProperty(name = "clueType", value = "商机线索类型：1私海 2公海")
    private Integer clueType;

    /**
     * 线索阶段 BoClueStageEnum
     */
    @ApiModelProperty(name = "stage", value = "线索阶段(见: BoClueStageEnum)")
    private Integer stage;

    /**
     * 跟进状态 BoClueTraceStatusEnum
     */
    @ApiModelProperty(name = "traceStatus", value = "跟进状态(见: BoClueTraceStatusEnum)")
    private Integer traceStatus;

    /**
     * 线索内容
     */
    @ApiModelProperty(name = "clueContent", value = "线索内容")
    private String clueContent;

    /**
     * 跟进时间
     */
    @ApiModelProperty(name = "lastTraceTime", value = "跟进时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date lastTraceTime;

    /**
     * 线索等级
     */
    @ApiModelProperty(name = "clueLevel", value = "线索等级")
    private Integer clueLevel;

    /**
     * 线索来源名称
     */
    @ApiModelProperty(name = "sourceName", value = "线索来源名称")
    private String sourceName;

    /**
     * 线索来源方式
     */
    @ApiModelProperty(name = "sourceType", value = "线索来源方式")
    private String sourceType;

    /**
     * 关联客户ID，允许为空
     */
    @ApiModelProperty(name = "customerId", value = "关联客户ID，允许为空")
    private Long customerId;

    /**
     * 客户名称
     */
    @ApiModelProperty(name = "customerName", value = "客户名称")
    private String customerName;

    /**
     * 客户编码
     */
    @ApiModelProperty(name = "customerCode", value = "客户编码")
    private String customerCode;

    /**
     * 客户信息
     */
    @ApiModelProperty(name = "customerListVo", value = "客户信息")
    private CrmCustomerListVo customerListVo;

    @ApiModelProperty(value = "地理区域id")
    private String regionId;

    @ApiModelProperty(value = "地理区域名称")
    private String regionName;

    @ApiModelProperty(value = "所属国家id")
    private Integer countryId;

    @ApiModelProperty(value = "所属国家")
    private String countryName;

    @ApiModelProperty(value = "所属省份|所在州id")
    private Integer provinceId;

    @ApiModelProperty(value = "所属省份|所在州")
    private String provinceName;

    /**
     * 城市
     */
    @ApiModelProperty(name = "cityId", value = "城市")
    private Integer cityId;

    /**
     * 城市
     */
    @ApiModelProperty(name = "cityName", value = "城市")
    private String cityName;

    /**
     * 联系人id
     */
    @ApiModelProperty(name = "contactId", value = "联系人id")
    private Long contactId;
    /**
     * 联系人名称
     */
    @ApiModelProperty(name = "contactName", value = "联系人名称")
    private String contactName;

    /**
     * 性别
     */
    @ApiModelProperty(name = "sex", value = "性别")
    private String sex;

    /**
     * 职务
     */
    @ApiModelProperty(name = "duty", value = "职务")
    private String duty;

    /**
     * 联系电话
     */
    @ApiModelProperty(name = "phone", value = "联系电话")
    private String phone;

    /**
     * 邮箱
     */
    @ApiModelProperty(name = "email", value = "邮箱")
    private String email;

    /**
     * 分配人
     */
    @ApiModelProperty(name = "allotBy", value = "分配人")
    private Long allotBy;

    /**
     * 分配人名称
     */
    @ApiModelProperty(name = "allotName", value = "分配人名称")
    private String allotName;

    /**
     * 所属人
     */
    @ApiModelProperty(name = "ownerBy", value = "所属人")
    private Long ownerBy;

    /**
     * 所属人名称
     */
    @ApiModelProperty(name = "ownerName", value = "所属人名称")
    private String ownerName;

    /**
     * 私海来源：0/1/2 创建、分配、领取
     */
    @ApiModelProperty(name = "privateSource", value = "私海来源：0/1/2 创建、分配、领取")
    private Integer privateSource;

    /**
     * 来源时间
     */
    @ApiModelProperty(name = "privateSourceTime", value = "来源时间")
    private Date privateSourceTime;

    /**
     * 是否删除 0未删除1已删除
     */
    @ApiModelProperty(name = "deleteFlag", value = "是否删除 0未删除1已删除")
    private Integer deleteFlag;

    /**
     * 创建人
     */
    @ApiModelProperty(name = "createBy", value = "创建人")
    private Long createBy;

    /**
     * 创建人名称
     */
    @ApiModelProperty(name = "createName", value = "创建人名称")
    private String createName;

    /**
     * 创建时间
     */
    @ApiModelProperty(name = "createTime", value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    /**
     * 所属人
     */
    @ApiModelProperty(name = "updateBy", value = "所属人")
    private Long updateBy;

    /**
     * 创建时间
     */
    @ApiModelProperty(name = "updateTime", value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    /**
     * 组织id
     */
    @ApiModelProperty(name = "orgId", value = "组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty(name = "tenantId", value = "租户id")
    private Long tenantId;
    /**
     * 批量操作id数组
     */
    @ApiModelProperty(name = "tenantId", value = "批量操作id数组")
    private Long[] clueIds;
    /**
     * 是否领取客户判断
     */
    @ApiModelProperty(name = "tenantId", value = "是否领取客户判断")
    private boolean checkCustomer;
    /**
     * 联系方式详情集合
     */
    @ApiModelProperty("联系方式详情集合")
    private List<BoClueContactTypeValueVo> contactTypeList = CollUtil.newArrayList();

    /**
     * 未跟进天数
     */
    @ApiModelProperty(name = "followUpDays", value = "未跟进天数")
    private Long followUpDays;

    /**
     * 最新跟进内容
     */
    @ApiModelProperty(name = "releaseReplyContent", value = "最新跟进内容")
    private String releaseReplyContent;


    @ApiModelProperty(value = "释放时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date releasedTime;

    @ApiModelProperty(value = "客户是否已建档")
    private Boolean filingCustomer;

    /**
     * bo_clue_operate_record日志表id
     */
    @ApiModelProperty(name = "operateRecordId", value = "bo_clue_operate_record日志表id")
    private Long operateRecordId;

    /**
     * entity 转 vo
     *
     * @param entity
     * @return vo
     */
    public static BoClueBaseVo fromEntity(BoClueBase entity) {
        BoClueBaseVo vo = new BoClueBaseVo();
        BeanUtil.copyProperties(entity, vo);
        return vo;
    }

    public BoClueBaseDto toDto() {
        BoClueBaseDto dto = new BoClueBaseDto();
        BeanUtil.copyProperties(this, dto);
        return dto;
    }
}
