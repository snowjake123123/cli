package com.huake.erp.model.edm.entity.exhibition;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 展会拜访记录。
 *
 * @author sunxk
 * @since 2026-07-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("marketing_exhibition_visit_record")
@ApiModel(description = "展会拜访记录")
public class MarketingExhibitionVisitRecord extends BaseModel {

    @Serial
    private static final long serialVersionUID = 3306310425162113174L;

    /**
     * 主键。
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    /**
     * 参展计划ID。
     */
    @ApiModelProperty("参展计划ID")
    private Long planId;

    /**
     * 展会ID。
     */
    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    /**
     * 届次ID。
     */
    @ApiModelProperty("届次ID")
    private Long exhibitionSessionId;

    /**
     * 拜访时间，日期粒度（yyyy-MM-dd）。
     */
    @ApiModelProperty("拜访时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date visitTime;

    /**
     * 公司名称，自由填写；档案匹配按该字段等值比对。
     */
    @ApiModelProperty("公司名称")
    private String companyName;

    /**
     * 公司网址。
     */
    @ApiModelProperty("公司网址")
    private String companyWebsite;

    /**
     * 公司地址。
     */
    @ApiModelProperty("公司地址")
    private String companyAddress;

    /**
     * 公司类型 58客户、59供货商、60承运商、61服务商。
     */
    @ApiModelProperty("公司类型 58客户、59供货商、60承运商、61服务商")
    private Integer companyType;

    /**
     * 跟进类型。
     */
    @ApiModelProperty("跟进类型")
    private String followType;

    /**
     * 跟进内容，同步档案跟进记录时作为记录内容。
     */
    @ApiModelProperty("跟进内容")
    private String followContent;

    /**
     * 现场照片数量。
     */
    @ApiModelProperty("现场照片数量")
    private Integer photoCount;

    /**
     * 乐观锁版本。
     */
    @ApiModelProperty("乐观锁版本")
    private Integer version;

    /**
     * 最近一次已同步至档案跟进记录的跟进内容；为空表示从未同步。
     * 跟进内容为空或与该值相同时跳过同步，内容变化即再次同步。
     */
    @ApiModelProperty("最近一次已同步的跟进内容")
    private String lastSyncContent;

    /**
     * 组织ID。
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 创建人姓名，非表字段，findById 关联 sys_user.real_name 查询回填。
     */
    @TableField(exist = false)
    @ApiModelProperty("创建人姓名")
    private String createName;
}
