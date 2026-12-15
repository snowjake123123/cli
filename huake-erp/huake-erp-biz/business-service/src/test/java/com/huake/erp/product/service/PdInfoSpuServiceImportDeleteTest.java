package com.huake.erp.product.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.product.dao.PdInfoSpuMapper;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.product.dao.PdSkuBarcodeMapper;
import com.huake.erp.product.entity.PdImgAlbumRelation;
import com.huake.erp.product.entity.PdSkuBarcode;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 期初导入删除：批次记录里同时有 SKU id 与无 SKU 产品的产品 id
 *
 * @author kian
 * @since 2026-11-30
 */
class PdInfoSpuServiceImportDeleteTest {

    private static final long PD_ALL_SKUS = 1L;
    private static final long PD_PARTIAL_SKUS = 2L;
    private static final long PD_NO_SKU = 3L;
    private static final long PD_SKU_ADDED_LATER = 4L;
    private static final long GHOST_ID = 5L;
    private static final long SKU_A1 = 11L;
    private static final long SKU_A2 = 12L;
    private static final long SKU_B1 = 21L;
    private static final long SKU_B2 = 22L;

    private PdInfoSpuMapper spuMapper;
    private PdInfoSkuService skuService;
    private WmsInvRemoteQueryService invService;
    private PdSkuBarcodeMapper barcodeMapper;
    private SysFileService sysFileService;
    private PdImgAlbumRelationService albumRelationService;
    private PdInfoSpuService service;

    @BeforeEach
    void setUp() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "pd-sku-test");
        TableInfoHelper.initTableInfo(assistant, PdInfoSku.class);
        TableInfoHelper.initTableInfo(assistant, PdInfoSpu.class);
        TableInfoHelper.initTableInfo(assistant, PdSkuBarcode.class);
        TableInfoHelper.initTableInfo(assistant, PdImgAlbumRelation.class);
        spuMapper = mock(PdInfoSpuMapper.class);
        skuService = mock(PdInfoSkuService.class);
        invService = mock(WmsInvRemoteQueryService.class);
        service = new PdInfoSpuService();
        ReflectionTestUtils.setField(service, "baseMapper", spuMapper);
        ReflectionTestUtils.setField(service, "pdInfoSkuService", skuService);
        ReflectionTestUtils.setField(service, "wmsInvRemoteQueryService", invService);
        barcodeMapper = mock(PdSkuBarcodeMapper.class);
        sysFileService = mock(SysFileService.class);
        albumRelationService = mock(PdImgAlbumRelationService.class);
        ReflectionTestUtils.setField(service, "pdSkuBarcodeMapper", barcodeMapper);
        ReflectionTestUtils.setField(service, "sysFileService", sysFileService);
        ReflectionTestUtils.setField(service, "pdImgAlbumRelationService", albumRelationService);
        when(invService.queryPdInventoryMap(anyCollection(), anyCollection())).thenReturn(Map.of());
    }

    @Test
    void skuIdsAndProductIdsDeletedTogether() {
        when(skuService.list(any(Wrapper.class))).thenReturn(List.of(sku(PD_ALL_SKUS, SKU_A1),
                sku(PD_ALL_SKUS, SKU_A2), sku(PD_PARTIAL_SKUS, SKU_B1)));
        when(skuService.selectAllSkuBySkuPdIds(anyList())).thenReturn(List.of(sku(PD_ALL_SKUS, SKU_A1),
                sku(PD_ALL_SKUS, SKU_A2), sku(PD_PARTIAL_SKUS, SKU_B1), sku(PD_PARTIAL_SKUS, SKU_B2)));
        // 补了供货商的产品与已删除的 id 都不会被筛出
        when(spuMapper.selectPdIdsWithoutSku(List.of(PD_NO_SKU, PD_SKU_ADDED_LATER, GHOST_ID)))
                .thenReturn(List.of(PD_NO_SKU));

        service.physicalDeleteImportPdInfos(List.of(SKU_A1, SKU_A2, SKU_B1, PD_NO_SKU, PD_SKU_ADDED_LATER, GHOST_ID));

        verify(skuService).checkSkuPdIdQuote(List.of(SKU_A1, SKU_A2, SKU_B1));
        ArgumentCaptor<List<Long>> pdIds = listCaptor();
        verify(spuMapper).physicalDeletePdInfos(pdIds.capture());
        assertThat(pdIds.getValue()).containsExactlyInAnyOrder(PD_ALL_SKUS, PD_NO_SKU);
        verify(spuMapper).physicalDeletePdOtherInfos(pdIds.getValue());
        verify(skuService).delete(List.of(SKU_A1, SKU_A2, SKU_B1));
        // 导入挂的条码、挂条码用的供货商层包装、被删产品的图片一起清掉
        verify(barcodeMapper).delete(any(Wrapper.class));
        verify(spuMapper).physicalDeletePdPackage(List.of(SKU_A1, SKU_A2, SKU_B1));
        verify(sysFileService).batchDeleteFilesByObjIdsAndType(pdIds.getValue(), FileObjTypeEnum.PRODUCT_IMAGE.getObjType());
        verify(albumRelationService).remove(any(Wrapper.class));
    }

    @Test
    void productIdsOnlySkipSkuPath() {
        when(spuMapper.selectPdIdsWithoutSku(List.of(PD_NO_SKU))).thenReturn(List.of(PD_NO_SKU));

        service.physicalDeleteImportPdInfos(List.of(PD_NO_SKU));

        verify(spuMapper).physicalDeletePdInfos(List.of(PD_NO_SKU));
        verify(skuService, never()).checkSkuPdIdQuote(anyList());
        verify(skuService, never()).delete(anyList());
    }

    @Test
    void productWithBalanceNotDeleted() {
        when(spuMapper.selectPdIdsWithoutSku(List.of(PD_NO_SKU))).thenReturn(List.of(PD_NO_SKU));
        when(invService.queryPdInventoryMap(anyCollection(), anyCollection()))
                .thenReturn(Map.of(PD_NO_SKU, BigDecimal.ONE));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.physicalDeleteImportPdInfos(List.of(PD_NO_SKU)));

        assertSame(ProductErrorCode.BASE_EXIST_BALANCE, ex.getResultCode());
        verify(spuMapper, never()).physicalDeletePdInfos(anyList());
    }

    @Test
    void productUsedByDocumentNotDeleted() {
        when(spuMapper.selectPdIdsWithoutSku(List.of(PD_NO_SKU))).thenReturn(List.of(PD_NO_SKU));
        when(spuMapper.productRelatedPurchaseOrderIds(List.of(PD_NO_SKU))).thenReturn(List.of(99L));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.physicalDeleteImportPdInfos(List.of(PD_NO_SKU)));

        assertSame(ProductErrorCode.BASE_ORDER_USED, ex.getResultCode());
        verify(spuMapper, never()).physicalDeletePdInfos(anyList());
    }

    private static PdInfoSku sku(long pdId, long skuPdId) {
        PdInfoSku sku = new PdInfoSku();
        sku.setPdId(pdId);
        sku.setSkuPdId(skuPdId);
        return sku;
    }

    @SuppressWarnings("unchecked")
    private static ArgumentCaptor<List<Long>> listCaptor() {
        return ArgumentCaptor.forClass(List.class);
    }
}
