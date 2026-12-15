package com.huake.erp.business.service.pd;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizProductPackSnapshotMapper;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.vo.req.pd.BizProductPackageSnapshotReqVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.service.PdPackageService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2025-07-10
 */
@Service
public class BizProductPackSnapshotService extends ServiceImpl<BizProductPackSnapshotMapper, BizProductPackSnapshot> {


    @Resource
    private PdPackageService pdPackageService;

    /**
     * 新增包装快照
     *
     * @param reqVoList
     */
    public void addPackageSnapshots(List<BizProductPackageSnapshotReqVo> reqVoList, Long orgId) {
        if (CollUtil.isNotEmpty(reqVoList)) {
            // 查询包装信息
            List<Long> pdPackageIds = reqVoList.stream().map(BizProductPackageSnapshotReqVo::getPdPackageId).filter(ObjectUtil::isNotNull).toList();
            if (CollUtil.isNotEmpty(pdPackageIds)) {
                List<BizProductPackSnapshot> entityList = new ArrayList<>(reqVoList.size());
                for (BizProductPackageSnapshotReqVo reqVo : reqVoList) {
                    BizProductPackSnapshot entity = new BizProductPackSnapshot();
                    BeanUtil.copyProperties(reqVo, entity);

                    entity.setOrderId(reqVo.getOrderId());
                    entity.setOrderType(reqVo.getOrderType());

                    entity.setPackageNetWeight(reqVo.getPackageNetWeight());
                    entity.setPackageGrossWeight(reqVo.getPackageGrossWeight());
                    entity.setOrgId(orgId);
                    entityList.add(entity);

                }
                saveBatch(entityList);
            }
        }
    }

    /**
     * 删除无用包装快照（仅仅删除本单据创建的，引用上游单据不删除）
     *
     * @param packageSnapshotIds 产品快照id列表
     * @param currentOrderId     当前单据id
     * @param currentOrderType   当前单据类型
     */
    public void deletePackageSnapshots(List<Long> packageSnapshotIds,
                                       Long currentOrderId, Integer currentOrderType) {
        if (CollUtil.isNotEmpty(packageSnapshotIds)) {
            remove(new LambdaQueryWrapper<BizProductPackSnapshot>()
                    .in(BizProductPackSnapshot::getPdPackageSnapshotId, packageSnapshotIds)
                    .eq(BizProductPackSnapshot::getOrderId, currentOrderId)
                    .eq(BizProductPackSnapshot::getOrderType, currentOrderType));

        }
    }

    public void addAndBuildPackageSnapshots(List<BizProductPackSnapshot> pdPackageSnapshots, Long orgId) {
        if (CollUtil.isEmpty(pdPackageSnapshots)) {
            return;
        }
        List<Long> pdPackageIds = pdPackageSnapshots.stream().map(BizProductPackSnapshot::getPdPackageId).toList();
        List<PdPackage> packages = pdPackageService.getPackageBYPdPackageIds(pdPackageIds);
        Map<Long, PdPackage> packageMap = packages.stream().collect(Collectors.toMap(PdPackage::getPackageId, p -> p));
        for (BizProductPackSnapshot pdPackageSnapshot : pdPackageSnapshots) {
            PdPackage pdPackage = packageMap.get(pdPackageSnapshot.getPdPackageId());
            if (!packageMap.containsKey(pdPackageSnapshot.getPdPackageId())) {
                throw new ServiceException(BusinessCenterErrorCode.E39450);
            }
            pdPackageSnapshot.setNetWeight(pdPackage.getNetWeight());
            pdPackageSnapshot.setNetWeightUnit(pdPackage.getNetWeightUnit());
            pdPackageSnapshot.setGrossWeight(pdPackage.getGrossWeight());
            pdPackageSnapshot.setGrossWeightUnit(pdPackage.getGrossWeightUnit());
            pdPackageSnapshot.setPackageNetWeight(pdPackage.getNetWeight());
            pdPackageSnapshot.setPackageGrossWeight(pdPackage.getGrossWeight());
            pdPackageSnapshot.setPackageNetWeightUnit(pdPackage.getPackageNetWeightUnit());
            pdPackageSnapshot.setPackageGrossWeightUnit(pdPackage.getPackageGrossWeightUnit());
            pdPackageSnapshot.setLength(pdPackage.getLength());
            pdPackageSnapshot.setWidth(pdPackage.getWidth());
            pdPackageSnapshot.setHeight(pdPackage.getHeight());
            pdPackageSnapshot.setLengthUnitName(pdPackage.getLengthUnitName());
            pdPackageSnapshot.setVolumeUnitName(pdPackage.getVolumeUnitName());
            pdPackageSnapshot.setMeterUnitName(pdPackage.getMeterUnitName());
            pdPackageSnapshot.setTenantId(pdPackage.getTenantId());
            pdPackageSnapshot.setOrgId(orgId);

        }
        saveBatch(pdPackageSnapshots);
    }

    /**
     * 销售订单修改包装快照 内重量信息
     *
     * @param updatePackageEntityList
     */
    public void updatePackageSnapshots(List<BizProductPackageSnapshotReqVo> updatePackageEntityList) {
        if (CollUtil.isNotEmpty(updatePackageEntityList)) {
            List<Long> packageSnapshotIds = updatePackageEntityList.stream().map(BizProductPackageSnapshotReqVo::getPdPackageSnapshotId).toList();
            List<BizProductPackSnapshot> bizProductPackSnapshots = baseMapper.selectByIds(packageSnapshotIds);
            Map<Long, BizProductPackageSnapshotReqVo> updateMap = updatePackageEntityList.stream()
                    .collect(Collectors.toMap(
                            BizProductPackageSnapshotReqVo::getPdPackageSnapshotId,
                            Function.identity()
                    ));

            for (BizProductPackSnapshot snapshot : bizProductPackSnapshots) {
                BizProductPackageSnapshotReqVo updateEntity = updateMap.get(snapshot.getPdPackageSnapshotId());
                if (updateEntity != null) {
                    snapshot.setPackageNetWeight(updateEntity.getPackageNetWeight());
                    snapshot.setPackageGrossWeight(updateEntity.getPackageGrossWeight());
                    snapshot.setPackageModes(updateEntity.getPackageModes());
                }
            }
            updateBatchById(bizProductPackSnapshots);
        }
    }
}
