package com.huake.erp.bo.dto;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.bo.entity.BoClueBase;
import com.huake.erp.bo.entity.BoClueContactTypeValue;
import com.huake.erp.bo.vo.BoClueContactTypeValueVo;
import com.huake.erp.model.base.annotation.FieldComparison;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static com.huake.erp.model.base.constants.CommonCachePrefix.SEPARATOR;

/**
 * @Author: rex
 * @Description: Dto
 * @Date: 2025-03-05
 */
@ApiModel("商机线索base Dto")
@Setter
@Getter
@ToString(callSuper = true)
@Accessors(chain = true)
public class BoClueBaseDto implements Serializable {

    @Serial
    private static final long serialVersionUID = -6358973454678285590L;

    /**
     * 线索主键id
     */
    @TableId
    @ApiModelProperty(name = "clueId", value = "线索主键id")
    private Long clueId;

    /**
     * 商机线索编号
     */
    @ApiModelProperty(name = "clueCode", value = "商机线索编号")
    private String clueCode;
    /**
     * 商机线索类型：1私海 2公海
     */
    @ApiModelProperty(name = "clueType", value = "商机线索类型：1私海 2公海")
    private Integer clueType;

    /**
     * 线索阶段 BoClueStageEnum
     */
    @FieldComparison(valueName = "线索阶段" + SEPARATOR + NumberConstants.ZERO)
    @ApiModelProperty(name = "stage", value = "线索阶段(见: BoClueStageEnum)")
    private Integer stage;

    /**
     * 跟进状态 BoClueTraceStatusEnum
     */
    @FieldComparison(valueName = "跟进状态" + SEPARATOR + NumberConstants.ONE)
    @ApiModelProperty(name = "traceStatus", value = "跟进状态(见: BoClueTraceStatusEnum)")
    private Integer traceStatus;

    /**
     * 线索内容
     */
    @FieldComparison(valueName = "线索内容")
    @ApiModelProperty(name = "clueContent", value = "线索内容")
    private String clueContent;

    /**
     * 跟进时间
     */
    @ApiModelProperty(name = "lastTraceTime", value = "跟进时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastTraceTime;

    /**
     * 线索等级
     */
    @FieldComparison(valueName = "线索等级" + SEPARATOR + NumberConstants.TWO)
    @ApiModelProperty(name = "clueLevel", value = "线索等级")
    private Integer clueLevel;

    /**
     * 线索来源名称
     */
    @FieldComparison(valueName = "线索来源")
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
    @FieldComparison(valueName = "客户名称")
    @ApiModelProperty(name = "customerName", value = "客户名称")
    private String customerName;

    /**
     * 客户编码
     */
    @ApiModelProperty(name = "customerCode", value = "客户编码")
    private String customerCode;

    @ApiModelProperty(value = "地理区域id")
    private String regionId;

    @ApiModelProperty(value = "地理区域名称")
    private String regionName;

    @ApiModelProperty(value = "所属国家id")
    private Integer countryId;

    @FieldComparison(valueName = "国家")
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
    @FieldComparison(valueName = "城市")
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
    @FieldComparison(valueName = "联系人")
    @ApiModelProperty(name = "contactName", value = "联系人名称")
    private String contactName;

    /**
     * 性别
     */
    @FieldComparison(valueName = "性别" + SEPARATOR + NumberConstants.THREE)
    @ApiModelProperty(name = "sex", value = "性别")
    private String sex;

    /**
     * 职务
     */
    @FieldComparison(valueName = "职务")
    @ApiModelProperty(name = "duty", value = "职务")
    private String duty;

    /**
     * 联系电话
     */
    @FieldComparison(valueName = "联系电话")
    @ApiModelProperty(name = "phone", value = "联系电话")
    private String phone;

    /**
     * 邮箱
     */
    @FieldComparison(valueName = "邮箱")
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
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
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
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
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
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    /**
     * 租户id
     */
    @ApiModelProperty(name = "tenantId", value = "租户id")
    private Long tenantId;

    /**
     * 联系方式详情集合
     */
    @ApiModelProperty("联系方式详情集合")
    private List<BoClueContactTypeValue> contactTypeList = CollUtil.newArrayList();

    /**
     * 文件信息
     */
    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;
    /**
     * 排除线索id
     */
    @ApiModelProperty(value = "排除线索id", hidden = true)
    private List<Long> excludeClueIds;
    /**
     * 重复字段(用于判重查询)
     */
    @ApiModelProperty(value = "重复字段", hidden = true)
    private Map<String, Object> duplicationFields;
    /**
     * 判重时间(用于判重查询)
     */
    @ApiModelProperty(value = "判重时间", hidden = true)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date duplicationTime;

    /**
     * 是否需要跟新客户联系人信息
     */
    @ApiModelProperty("是否需要跟新客户联系人信息")
    private Boolean updateContact;

    /**
     * bo_clue_operate_record日志表id
     */
    @ApiModelProperty(name = "operateRecordId", value = "bo_clue_operate_record日志表id")
    private Long operateRecordId;

    /**
     * dto 转 entity
     *
     * @return entity
     */
    public BoClueBase toEntity() {
        BoClueBase entity = new BoClueBase();
        BeanUtil.copyProperties(this, entity);
        return entity;
    }

    public List<BoClueContactTypeValueVo> toContactTypeValueVo() {
        return BeanUtil.copyToList(this.getContactTypeList(), BoClueContactTypeValueVo.class);
    }
}
