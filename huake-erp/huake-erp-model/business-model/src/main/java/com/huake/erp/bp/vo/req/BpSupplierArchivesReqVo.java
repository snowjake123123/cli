package com.huake.erp.bp.vo.req;

import cn.hutool.core.text.CharSequenceUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-01
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("供货商查询参数实体类")
public class BpSupplierArchivesReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -1207998621536542584L;

    @ApiModelProperty("供货商分类id")
    private Long categoryId;

    @ApiModelProperty("供货商编码")
    private String supplierCode;

    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("供货商id集合")
    private List<Long> supplierIds;

    @ApiModelProperty("分类id集合")
    private List<Long> categoryIds;

    @ApiModelProperty("分管人漏斗")
    private List<Long> changeUserIds;

    @ApiModelProperty("启用禁用 0启用 1禁用 2回收站")
    private Integer status;

    @ApiModelProperty("可查看数据的用户id")
    private Long userId;

    @ApiModelProperty("导出数据id集合")
    private List<Long> ids;

    @ApiModelProperty("供货商类型 0 :采购单位 1：生产单位 2:委外单位")
    private Integer supplierType;

    @ApiModelProperty("分管人为null")
    private Boolean changeUserIsNull;

    /**
     * 跟单员漏斗
     */
    @ApiModelProperty(value = "跟单员漏斗")
    private List<Long> followerIdList;

    /**
     * 跟单员漏斗
     */
    @ApiModelProperty(value = "跟单员漏斗是否包含空", hidden = true)
    private Boolean followerIdIsNull;
    /**
     * true-当前，false-全部
     */
    @ApiModelProperty("分类筛选icon")
    private Boolean onlyMySelf;

    /**
     * 批量修改范围类型type:1修改勾选，2修改全部
     */
    @ApiModelProperty(value = "批量修改范围类型type:1修改勾选，2修改全部")
    private Integer editType;

    @ApiModelProperty("修改批次id")
    private String editId;

    /**
     * 跟单员选择全部档案标识（内部使用，不需要前端传）
     */
    @ApiModelProperty(value = "跟单员选择全部档案标识", hidden = true)
    private Boolean selectAllArchive;

    public String getSupplierCode() {
        return CharSequenceUtil.trim(supplierCode);
    }

    public String getSupplierName() {
        return CharSequenceUtil.trim(supplierName);
    }
}
