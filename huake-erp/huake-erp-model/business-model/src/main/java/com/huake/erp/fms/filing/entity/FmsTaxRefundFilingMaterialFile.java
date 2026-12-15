package com.huake.erp.fms.filing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 备案资料文件
 * （备案库持有的附件"引用副本"——fileId 指向 sys_file 本体,文件始终只存一份,
 * 预览/下载按 fileId 走文件服务;删除本行引用不删除文件本体,也不删除来源模块的挂载关系）。
 *
 * <p>filing_id/customs_no/material_type 为冗余快照(插入时与行同步写入),供"按票+类型查文件"
 * 的查看弹框/列表聚合免 join。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@TableName("fms_tax_refund_filing_material_file")
public class FmsTaxRefundFilingMaterialFile extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("备案资料行ID")
    private Long materialId;

    @ApiModelProperty("退税备案库主表ID")
    private Long filingId;

    @ApiModelProperty("报关单号")
    private String customsNo;

    @ApiModelProperty("资料类型，冗余")
    private Integer materialType;

    @ApiModelProperty("附件ID")
    private Long fileId;

    @ApiModelProperty("来源单据附件关联ID（sys_file_related.related_id）")
    private Long sourceRelatedId;

    @ApiModelProperty("附件名称")
    private String fileName;

    @ApiModelProperty("文件来源：1备案库用户上传、2来源单据附件引用")
    private Integer fileSource;

    @ApiModelProperty("上传人ID")
    private Long uploadBy;

    @ApiModelProperty("上传人姓名快照")
    private String uploadByName;

    @ApiModelProperty("上传时间")
    private Date uploadTime;

    @ApiModelProperty("乐观锁版本号")
    private Integer version;
}
