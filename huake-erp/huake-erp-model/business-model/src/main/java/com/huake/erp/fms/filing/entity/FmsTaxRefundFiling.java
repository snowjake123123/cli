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
 * 退税备案库主表（一票一行，customs_no 为业务主键）。
 *
 * <p>表关系:fms_tax_refund_filing(本表) 1:N fms_tax_refund_filing_material(资料行,经 filing_id)
 * 1:N fms_tax_refund_filing_material_file(资料文件,经 material_id 行挂 + filing_id/customs_no 冗余直挂)。</p>
 *
 * <p>生命周期:来源模块导入事务内由 FmsTaxRefundFilingService.upsertRegistration 登记/刷新
 * （货物报关单为主、退税申报只并归属,两源均无时逻辑删除退登记留痕）;查询走
 * @DataScope(owner_id) 数据权限。主表只存归属,列表展示列全部实时关联来源表取数不落库。</p>
 *
 * <p>建表要求:uk_tenant_org_customs_no(tenant_id, org_id, customs_no) 唯一键——
 * 登记幂等在并发下靠它兜底(撞键方应转"并入归属更新")。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@TableName("fms_tax_refund_filing")
public class FmsTaxRefundFiling extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("报关单号")
    private String customsNo;

    @ApiModelProperty("登记来源：1货物报关单、2退税申报单")
    private Integer sourceType;

    @ApiModelProperty("来源单据ID")
    private Long sourceId;

    @ApiModelProperty("货物报关单主表ID（该票存在货物报关单行时回填；NULL=仅退税申报来源；货物报关单删除时置空）")
    private Long customsGoodsDeclarationId;

    @ApiModelProperty("数据权限主锚定人ID")
    private Long ownerId;

    @ApiModelProperty("创建人并集ID集合，逗号分隔")
    private String ownerIds;

    @ApiModelProperty("创建人并集姓名快照")
    private String ownerNames;

    @ApiModelProperty("最近一次资料匹配完成时间")
    private Date lastMatchTime;

    @ApiModelProperty("乐观锁版本号")
    private Integer version;
}
