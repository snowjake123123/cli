package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.ScriptedField;
import org.springframework.data.annotation.ReadOnlyProperty;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@ToString
@ApiModel(value = "CrmCustomerBaseEsVo", description = "CrmCustomerBaseEsVo对象")
@Document(indexName = "#{@crmIndexResolver.resolveIndexName(#orgId)}", createIndex = false)
//@Mapping(mappingPath = "/elasticsearch/mapping-new.json")
//@Setting(settingPath = "/elasticsearch/setting.json")
public class CrmCustomerBaseEsVo {

    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @Id
    private Long customerId;
    /**
     * 客户编码
     */
    @ApiModelProperty("客户编码")
    @Field(type = FieldType.Keyword)
    private String customerCode;
    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    @Field(type = FieldType.Text)
    private String customerName;
    /**
     * 客户简称
     */
    @ApiModelProperty("客户简称")
    @Field(type = FieldType.Text)
    private String customerShortName;
    /**
     * 成交状态(字典值 sys_dict_data)
     */
    @ApiModelProperty("成交状态")
    @Field(type = FieldType.Keyword)
    private String dealStatus;

    /**
     * 跟进状态(字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态")
    @Field(type = FieldType.Long)
    private Long traceStatus;

    /**
     * 跟进状态(字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态")
    @Field(type = FieldType.Keyword)
    private String traceStatusName;

    /**
     * 客户状态：0:常规状态1:公海池2:客户池3:黑名单
     */
    @ApiModelProperty("客户状态：0:常规状态1:公海池2:客户池3:黑名单")
    @Field(type = FieldType.Integer)
    private Integer customerStatus;
    /**
     * 客户等级 1、一级 2、二级 3、三级 4、四级 5、5级
     */
    @ApiModelProperty("客户等级")
    @Field(type = FieldType.Integer)
    private Integer customerLevel;

    @ApiModelProperty("客户来源")
    @Field(type = FieldType.Keyword)
    private String customerSourceType;

    @ApiModelProperty("客户来源名称")
    @Field(type = FieldType.Keyword)
    private String customerSourceName;

    /**
     * 客户类型(字典值 sys_dict_data)
     */
    @ApiModelProperty("客户类型")
    @Field(type = FieldType.Keyword)
    private String customerType;

    @ApiModelProperty("客户类型名称")
    @Field(type = FieldType.Keyword)
    private String customerTypeName;
    /**
     * 联系时间
     */
    @ApiModelProperty("联系时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    private Date contactTime;

    /**
     * 成交时间
     */
    @ApiModelProperty("成交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    private Date dealTime;

    /**
     * 删除日期
     */
    @ApiModelProperty("删除日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    private Date deleteDate;

    /**
     * 业务类型
     */
    @ApiModelProperty("业务类型")
    @Field(type = FieldType.Long)
    private Long businessType;

    @ApiModelProperty("业务类型名称")
    @Field(type = FieldType.Keyword)
    private String businessTypeName;

    /**
     * 回收站类型：0 正常数据 1 回收站数据
     */
    @ApiModelProperty("回收站类型：0 正常数据 1 回收站数据 2 合并的回收站数据,不能被删除")
    @Field(type = FieldType.Integer)
    private Integer recycleType;

    @ApiModelProperty("是否监管客户:0：非监管 1：监管")
    @Field(type = FieldType.Boolean)
    private Boolean hasSupervise;

    @ApiModelProperty("是否红旗客户：0：非红旗客户 1:红旗客户")
    @Field(type = FieldType.Boolean)
    private Boolean hasRed;

    @ApiModelProperty("客户身份:0：新客户 1：老客户")
    @Field(type = FieldType.Integer)
    private Integer customerIdentity;
    /**
     * 星级标签Code(字典值 sys_dict_data)
     */
    @ApiModelProperty("星级标签Code")
    @Field(type = FieldType.Integer)
    private Integer starLevel;

    @ApiModelProperty("星级标签名称")
    @Field(type = FieldType.Keyword)
    private String starLevelName;

    @ApiModelProperty("跟单员id")
    @Field(type = FieldType.Long)
    private Long followerId;
    /**
     * 组织id
     */
    @ApiModelProperty("组织Id")
    @Field(type = FieldType.Long)
    private Long orgId;
    /**
     * 公海释放时间
     */
    @ApiModelProperty("释放时间")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX", timezone = "GMT+8")
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    private Date releaseTime;
    /**
     * 释放原因/拉黑原因
     */
    @ApiModelProperty("释放原因")
    @Field(type = FieldType.Text)
    private String reason;

    /**
     * 分管人最小分管时间(团队客户中查看分管时间)
     */
    @ApiModelProperty("分管时间")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX", timezone = "GMT+8")
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    private Date minChargeDate;

    /**
     * 分管人最大释放时间(团队客户中查看释放时间)
     */
    @ApiModelProperty("释放时间")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX", timezone = "GMT+8")
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    private Date maxReleaseDate;

    /**
     * 区域Id
     */
    @ApiModelProperty("区域Id")
    @Field(type = FieldType.Integer)
    private Integer region;

    /**
     * 区域名称
     */
    @ApiModelProperty("区域名称")
    @Field(type = FieldType.Keyword)
    private String regionName;

    /**
     * 区域名称
     */
    @ApiModelProperty("区域英文名称")
    @Field(type = FieldType.Keyword)
    private String regionNameEn;

    /**
     * 国家Id
     */
    @ApiModelProperty("国家Id")
    @Field(type = FieldType.Integer)
    private Integer countryId;

    /**
     * 国家名称
     */
    @ApiModelProperty("国家名称")
    @Field(type = FieldType.Keyword)
    private String countryName;

    /**
     * 国家英文名称
     */
    @ApiModelProperty("国家英文名称")
    @Field(type = FieldType.Keyword)
    private String countryNameEn;

    /**
     * 省/州Id
     */
    @ApiModelProperty("省/州Id")
    @Field(type = FieldType.Integer)
    private Integer provinceId;

    /**
     * 省/州名称
     */
    @ApiModelProperty("省/州名称")
    @Field(type = FieldType.Keyword)
    private String provinceName;

    /**
     * 省/州英文名称
     */
    @ApiModelProperty("省/州英文名称")
    @Field(type = FieldType.Keyword)
    private String provinceNameEn;

    /**
     * 城市id
     */
    @ApiModelProperty("城市id")
    @Field(type = FieldType.Integer)
    private Integer cityId;

    /**
     * 城市名称
     */
    @ApiModelProperty("城市名称")
    @Field(type = FieldType.Keyword)
    private String cityName;

    /**
     * 城市英文名称
     */
    @ApiModelProperty("城市英文名称")
    @Field(type = FieldType.Keyword)
    private String cityNameEn;

    /**
     * 经营地址
     */
    @ApiModelProperty("经营地址")
    @Field(type = FieldType.Keyword)
    private String businessAddress;

    /**
     * 公司简介
     */
    @ApiModelProperty("公司简介")
    @Field(type = FieldType.Keyword)
    private String companyProfile;

    /**
     * 公司网址
     */
    @ApiModelProperty("公司网址")
    @Field(type = FieldType.Keyword)
    private String website;
    /**
     * 公司网址（归一化后的数组，去除协议头/www/末尾斜杠，按;拆分存储）
     */
    @ApiModelProperty("公司网址清洗值")
    @Field(type = FieldType.Keyword)
    private List<String> websiteClean;
    /**
     * 证件号
     */
    @ApiModelProperty("证件号")
    @Field(type = FieldType.Keyword)
    private String certificatesNo;

    /**
     * 公司总机
     */
    @ApiModelProperty("公司总机")
    @Field(type = FieldType.Keyword)
    private String telephone;

    /**
     * 经营范围
     */
    @ApiModelProperty("经营范围")
    @Field(type = FieldType.Keyword)
    private String businessScope;

    /**
     * 客户备注
     */
    @ApiModelProperty("客户备注")
    @Field(type = FieldType.Text)
    private String remarks;

    /**
     * 关注产品(此处非具体产品) 多个逗号分隔
     */
    @ApiModelProperty("关注产品(此处非具体产品) 多个逗号分隔")
    @Field(type = FieldType.Keyword)
    private String focusProduct;

    @ApiModelProperty(value = "租户id", hidden = true)
    @Field(type = FieldType.Long)
    private Long tenantId;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    @Field(type = FieldType.Keyword)
    private String createName;

    @ApiModelProperty(value = "创建人", hidden = true)
    @Field(type = FieldType.Long)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    private Date createTime;

    @ApiModelProperty(value = "更新人", hidden = true)
    @Field(type = FieldType.Long)
    private Long updateBy;

    @ApiModelProperty(value = "更新时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    private Date updateTime;

    /**
     * 所属部门集合
     */
    @ApiModelProperty("所属部门集合")
    @Field(type = FieldType.Nested)
    private List<CrmCustomerDeptEsVo> depts;

    /**
     * 分管人用户集合
     */
    @ApiModelProperty("分管人用户集合")
    @Field(type = FieldType.Nested)
    private List<CrmChargeUserEsVo> chargeUsers;

    /**
     * 团队客户当前有效的来信和指导建议类别。
     */
    @Field(type = FieldType.Integer)
    private List<Integer> followupActiveRecordTypes;

    /**
     * 待跟进日程执行事实，按执行人和执行时间配对保存。
     */
    @Field(type = FieldType.Nested)
    private List<Map<String, Long>> followupIndexedSchedules;

    /**
     * 联系人
     */
    @ApiModelProperty("联系人集合")
    @Field(type = FieldType.Nested)
    private List<CrmContactEsVo> contacts;

    /**
     * 主营行业
     */
    @ApiModelProperty("主营行业集合")
    @Field(type = FieldType.Nested)
    private List<CrmMainIndustryEsVo> mainIndustrys;

    /**
     * 客户标签
     */
    @ApiModelProperty("客户标签")
    @Field(type = FieldType.Nested)
    private List<CrmCustomerTagEsVo> customerTags;

    /**
     * 客户日程集合（高级搜索筛选用，object 展平存储主键+创建时间）
     */
    @ApiModelProperty("客户日程集合")
    @Field(type = FieldType.Object)
    private List<CrmCustomerScheduleEsVo> scheduleInfos;

    /**
     * 客户指导建议集合（高级搜索筛选用，object 展平存储主键+创建时间）
     */
    @ApiModelProperty("客户指导建议集合")
    @Field(type = FieldType.Object)
    private List<CrmCustomerSuggestionEsVo> guidanceSuggestions;

    /**
     * 私海最后释放时间
     */
    @ApiModelProperty("私海最后释放时间")
    @ScriptedField
    private Map extraField;

    /** 本次查询计算的释放时间，单位为毫秒。 */
    @ReadOnlyProperty
    @ScriptedField
    private Long liveReleaseAt;
    /**
     * 原分管人
     */
    @ApiModelProperty("原分管人")
    @ScriptedField
    private String lastChargeUserName;

    /**
     * 团队客户的待跟进类型，查看枚举：FollowedUpCustomerEnum
     */
    @ApiModelProperty("团队客户的待跟进类型")
    @Field(type = FieldType.Integer)
    private Integer teamFollowedUpType;
}
