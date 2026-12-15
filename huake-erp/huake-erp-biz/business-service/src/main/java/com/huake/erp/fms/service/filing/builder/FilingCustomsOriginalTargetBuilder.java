package com.huake.erp.fms.service.filing.builder;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.fms.customsgoods.entity.FmsTaxRefundCustomsGoodsDeclaration;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsGoodsDeclarationMapper;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.system.entity.SysFileRelated;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;

/**
 * 类型 4 报关单证重建目标构建器。
 *
 * <p>关联链:票 → 货物报关单(fms_tax_refund_customs_goods_declaration,按 customs_no 组织内唯一)→
 * sys_file_related(objType=GOODS_CUSTOMS_ORIGINAL(204),objId=报关单ID)——直接挂票,不依赖电子报关单。</p>
 *
 * <p>行:一票一行(relatedBillType=CUSTOMS_GOODS,relatedBillId=报关单ID,relatedBillNo=报关单号);
 * 文件:该票全部单证原件(免勾选原件导入/单票上传写入),上传人/上传时间取文件关系行快照。</p>
 *
 * <p>来源撬动点(方案 B 下全部无需埋点,重建自动感知):</p>
 * <ul>
 *   <li>免勾选原件导入确认(FmsTaxRefundCustomsGoodsOriginalService.importOriginalConfirm)→ 新文件;</li>
 *   <li>单票上传原件(originalUpload)→ 新文件;</li>
 *   <li>删除原件(originalDelete)→ 删文件;</li>
 *   <li>货物报关单导入批次删除(整票删)→ 报关单行消失 → 本构建器返回空列表 → 同步行被对齐删除。</li>
 * </ul>
 *
 * @author jiangzhongcheng
 * @since 2026-11-07
 */
@Service
public class FilingCustomsOriginalTargetBuilder implements FilingMaterialTargetBuilder {

    @Resource
    private FmsTaxRefundCustomsGoodsDeclarationMapper customsGoodsDeclarationMapper;
    @Resource
    private SysFileRelatedService sysFileRelatedService;

    @Override
    public FilingMaterialTypeEnum materialType() {
        return FilingMaterialTypeEnum.CUSTOMS_ORIGINAL;
    }

    @Override
    public List<FilingMaterialTarget> buildTargets(FmsTaxRefundFiling filing) {
        FmsTaxRefundCustomsGoodsDeclaration goods = customsGoodsDeclarationMapper.selectList(
                        new LambdaQueryWrapper<FmsTaxRefundCustomsGoodsDeclaration>()
                                .eq(FmsTaxRefundCustomsGoodsDeclaration::getOrgId, filing.getOrgId())
                                .eq(FmsTaxRefundCustomsGoodsDeclaration::getCustomsNo, filing.getCustomsNo()))
                .stream().findFirst().orElse(null);
        if (goods == null) {
            // 票无货物报关单(仅退税申报来源):该类无目标,既有同步行由编排器对齐删除
            return Collections.emptyList();
        }
        FilingMaterialTarget target = new FilingMaterialTarget();
        target.setMaterialType(FilingMaterialTypeEnum.CUSTOMS_ORIGINAL.getValue());
        target.setRelatedBillType(BizSourceBillTypeEnum.CUSTOMS_GOODS.getValue());
        target.setRelatedBillId(goods.getId());
        target.setRelatedBillNo(goods.getCustomsNo());
        List<SysFileRelated> relateds = sysFileRelatedService.list(new LambdaQueryWrapper<SysFileRelated>()
                .eq(SysFileRelated::getObjType, FileObjTypeEnum.GOODS_CUSTOMS_ORIGINAL.getObjType())
                .eq(SysFileRelated::getObjId, goods.getId()));
        for (SysFileRelated related : relateds) {
            target.addFile(related);
        }
        return Collections.singletonList(target);
    }
}
