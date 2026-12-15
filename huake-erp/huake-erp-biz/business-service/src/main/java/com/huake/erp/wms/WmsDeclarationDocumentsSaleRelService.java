package com.huake.erp.wms;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsDeclarationDocumentsSaleRelMapper;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsSaleRel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-07-06
 */
@Service
@Slf4j
public class WmsDeclarationDocumentsSaleRelService extends ServiceImpl<WmsDeclarationDocumentsSaleRelMapper, WmsDeclarationDocumentsSaleRel> {


    public List<WmsDeclarationDocumentsSaleRel> getSaleRelOrderByDocumentId(Long documentId) {
        return baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsSaleRel>().eq(WmsDeclarationDocumentsSaleRel::getDocumentId, documentId));
    }

    public List<WmsDeclarationDocumentsSaleRel> getSaleRelOrderByDocumentIds(List<Long> documentIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsSaleRel>().in(WmsDeclarationDocumentsSaleRel::getDocumentId, documentIds));
    }
}
