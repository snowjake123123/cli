package com.huake.erp.business.service.inq;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.inq.InqPurInquiryProductSpuRecommendMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryProductSpuRecommendDetailRespVO;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryProductQuotationRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryRecommendRespVo;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.model.base.annotation.FieldType;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysFieldChangeLogService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 采购询价单推荐产品SPU信息表(InqPurInquiryProductSpuRecommend)表实体类(InqPurInquiryProductSpuRecommend)表服务接口
 *
 * @author kimi
 * @since 2026-01-07
 */
@Service
public class InqPurInquiryProductSpuRecommendService
        extends ServiceImpl<InqPurInquiryProductSpuRecommendMapper, InqPurInquiryProductSpuRecommend> {
    @Resource
    private InqPurInquiryProductSpuService inqPurInquiryProductSpuService;

    @Resource
    private InqSaleInquiryProductQuotationService inqSaleInquiryProductQuotationService;

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    @Resource
    private SysFieldChangeLogService fieldChangeLogService;

    public Map<Long, List<InqPurInquiryProductSpuRecommendDetailRespVO>> recommendProductsMap(List<Long> pdInfoIds, Long inquiryId) {
        if (CollUtil.isEmpty(pdInfoIds)) {
            return new HashMap<>();
        }
        List<InqPurInquiryProductSpuRecommendDetailRespVO> detailRespVOS = baseMapper.recommendProductsByPdInfoId(pdInfoIds, inquiryId);
        if (CollUtil.isEmpty(detailRespVOS)) {
            return new HashMap<>();
        }
        List<Long> ids = detailRespVOS.stream().map(InqPurInquiryProductSpuRecommendDetailRespVO::getId).toList();
        // 设置附件等信息
        inqPurInquiryProductSpuService.setAttachmentData(detailRespVOS, ids);
        return detailRespVOS.stream().collect(Collectors.groupingBy(InqPurInquiryProductSpuRecommendDetailRespVO::getInquiryProductId));
    }

    public InqPurInquiryProductSpuRecommend recommendProducts(SecurityUserInfo user, Long inquiryId, Long pdInfoId) {
        InqPurInquiryProductSpuRecommend recommend = new InqPurInquiryProductSpuRecommend();
        recommend.setId(IdWorker.getId());
        recommend.setInquiryId(inquiryId);
        recommend.setInquiryProductId(pdInfoId);
        recommend.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
        recommend.setOrgId(user.getOrgId());
        save(recommend);
        // 记录新增推荐卡片操作日志
        recommendProductsLog(recommend, user);
        return recommend;
    }

    private void recommendProductsLog(InqPurInquiryProductSpuRecommend recommend, SecurityUserInfo user) {
        String actionTitle = "action.InqPurInquirySheet.addRecommendProducts";
        String detailIdentifier = "";
        // 手动记录操作日志
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(recommend.getInquiryId());
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_PUR_INQUIRY_SHEET.getEntityName());
        changeLog.setDetailIdentifier(detailIdentifier);
        changeLog.setActionType(FieldChangeActionType.CREATE.getCode());
        changeLog.setActionTitle(actionTitle);
        changeLog.fillField("addRecommendProducts", "新增推荐产品", "action.InqPurInquirySheet.addRecommendProducts", FieldType.STRING);
        fieldChangeLogService.recordOperationLog(SimpleUserInfo.from(user), changeLog);
    }

    /**
     * 检查当前询价单推荐产品中是否存在重复产品
     *
     * @param inquiryId   采购询价单ID
     * @param excludeId   排除的产品ID
     * @param pdCnName    产品名称
     * @param specsCnName 产品规格
     * @param pdCnModel   产品型号
     * @return 重复产品数量
     */
    public int countDuplicateProduct(Long inquiryId, Long excludeId,
                                     String pdCnName, String specsCnName, String pdCnModel) {
        return baseMapper.countDuplicateProduct(inquiryId, excludeId, pdCnName, specsCnName, pdCnModel);
    }

    /**
     * 更新推荐产品的产品信息
     *
     * @param id      推荐产品ID
     * @param product 产品信息
     */
    public void updatePdInfo(Long id, PdInfoSpu product) {
        InqPurInquiryProductSpuRecommend update = new InqPurInquiryProductSpuRecommend();
        update.setId(id);
        update.setPdId(product.getPdId());
        update.setPdCode(product.getPdCode());
        updateById(update);
    }

    /**
     * 获取推荐报价信息
     *
     * @param inquiryProductIdList 询价单产品ID列表
     * @return 推荐报价信息
     */
    public Map<Long, List<InqSaleInquiryRecommendRespVo>> getRecommendQuotationByInquiryProductIdList(List<Long> inquiryProductIdList) {
        List<InqPurInquiryProductSpuRecommendDetailRespVO> list = baseMapper.recommendProductsByPdInfoId(inquiryProductIdList, null);
        list = list.stream().filter(detail -> Objects.equals(detail.getIsQuoted(),
                BizInquiryProductQuotationStatusEnum.QUOTED.getValue())).toList();
        if (CollUtil.isEmpty(list)) {
            return new HashMap<>();
        }

        List<InqSaleInquiryRecommendRespVo> detailRespVOS = BeanUtil.copyToList(list, InqSaleInquiryRecommendRespVo.class);
        List<Long> productQuotationIdList = detailRespVOS.stream().map(InqSaleInquiryRecommendRespVo::getId).toList();
        // 获取推荐报价信息
        Map<Long, List<InqSaleInquiryProductQuotationRespVo>> quotationMap = inqSaleInquiryProductQuotationService
                .getProductQuotationByInquiryProductIdList(productQuotationIdList, 1);

        // 设置附件等信息
        setAttachmentData(detailRespVOS, productQuotationIdList);

        for (InqSaleInquiryRecommendRespVo r : detailRespVOS) {
            r.setProcutQuotationList(quotationMap.getOrDefault(r.getId(), Lists.newArrayList()));
        }

        return detailRespVOS.stream().collect(Collectors.groupingBy(InqSaleInquiryRecommendRespVo::getInquiryProductId));
    }


    /**
     * 设置附件等信息
     *
     * @param records              询价单产品信息
     * @param inquiryProductIdList 询价单产品id
     */
    private void setAttachmentData(List<InqSaleInquiryRecommendRespVo> records, List<Long> inquiryProductIdList) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        // 设置产品主图
        List<InqSaleInquiryRecommendRespVo> list = records.stream().filter(product -> Objects.nonNull(product.getPdId())).toList();
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(list, InqSaleInquiryRecommendRespVo::getPdId, "pdMainPath");
    }


    public void deleteByInquiryIds(List<Long> inquiryIds) {
        remove(new LambdaQueryWrapper<InqPurInquiryProductSpuRecommend>()
                .in(InqPurInquiryProductSpuRecommend::getInquiryId, inquiryIds));
    }

    public void deleteByPdInfoIds(List<Long> pdInfoIdList) {
        remove(new LambdaQueryWrapper<InqPurInquiryProductSpuRecommend>()
                .in(InqPurInquiryProductSpuRecommend::getInquiryProductId, pdInfoIdList));
    }

    public List<InqPurInquiryProductSpuRecommend> listByInquiryProductIds(List<Long> inquiryProductIds) {
        return list(new LambdaQueryWrapper<InqPurInquiryProductSpuRecommend>()
                .in(InqPurInquiryProductSpuRecommend::getInquiryProductId, inquiryProductIds));
    }
}
