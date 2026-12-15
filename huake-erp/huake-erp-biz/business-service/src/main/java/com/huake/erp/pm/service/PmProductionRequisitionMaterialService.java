package com.huake.erp.pm.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.pm.dao.PmProductionRequisitionMaterialMapper;
import com.huake.erp.pm.entity.PmProductionRequisition;
import com.huake.erp.pm.entity.PmProductionRequisitionMaterial;
import com.huake.erp.pm.vo.req.PmProductionRequisitionMaterialReqVo;
import com.huake.erp.pm.vo.req.PmProductionRequisitionMaterialUpsertReqVo;
import com.huake.erp.pm.vo.resp.PmProductionRequisitionMaterialRespVo;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestBody;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 生产领料单物料信息 服务实现类
 *
 * @author heyangyang
 * @since 2025-07-21
 */
@Service
public class PmProductionRequisitionMaterialService extends ServiceImpl<PmProductionRequisitionMaterialMapper, PmProductionRequisitionMaterial> {

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    /**
     * 根据领料单id查询领料单物料信息
     *
     * @param requisition 领料单信息
     * @return 领料单物料信息
     */
    public List<PmProductionRequisitionMaterialRespVo> listMaterialByRequisition(PmProductionRequisition requisition) {
        List<PmProductionRequisitionMaterialRespVo> materialList = baseMapper.listMaterialByRequisitionId(requisition.getRequisitionId());

        // 未完成实时获取领料单物料信息
        if (Objects.equals(requisition.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            materialList.forEach(material -> material.setRefundMaterialQuantity(material.getProductionRefundMaterialQuantity()));
        }
        return materialList;
    }

    /**
     * 分页查询
     *
     * @param reqVo 查询条件
     * @return 分页数据
     */
    public BaseResult<Page<PmProductionRequisitionMaterialRespVo>> page(@Validated @RequestBody PmProductionRequisitionMaterialReqVo reqVo) {
        Page<PmProductionRequisitionMaterialRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<PmProductionRequisitionMaterialRespVo> result = baseMapper.page(reqVo, page);

        // 设置产品主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(result.getRecords(), PmProductionRequisitionMaterialRespVo::getPdId, "pdMainPath");
        return BaseResult.ofSuccess(result);
    }

    /**
     * 批量插入
     *
     * @param requisitionId 领料单id
     * @param materialList  领料单物料信息
     */
    public void insertBatch(Long requisitionId, List<PmProductionRequisitionMaterialUpsertReqVo> materialList) {
        List<PmProductionRequisitionMaterial> insertBatch = materialList.stream().map(material -> {
            PmProductionRequisitionMaterial insert = new PmProductionRequisitionMaterial();
            BeanUtil.copyProperties(material, insert);
            insert.setRequisitionId(requisitionId);
            insert.setMaterialId(IdWorker.getId());
            return insert;
        }).toList();
        baseMapper.insertBatchSomeColumn(insertBatch);
    }

    /**
     * 修改物料信息
     *
     * @param materialList 修改的物料信息
     */
    public void editBatch(List<PmProductionRequisitionMaterialUpsertReqVo> materialList) {
        List<PmProductionRequisitionMaterial> updateBatch = materialList.stream().map(material -> {
            PmProductionRequisitionMaterial update = new PmProductionRequisitionMaterial();
            BeanUtil.copyProperties(material, update);
            return update;
        }).toList();
        updateBatchById(updateBatch);
    }

    /**
     * 批量更新成本结转结果，只修改成本相关列。
     *
     * @param updates 成本更新行
     * @return 是否全部更新成功
     */
    public boolean updateCostBatch(List<PmProductionRequisitionMaterial> updates) {
        return !updates.isEmpty() && baseMapper.updateCostBatch(updates) == updates.size();
    }
}
