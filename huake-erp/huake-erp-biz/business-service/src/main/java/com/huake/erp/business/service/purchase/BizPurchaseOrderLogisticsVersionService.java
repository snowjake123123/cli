package com.huake.erp.business.service.purchase;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.purchase.BizPurchaseOrderLogisticsVersionMapper;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderLogisticsVersion;
import com.huake.erp.business.vo.req.inq.BizPurchaseOrderLogisticsMarkVo;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 历史版本-采购订单相关物流信息 Service 服务类
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Slf4j
@Service
public class BizPurchaseOrderLogisticsVersionService extends ServiceImpl<BizPurchaseOrderLogisticsVersionMapper, BizPurchaseOrderLogisticsVersion> {

    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private BizPurchaseOrderBaseVersionCheckService bizPurchaseOrderBaseVersionCheckService;

    public void deleteByVersionId(Long versionId) {
        remove(new LambdaQueryWrapper<BizPurchaseOrderLogisticsVersion>()
                .eq(BizPurchaseOrderLogisticsVersion::getVersionId, versionId));
    }

    /**
     * 采购订单物流信息修改
     *
     * @param partialVo 修改参数
     * @return 修改结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> edit(EditPartialVo partialVo) {
        bizPurchaseOrderBaseVersionCheckService.checkLogisticsVersion(getById(partialVo.getId()));
        UpdateWrapper<BizPurchaseOrderLogisticsVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizPurchaseOrderLogisticsVersion.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 采购订单物流信息修改标记
     *
     * @param logisticsMarkVo 修改参数
     * @return 修改结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> editMark(BizPurchaseOrderLogisticsMarkVo logisticsMarkVo) {
        bizPurchaseOrderBaseVersionCheckService.checkVersion(logisticsMarkVo.getVersionId());
        Integer bizType = null;
        if (CollUtil.isNotEmpty(logisticsMarkVo.getFileReq())) {
            // 获取要新增唛头信息类型
            for (BizFileReq bizFileReq : logisticsMarkVo.getFileReq()) {
                if (CollUtil.isNotEmpty(bizFileReq.getAddFileList())) {
                    bizType = bizFileReq.getAddFileList().get(0).getBizType();
                }
            }
            // 删除已有的数据
            // 新增数据后返回主键id
            // 获取对应单据附件信息
            sysFileService.updateFileRelated(logisticsMarkVo.getFileReq(), logisticsMarkVo.getVersionId());
        }
        Long relatedId = null;
        if (bizType != null) {
            List<BizFileResp> sysFiles = fileRelatedSearchService.getFullFileByObjIdAndObjType(logisticsMarkVo.getVersionId(), FileObjTypeEnum.PURCHASE_CHANGE_ORDER.getObjType());
            Integer finalBizType = bizType;
            relatedId = sysFiles.stream().filter(sysFile -> sysFile.getBizType().equals(finalBizType)).map(BizFileResp::getRelatedId)
                    .findFirst().orElse(null);
        }
        return BaseResult.ofSuccess(relatedId);
    }
}
