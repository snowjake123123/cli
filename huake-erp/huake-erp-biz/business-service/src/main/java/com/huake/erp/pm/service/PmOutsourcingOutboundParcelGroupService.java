package com.huake.erp.pm.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingOutboundParcelGroupMapper;
import com.huake.erp.pm.entity.PmOutsourcingOutboundParcelGroup;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingParcelGroupUpsertVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOutboundParcelGroupRespVo;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 委外出库单包裹组信息表 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-26
 */
@Service
public class PmOutsourcingOutboundParcelGroupService extends ServiceImpl<PmOutsourcingOutboundParcelGroupMapper, PmOutsourcingOutboundParcelGroup> {

    @Resource
    private PmOutsourcingPackingParcelGroupService pmOutsourcingPackingParcelGroupService;

    /**
     * 获取包裹组信息
     *
     * @param sourceOrderId 拣配id
     * @return 包裹组信息
     */
    public List<PmOutsourcingOutboundParcelGroup> getParcelGroupByPackage(Long sourceOrderId) {
        List<PmOutsourcingOutboundParcelGroup> result = Lists.newArrayList();
        List<PmOutsourcingPackingParcelGroupUpsertVo> parcelGroupList = pmOutsourcingPackingParcelGroupService.getParcelGroupsByPackingId(sourceOrderId);
        for (PmOutsourcingPackingParcelGroupUpsertVo pmOutsourcingPackingParcelGroupUpsertVo : parcelGroupList) {
            PmOutsourcingOutboundParcelGroup parcelGroup = new PmOutsourcingOutboundParcelGroup();
            BeanUtil.copyProperties(pmOutsourcingPackingParcelGroupUpsertVo, parcelGroup);
            result.add(parcelGroup);
        }
        return result;
    }

    /**
     * 批量插入
     *
     * @param outboundId    委外出库单id
     * @param parcelGroupList 批量插入数据
     */
    public void insertBatch(Long outboundId, List<PmOutsourcingOutboundParcelGroup> parcelGroupList) {
        for (PmOutsourcingOutboundParcelGroup parcelGroup : parcelGroupList) {
            parcelGroup.setOutboundId(outboundId);
        }
        baseMapper.insertBatchSomeColumn(parcelGroupList);
    }

    /**
     * 根据委外出库单id查询
     *
     * @param outboundId 委外出库单id
     * @return 包裹组信息
     */
    public List<PmOutsourcingOutboundParcelGroupRespVo> selectByOutboundId(Long outboundId) {
        return baseMapper.selectByOutboundId(outboundId);
    }
}
