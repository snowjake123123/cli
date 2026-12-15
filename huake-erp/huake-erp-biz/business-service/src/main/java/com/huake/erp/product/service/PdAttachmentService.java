package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.google.common.collect.Lists;
import com.huake.erp.co.entity.CoDocument;
import com.huake.erp.co.entity.CoPublicDocument;
import com.huake.erp.co.service.CoDocumentService;
import com.huake.erp.co.service.CoPublicDocumentService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.FileDelRelateReqVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.entity.PdHandbook;
import com.huake.erp.product.vo.req.FileOrderReqVo;
import com.huake.erp.product.vo.req.PdAttachmentLocalAddVo;
import com.huake.erp.product.vo.req.PdAttachmentOnlineAddVo;
import com.huake.erp.product.vo.req.PdAttachmentReqVo;
import com.huake.erp.product.vo.req.PdHandbookVo;
import com.huake.erp.product.vo.resp.PdBizFileResp;
import com.huake.erp.product.vo.resp.PdSkuRespVo;
import com.huake.erp.product.vo.resp.PdSpuTreeVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 产品附件信息表(PdAttachment)表服务实现类
 *
 * @author kimi
 * @since 2023-02-08
 */
@Slf4j
@Service
public class PdAttachmentService {

    @Resource
    private SysFileService sysFileService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private CoDocumentService myDocumentService;
    @Resource
    private CoPublicDocumentService publicDocumentService;
    @Resource
    private PdHandbookService handbookService;



    /**
     * 列表查询
     *
     * @return 查询结果
     */

    public BaseResult<List<BizFileResp>> getPdFileByPdIds(FileOrderReqVo reqVo) {
        reqVo.setObjType(FileObjTypeEnum.RELEVANT_FILE.getObjType());
        List<BizFileResp> data = fileRelatedSearchService.queryFullByFileReq(reqVo);
        if (CollUtil.isEmpty(data)) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofSuccess(CollUtil.distinct(data, BizFileResp::getFileId, false));
    }


    /**
     * 查询产品关联文件列表
     *
     * @param pdAttachment 筛选条件
     * @return 查询结果
     */
    public BaseResult<List<PdBizFileResp>> getPdAttachmentByList(PdAttachmentReqVo pdAttachment) {
        Long pdId = pdAttachment.getPdId();
        // 查询spu及sku关联文件
        PdSpuTreeVo spuTreeVo = pdInfoSpuService.getSpuTreeByPdId(pdId);
        if (Objects.isNull(spuTreeVo)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        List<Long> objIds = Lists.newArrayList();
        List<PdSkuRespVo> skuList = spuTreeVo.getSkuList();
        List<Long> skuPdIds = pdAttachment.getSkuPdIds();
        if (CollUtil.isEmpty(skuPdIds)) {
            //  不指定查询sku时 查询spu + sku关联文件
            objIds.add(pdId);
            objIds.addAll(skuList.stream().map(PdSkuRespVo::getSkuPdId).toList());
        } else {
            if (CollUtil.size(skuPdIds) == 1 && skuPdIds.get(0).equals(pdId)) {
                // 当pdId和skuPdId一样时 只查询spu对应的关联文件
                objIds.add(pdId);
            } else {
                objIds.addAll(skuPdIds);
            }
        }
        List<BizFileResp> fileResps = fileRelatedSearchService.queryFileRespByObj(objIds, pdAttachment.getObjType());
        List<PdBizFileResp> pdBizFileResps = BeanUtil.copyToList(fileResps, PdBizFileResp.class);
        for (PdBizFileResp fileResp : pdBizFileResps) {
            if (fileResp.getObjId().equals(pdId)) {
                fileResp.setObjCode(spuTreeVo.getPdCode());
            }
            for (PdSkuRespVo skuRespVo : skuList) {
                if (fileResp.getObjId().equals(skuRespVo.getSkuPdId())) {
                    fileResp.setObjCode(skuRespVo.getSkuPdCode());
                }
            }
        }
        return BaseResult.ofSuccess(pdBizFileResps);
    }


    /**
     * 通过主键删除数据
     *
     * @param reqVo 主键
     * @return 是否成功
     */

    public BaseResult<Object> delete(FileDelRelateReqVo reqVo) {
        if (CollUtil.isEmpty(reqVo.getRelatedIds())) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        BizFileReq fileReq = new BizFileReq()
                .withObjId(reqVo.getObjId())
                .withObjType(FileObjTypeEnum.RELEVANT_FILE.getObjType())
                .withDeleteRelatedIdList(reqVo.getRelatedIds());
        sysFileService.updateFileRelated(fileReq);
        return BaseResult.ofSuccess();
    }


    /**
     * 关联在线文件
     *
     * @param onlineAddVo 在线文件
     */
    public BaseResult<Object> online(PdAttachmentOnlineAddVo onlineAddVo) {
        Long pdId = onlineAddVo.getPdId();
        List<Long> sourceIds = onlineAddVo.getSourceIds();
        List<Long> existFileIds = fileRelatedSearchService.listRelatedIdsByObjIdsAndObjType(Collections.singletonList(onlineAddVo.getPdId()), FileObjTypeEnum.RELEVANT_FILE.getObjType());
        // 0我的文档
        if (onlineAddVo.getSourceType() == 0) {
            List<CoDocument> coDocuments = myDocumentService.listByIds(sourceIds);
            if (CollUtil.isEmpty(coDocuments)) {
                return BaseResult.ofFail(FileErrorCode.FILE_NOT_EXIST);
            }
            coDocuments.forEach(i -> {
                if (existFileIds.contains(i.getRelatedId())) {
                    throw new ServiceException(ProductErrorCode.E59300, i.getCode());
                }
            });
        }
        // 1公共文档
        if (onlineAddVo.getSourceType() == 1) {
            List<CoPublicDocument> coPublicDocuments = publicDocumentService.listByIds(sourceIds);
            if (CollUtil.isEmpty(coPublicDocuments)) {
                return BaseResult.ofFail(FileErrorCode.FILE_NOT_EXIST);
            }
            coPublicDocuments.forEach(i -> {
                if (existFileIds.contains(i.getRelatedId())) {
                    throw new ServiceException(ProductErrorCode.E59301, i.getCode());
                }
            });
        }
        // 2产品手册
        if (onlineAddVo.getSourceType() == 2) {
            List<PdHandbook> pdHandbooks = handbookService.listByIds(sourceIds);
            if (CollUtil.isEmpty(pdHandbooks)) {
                return BaseResult.ofFail(FileErrorCode.FILE_NOT_EXIST);
            }
            pdHandbooks.forEach(i -> {
                if (existFileIds.contains(i.getRelatedId())) {
                    throw new ServiceException(ProductErrorCode.E59302, i.getFileCode());
                }
            });
        }
        Integer bizType = onlineAddVo.getBizType();
        onlineAddVo.getFileReq().forEach(i -> i.getAddFileList().forEach(j -> j.setBizType(bizType)));
        sysFileService.updateFileRelated(onlineAddVo.getFileReq(), pdId);
        return BaseResult.ofSuccess();
    }


    /**
     * 产品档案-关联文件-本地上传
     *
     * @param localAddVo 本地上传
     */
    public BaseResult<Object> local(PdAttachmentLocalAddVo localAddVo) {
        PdHandbookVo handbookVo = new PdHandbookVo();

        BeanUtil.copyProperties(localAddVo, handbookVo);
        handbookVo.setFileReq(localAddVo.getFileReq());
        BaseResult<Object> insert = handbookService.insert(handbookVo, localAddVo.getPdId());
        if (!insert.isSuccess()) {
            if (insert.getCode() == ProductErrorCode.PD_HANDBOOK_FILE_NAME_EXIST.getCode()) {
                return BaseResult.ofFail(ProductErrorCode.PD_HANDBOOK_FILE_NAME_EXIST);
            }
            return insert;
        }
        return BaseResult.ofSuccess();
    }
}
