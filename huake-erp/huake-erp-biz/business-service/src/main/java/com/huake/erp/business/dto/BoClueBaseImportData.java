package com.huake.erp.business.dto;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.security.model.SecurityUserInfo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @Author: rex
 * @Description: Entity
 * @Date: 2025-03-05
 */
@ApiModel("商机线索base")
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BoClueBaseImportData extends RowIndex implements Serializable {

    @Serial
    private static final long serialVersionUID = 4158803874741045200L;


    /**
     * 所属人名称
     */
    @ApiModelProperty(name = "ownerName", value = "所属人名称")
    @ExcelProperty(value = "所属人", index = 0)
    private String ownerName;

    /**
     * 线索内容
     */
    @ApiModelProperty(name = "clueContent", value = "线索内容")
    @ExcelProperty(value = "线索内容", index = 1)
    private String clueContent;

    /**
     * 线索主键id
     */
    @ApiModelProperty(name = "clueId", value = "线索主键id")
    @ExcelIgnore
    private Long clueId;
    /**
     * 商机线索编码
     */
    @ApiModelProperty(name = "clueCode", value = "商机线索编码")
    @ExcelIgnore
    private String clueCode;

    /**
     * 线索阶段 BoClueStageEnum
     */
    @ApiModelProperty(name = "stage", value = "线索阶段(见: BoClueStageEnum)")
    @ExcelProperty(value = "线索阶段", index = 2)
    private String stageName;

    /**
     * 跟进状态 BoClueTraceStatusEnum
     */
    @ApiModelProperty(name = "traceStatus", value = "跟进状态(见: BoClueTraceStatusEnum)")
    @ExcelIgnore
    private Integer traceStatus;

    /**
     * 跟进状态 BoClueTraceStatusEnum
     */
    @ApiModelProperty(name = "traceStatus", value = "跟进状态(见: BoClueTraceStatusEnum)")
    @ExcelProperty(value = "跟进状态", index = 3)
    private String traceStatusName;

    /**
     * 客户名称
     */
    @ApiModelProperty(name = "customerName", value = "客户名称")
    @ExcelProperty(value = "客户名称*", index = 4)
    private String customerName;

    /**
     * 联系人id
     */
    @ApiModelProperty(name = "contactId", value = "联系人id")
    @ExcelIgnore
    private Long contactId;
    /**
     * 联系人名称
     */
    @ApiModelProperty(name = "contactName", value = "联系人名称")
    @ExcelProperty(value = "联系人*", index = 5)
    private String contactName;

    /**
     * 商机线索类型：1私海 2公海
     */
    @ApiModelProperty(name = "clueType", value = "商机线索类型：1私海 2公海")
    @ExcelIgnore
    private Integer clueType;

    /**
     * 线索阶段 BoClueStageEnum
     */
    @ApiModelProperty(name = "stage", value = "线索阶段(见: BoClueStageEnum)")
    @ExcelIgnore
    private Integer stage;

    /**
     * 跟进时间
     */
    @ApiModelProperty(name = "lastTraceTime", value = "跟进时间")
    @ExcelIgnore
    private Date lastTraceTime;

    /**
     * 线索等级
     */
    @ApiModelProperty(name = "clueLevel", value = "线索等级")
    @ExcelIgnore
    private Integer clueLevel;

    /**
     * 线索来源名称
     */
    @ApiModelProperty(name = "sourceName", value = "线索来源名称")
    @ExcelIgnore
    private String sourceName;

    /**
     * 线索来源方式
     */
    @ApiModelProperty(name = "sourceType", value = "线索来源方式")
    @ExcelIgnore
    private String sourceType;

    /**
     * 关联客户ID，允许为空
     */
    @ApiModelProperty(name = "customerId", value = "关联客户ID，允许为空")
    @ExcelIgnore
    private Long customerId;

    /**
     * 客户编码
     */
    @ApiModelProperty(name = "customerCode", value = "客户编码")
    @ExcelIgnore
    private String customerCode;

    @ApiModelProperty(value = "地理区域id")
    @ExcelIgnore
    private Integer regionId;

    @ApiModelProperty(value = "地理区域名称")
    @ExcelIgnore
    private String regionName;

    @ApiModelProperty(value = "所属国家id")
    @ExcelIgnore
    private Integer countryId;

    @ApiModelProperty(value = "所属国家")
    @ExcelProperty(value = "国家", index = 6)
    private String countryName;

    @ApiModelProperty(value = "所属省份|所在州id")
    @ExcelIgnore
    private Integer provinceId;

    @ApiModelProperty(value = "所属省份|所在州")
    @ExcelIgnore
    private String provinceName;

    /**
     * 城市
     */
    @ApiModelProperty(name = "cityId", value = "城市")
    @ExcelIgnore
    private Integer cityId;

    /**
     * 城市
     */
    @ApiModelProperty(name = "cityName", value = "城市")
    @ExcelProperty(value = "城市", index = 7)
    private String cityName;

    /**
     * 性别
     */
    @ApiModelProperty(name = "sex", value = "性别")
    /** 联系人性别 0男1女2未知 */
    @ExcelIgnore
    private String sex;

    /**
     * 职务
     */
    @ApiModelProperty(name = "duty", value = "职务")
    @ExcelIgnore
    private String duty;

    /**
     * 联系电话
     */
    @ApiModelProperty(name = "phone", value = "联系电话")
    @ExcelProperty(value = "联系电话", index = 8)
    private String phone;

    /**
     * 邮箱
     */
    @ApiModelProperty(name = "email", value = "邮箱")
    @ExcelProperty(value = "邮箱", index = 9)
    private String email;

    /**
     * 分配人
     */
    @ApiModelProperty(name = "allotBy", value = "分配人")
    @ExcelIgnore
    private Long allotBy;

    /**
     * 分配人名称
     */
    @ApiModelProperty(name = "allotName", value = "分配人名称")
    @ExcelIgnore
    private String allotName;

    /**
     * 所属人
     */
    @ApiModelProperty(name = "ownerBy", value = "所属人")
    @ExcelIgnore
    private Long ownerBy;

    /**
     * 私海来源：0/1/2 创建、分配、领取
     */
    @ApiModelProperty(name = "privateSource", value = "私海来源：0/1/2 创建、分配、领取")
    @ExcelIgnore
    private Integer privateSource;

    /**
     * 来源时间
     */
    @ApiModelProperty(name = "privateSourceTime", value = "来源时间")
    @ExcelIgnore
    private Date privateSourceTime;

    /**
     * 组织id
     */
    @ApiModelProperty(name = "orgId", value = "组织id")
    @ExcelIgnore
    private Long orgId;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    @ExcelIgnore
    private String createName;

    /**
     * WhatsApp账号
     */
    @ApiModelProperty(value = "WhatsApp账号")
    @ExcelProperty(value = "WhatsApp", index = 10)
    private String whatapps;

    @ApiModelProperty(value = "Trademanager")
    @ExcelProperty(value = "Trademanager", index = 11)
    private String tradeManager;

    /**
     * 微信号
     */
    @ApiModelProperty(value = "微信号")
    @ExcelProperty(value = "微信", index = 12)
    private String wechat;

    /**
     * 钉钉
     */
    @ApiModelProperty(value = "钉钉")
    @ExcelProperty(value = "钉钉", index = 13)
    private String dingTalk;

    /**
     * QQ号
     */
    @ApiModelProperty(value = "QQ号")
    @ExcelProperty(value = "QQ", index = 14)
    private String qq;

    @ApiModelProperty(value = "Skype")
    @ExcelProperty(value = "Skype", index = 15)
    private String skype;

    @ApiModelProperty(value = "阿里千牛")
    @ExcelProperty(value = "阿里千牛", index = 16)
    private String alibabaQianNiu;

    @ApiModelProperty(value = "抖音")
    @ExcelProperty(value = "抖音", index = 17)
    private String douYin;


    @ApiModelProperty(value = "Facebook")
    @ExcelProperty(value = "Facebook", index = 18)
    private String facebook;

    @ApiModelProperty(value = "TikTok")
    @ExcelProperty(value = "TikTok", index = 19)
    private String tikTok;

    @ApiModelProperty(value = "Linkedin")
    @ExcelProperty(value = "Linkedin", index = 20)
    private String linkedin;

    @ApiModelProperty(value = "Twitter")
    @ExcelProperty(value = "Twitter", index = 21)
    private String twitter;

    @ApiModelProperty(value = "Pinterest")
    @ExcelProperty(value = "Pinterest", index = 22)
    private String pinterest;

    @ApiModelProperty(value = "Instagram")
    @ExcelProperty(value = "Instagram", index = 23)
    private String instagram;

    @ApiModelProperty(value = "youtobe")
    @ExcelProperty(value = "youtobe", index = 24)
    private String youTobe;

    @ExcelIgnore
    private SecurityUserInfo user;
}
