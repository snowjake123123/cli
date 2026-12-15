package com.huake.erp.business.service.inq;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqSaleInquiryPdCountMapper;
import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryPdCountInsertVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.system.service.SysFieldChangeLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 销售询价单询价产品数量单位表(InqSaleInquiryPdCount)表实体类(InqSaleInquiryPdCount)表服务接口
 *
 * @author kimi
 * @since 2026-01-07
 */
@Service
public class InqSaleInquiryPdCountService extends ServiceImpl<InqSaleInquiryPdCountMapper, InqSaleInquiryPdCount> {

    @Resource
    private InqSaleInquiryPermissionService inqSaleInquiryPermissionService;
    @Resource
    private InqSaleInquiryChangeService inqSaleInquiryChangeService;
    @Resource
    private SysFieldChangeLogService fieldChangeLogService;
    @Resource
    private InqSaleInquiryService inqSaleInquiryService;

    public Map<Long, List<InqSaleInquiryPdCount>> pdMap(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return new HashMap<>();
        }
        LambdaQueryWrapper<InqSaleInquiryPdCount> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(InqSaleInquiryPdCount::getInquiryProductId, ids);
        List<InqSaleInquiryPdCount> list = list(wrapper);
        if (CollUtil.isEmpty(list)) {
            return new HashMap<>();
        }
        return list.stream().collect(Collectors.groupingBy(InqSaleInquiryPdCount::getInquiryProductId));
    }

    /**
     * 销售询价单产品数量信息保存
     *
     * @param insertVo 销售询价单产品数量信息
     * @return BaseResult
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> insert(InqSaleInquiryPdCountInsertVo insertVo) {
        InqSaleInquiryProductSpu inqSaleInquiryProductSpu = inqSaleInquiryPermissionService.getInqSaleInquiryProductById(insertVo.getInquiryProductId());
        Long saleInquiryId = inqSaleInquiryProductSpu.getSaleInquiryId();

        InqSaleInquiryPdCount saleInquiryPdCount = insertVo.getPdCount();
        if (saleInquiryPdCount == null || saleInquiryPdCount.getCount() == null || saleInquiryPdCount.getCount().signum() <= 0) {
            return BaseResult.ofFail(InqErrorCode.E92019);
        }
        // 校验数据是否已存在
        LambdaQueryWrapper<InqSaleInquiryPdCount> wrapper = new LambdaQueryWrapper<InqSaleInquiryPdCount>()
                .eq(InqSaleInquiryPdCount::getInquiryProductId, insertVo.getInquiryProductId())
                .eq(InqSaleInquiryPdCount::getCount, saleInquiryPdCount.getCount());
        if (count(wrapper) > 0) {
            return BaseResult.ofFail(InqErrorCode.E92080);
        }

        InqSaleInquiryPdCount pdCount = insertVo.getPdCount();
        pdCount.setId(null);
        pdCount.setInquiryId(saleInquiryId);
        pdCount.setInquiryProductId(inqSaleInquiryProductSpu.getInquiryProductId());
        pdCount.setOrgId(inqSaleInquiryProductSpu.getOrgId());
        save(pdCount);

        // 更新询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(saleInquiryId);
        String actionTitle = "action.InqSaleInquiryPdCount.create";
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(pdCount.getId());
        changeLog.setMasterEntityId(saleInquiryId);
        changeLog.setMasterEntityName(FieldChangeLogEntityEnum.INQ_SALE_INQUIRY.getEntityName());
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_SALE_INQUIRY_PD_COUNT.getEntityName());
        changeLog.setActionType(FieldChangeActionType.CREATE.getCode());
        changeLog.setActionTitle(actionTitle);
        String count = saleInquiryPdCount.getCount().stripTrailingZeros().toPlainString();
        if (StrUtil.isNotBlank(inqSaleInquiryProductSpu.getMeterUnitName())) {
            changeLog.setDetailIdentifier("询价产品为" + inqSaleInquiryProductSpu.getPdCnName() + "，数量为" + count + inqSaleInquiryProductSpu.getMeterUnitName());
        } else {
            changeLog.setDetailIdentifier("询价产品为" + inqSaleInquiryProductSpu.getPdCnName() + "，数量为" + count);
        }
        fieldChangeLogService.recordOperationLog(SecurityUtil.getSimpleUser(), changeLog);

        // 发送聊天消息
        inqSaleInquiryService.inquiryProductUpdateMsg(insertVo.getInquiryProductId());
        return BaseResult.ofSuccess(pdCount.getId());
    }

    /**
     * 根据询价产品id删除询价产品数量信息
     *
     * @param inquiryProductId 询价产品id
     */
    public void deleteByInquiryProductId(List<Long> inquiryProductId) {
        if (CollUtil.isEmpty(inquiryProductId)) {
            return;
        }
        remove(new LambdaQueryWrapper<InqSaleInquiryPdCount>().in(InqSaleInquiryPdCount::getInquiryProductId, inquiryProductId));
    }

    /**
     * 批量删除
     *
     * @param inquiryIdList 询价单id列表
     * @return BaseResult 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<Long>> deleteBatch(List<Long> inquiryIdList) {
        if (CollUtil.isEmpty(inquiryIdList)) {
            return BaseResult.ofFail(BpErrorCode.BP_DELETE_PARAMETER_ERROR);
        }
        List<InqSaleInquiryPdCount> pdCountByIdList = inqSaleInquiryPermissionService.getInqSaleInquiryPdCountByIdList(inquiryIdList);
        if (CollUtil.isEmpty(pdCountByIdList)) {
            return BaseResult.ofFail(BpErrorCode.BP_DELETE_PARAMETER_ERROR);
        }
        removeByIds(pdCountByIdList.stream().map(InqSaleInquiryPdCount::getId).collect(Collectors.toList()));

        // 更新询价单更新时间
        InqSaleInquiryPdCount inqSaleInquiryPdCount = pdCountByIdList.get(0);
        InqSaleInquiryProductSpu inqSaleInquiryProductSpu = inqSaleInquiryPermissionService.getInqSaleInquiryProductById(inqSaleInquiryPdCount.getInquiryProductId());
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(inqSaleInquiryProductSpu.getSaleInquiryId());
        String actionTitle = "action.InqSaleInquiryPdCount.delete";
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(inqSaleInquiryPdCount.getId());
        changeLog.setMasterEntityId(inqSaleInquiryProductSpu.getSaleInquiryId());
        changeLog.setMasterEntityName(FieldChangeLogEntityEnum.INQ_SALE_INQUIRY.getEntityName());
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_SALE_INQUIRY_PD_COUNT.getEntityName());
        changeLog.setActionType(FieldChangeActionType.DELETE.getCode());
        changeLog.setActionTitle(actionTitle);
        String count = inqSaleInquiryPdCount.getCount().stripTrailingZeros().toPlainString();
        if (StrUtil.isNotBlank(inqSaleInquiryProductSpu.getMeterUnitName())) {
            changeLog.setDetailIdentifier("询价产品为" + inqSaleInquiryProductSpu.getPdCnName() + "，数量为" + count
                    + inqSaleInquiryProductSpu.getMeterUnitName());
        } else {
            changeLog.setDetailIdentifier("询价产品为" + inqSaleInquiryProductSpu.getPdCnName() + "，数量为" + count);
        }
        fieldChangeLogService.recordOperationLog(SecurityUtil.getSimpleUser(), changeLog);

        // 发送聊天消息
        inqSaleInquiryService.inquiryProductUpdateMsg(inqSaleInquiryPdCount.getInquiryProductId());
        return BaseResult.ofSuccess(inquiryIdList);
    }

}
