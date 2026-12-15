package com.huake.erp.business.dao.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqQuotationHistory;
import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.entity.inq.InqSaleInquiryRelation;
import com.huake.erp.business.vo.req.inq.InqPurInquiryProductQueryVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryProductDetailRespVo;
import com.huake.erp.business.vo.resp.inq.InqQuotationHistoryRespVo;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPackage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 新询价业务的批量数据访问，禁止在业务循环中逐行调用。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Mapper
public interface InqInquiryDataMapper {

    /**
     * 按已锁销售聚合中的真实需求主键批量删除。
     *
     * @param ids 已校验需求主键
     * @return 删除数量
     */
    int deleteDemands(@Param("ids") Collection<Long> ids);


    /**
     * 在SPU、供货商及SKU后统一读取包装引用，执行时共享锁定。
     *
     * @param ids  包装档案主键
     * @param lock 是否执行共享锁
     * @return 正常包装与真实SKU归属
     */
    List<PdPackage> archivePackages(@Param("ids") Collection<Long> ids, @Param("lock") boolean lock);


    /**
     * 手动新增单包含尚未询价的产品，按数据库分页读取需求快照。
     *
     * @param page  数据库分页
     * @param query 已授权采购头及筛选
     * @return 手动新增单产品页
     */
    Page<InqPurInquiryProductDetailRespVo> personalProducts(Page<InqPurInquiryProductDetailRespVo> page,
                                                            @Param("query") InqPurInquiryProductQueryVo query);

    /**
     * 导入仅修改既有产品销售备注，不整包覆盖合并和归属字段。
     *
     * @param rows 已授权产品与新备注
     * @return 更新数量
     */
    int updateProductRemarks(@Param("rows") Collection<InqSaleInquiryProductSpu> rows);

    /**
     * 批量读取普通卡，包含销售未询价的同品卡。
     *
     * @param ids     ids 查询或批量参数
     * @param saleIds saleIds 查询或批量参数
     * @return 查询结果
     */
    List<InqSaleInquiryProductSpu> products(@Param("ids") Collection<Long> ids, @Param("saleIds") Collection<Long> saleIds);

    /**
     * 批量读取报价当前态，不读取旧阶梯或包装附表。
     *
     * @param ids ids 查询或批量参数
     * @return 查询结果
     */
    List<InqPurInquiryProductQuotation> quotations(@Param("ids") Collection<Long> ids);

    /**
     * 批量读取一层推荐卡。
     *
     * @param ids ids 查询或批量参数
     * @return 查询结果
     */
    List<InqPurInquiryProductSpuRecommend> recommendations(@Param("ids") Collection<Long> ids);

    /**
     * 按业务对象和真实文件类型读取关联。
     *
     * @param ids ids 查询或批量参数
     * @return 查询结果
     */
    List<SysFileRelated> files(@Param("ids") Collection<Long> ids);

    /**
     * 批量读取正式销售需求数量。
     *
     * @param ids ids 查询或批量参数
     * @return 查询结果
     */
    List<InqSaleInquiryPdCount> demands(@Param("ids") Collection<Long> ids);

    /**
     * 仅依据真实存续下游关系查询在用报价。
     *
     * @param ids ids 查询或批量参数
     * @return 查询结果
     */
    List<Long> adoptedQuotationIds(@Param("ids") Collection<Long> ids);

    /**
     * 批量新增，主键需在建立跨表映射前预分配。
     *
     * @param rows rows 查询或批量参数
     * @return 影响行数
     */
    int insertProducts(@Param("rows") Collection<InqSaleInquiryProductSpu> rows);

    /**
     * 批量新增，主键需在建立跨表映射前预分配。
     *
     * @param rows rows 查询或批量参数
     * @return 影响行数
     */
    int insertQuotations(@Param("rows") Collection<InqPurInquiryProductQuotation> rows);

    /**
     * 批量新增，主键需在建立跨表映射前预分配。
     *
     * @param rows rows 查询或批量参数
     * @return 影响行数
     */
    int insertRecommendations(@Param("rows") Collection<InqPurInquiryProductSpuRecommend> rows);

    /**
     * 已锁且校验归属后的批量最终态更新，空值按明确编辑结果落库。
     *
     * @param rows rows 查询或批量参数
     * @return 影响行数
     */
    int updateProducts(@Param("rows") Collection<InqSaleInquiryProductSpu> rows);

    /**
     * 已锁且校验归属后的批量最终态更新，空值按明确编辑结果落库。
     *
     * @param rows rows 查询或批量参数
     * @return 影响行数
     */
    int updateQuotations(@Param("rows") Collection<InqPurInquiryProductQuotation> rows);

    /**
     * 已锁且校验归属后的批量最终态更新，空值按明确编辑结果落库。
     *
     * @param rows rows 查询或批量参数
     * @return 影响行数
     */
    int updateRecommendations(@Param("rows") Collection<InqPurInquiryProductSpuRecommend> rows);

    /**
     * 按已校验主键批量物理删除，不触发共享档案及文件级联。
     *
     * @param ids ids 查询或批量参数
     * @return 影响行数
     */
    int deleteProducts(@Param("ids") Collection<Long> ids);

    /**
     * 按已校验主键批量物理删除，不触发共享档案及文件级联。
     *
     * @param ids ids 查询或批量参数
     * @return 影响行数
     */
    int deleteQuotations(@Param("ids") Collection<Long> ids);

    /**
     * 按已校验主键批量物理删除，不触发共享档案及文件级联。
     *
     * @param ids ids 查询或批量参数
     * @return 影响行数
     */
    int deleteRecommendations(@Param("ids") Collection<Long> ids);

    /**
     * 在业务完成后按已锁归属清理来源或手动新增单数据。
     *
     * @param ids ids 查询或批量参数
     * @return 影响行数
     */
    int deletePersonalHeads(@Param("ids") Collection<Long> ids);

    /**
     * 按档案主键有序读取；执行时共享锁与禁用及删除互斥。
     *
     * @param ids  ids 查询或批量参数
     * @param lock lock 查询或批量参数
     * @return 查询结果
     */
    List<PdInfoSpu> archiveProducts(@Param("ids") Collection<Long> ids, @Param("lock") boolean lock);

    /**
     * 按档案主键有序读取；执行时共享锁与禁用及删除互斥。
     *
     * @param ids  ids 查询或批量参数
     * @param lock lock 查询或批量参数
     * @return 查询结果
     */
    List<BpSupplierArchivesBase> archiveSuppliers(@Param("ids") Collection<Long> ids, @Param("lock") boolean lock);

    /**
     * 按档案主键有序读取；执行时共享锁与禁用及删除互斥。
     *
     * @param ids  ids 查询或批量参数
     * @param lock lock 查询或批量参数
     * @return 查询结果
     */
    List<PdInfoSku> archiveSkus(@Param("ids") Collection<Long> ids, @Param("lock") boolean lock);

    /**
     * 按数据库0900排序规则查询完整三项重复报价组。
     *
     * @param inquiryId inquiryId 查询或批量参数
     * @return 查询结果
     */
    List<Long> sameQuotationKeys(@Param("inquiryId") Long inquiryId);

    /**
     * 读取已校验产品的单位快照。
     *
     * @param ids ids 查询或批量参数
     * @return 查询结果
     */
    List<PdInfoDetail> archiveProductUnits(@Param("ids") Collection<Long> ids);

    /**
     * 按数据库0900排序规则校验手动新增单保存最终态的完整三项报价键。
     *
     * @param rows 最终态报价行，支持显式空值
     * @return 查询结果
     */
    List<Long> duplicateFinalQuotations(@Param("rows") Collection<InqPurInquiryProductQuotation> rows);

    /**
     * 按主文件标识查询已上传且未删除的文件。
     *
     * @param ids       ids 查询或批量参数
     * @return 查询结果
     */
    List<SysFile> bindableFiles(@Param("ids") Collection<Long> ids);

    /**
     * 查询已通过真实报价权限校验的历史，只返回页面所需字段。
     *
     * @param quotationId 当前报价主键
     * @param sale        销售端不含最新快照
     * @param orgId       当前组织
     * @return 历史报价
     */
    List<InqQuotationHistoryRespVo> quotationHistory(@Param("quotationId") Long quotationId,
                                                     @Param("sale") boolean sale, @Param("orgId") Long orgId);

    /**
     * 已锁手动新增单更新产品统计，不改变系统身份和日期。
     *
     * @param inquiryId    当前手动新增单
     * @param productCount 有效普通卡数量
     * @return 影响行数
     */
    int updatePersonalCount(@Param("inquiryId") Long inquiryId, @Param("productCount") int productCount);

    /**
     * 已锁采购头仅回写状态统计。
     *
     * @param head 重新计算统计后的头
     * @return 影响行数
     */
    int updatePurchaseStatistics(@Param("head") InqPurInquirySheet head);

    /**
     * 同一聚合事务批量回写采购统计。
     *
     * @param heads 当前采购头及最终统计
     * @return 更新行数
     */
    int updatePurchaseStatisticsBatch(@Param("heads") Collection<InqPurInquirySheet> heads);

    /**
     * 按真实销售采购关联批量回写销售统计。
     *
     * @param heads 当前采购头及最终统计
     * @return 更新行数
     */
    int updateSaleStatisticsBatch(@Param("heads") Collection<InqPurInquirySheet> heads);

    /**
     * 同步已锁销售头的采购报价统计，不改销售其他字段。
     *
     * @param head 具有真实销售源 ID 的采购头
     * @return 影响行数
     */
    int updateSaleStatistics(@Param("head") InqPurInquirySheet head);

    /**
     * 已锁报价批量取消原最新历史。
     *
     * @param ids 报价主键
     * @return 影响行数
     */
    int expireLatestHistory(@Param("ids") Collection<Long> ids);

    /**
     * 批量插入完整的已发布历史快照。
     *
     * @param rows 含预生成历史主键的记录
     * @return 影响行数
     */
    int insertPublishedHistory(@Param("rows") Collection<InqQuotationHistory> rows);
    /**
     * 冻结销售询价群及有效成员，不能在重试阶段重取接收人。
     *
     * @param saleInquiryId 销售询价单
     * @param orgId 当前组织
     * @return 群和成员身份
     */
    /**
     * 销售删除或换档案时保留合并成果并使普通卡失效。
     *
     * @param ids 已锁普通卡集合
     * @return 影响行数
     */
    int invalidateProducts(@Param("ids") Collection<Long> ids);

    /**
     * 随普通卡使其推荐子卡失效。
     *
     * @param ids 已锁普通卡集合
     * @return 影响行数
     */
    int invalidateRecommendations(@Param("ids") Collection<Long> ids);

    /**
     * 使普通和推荐报价失效但保留主键与历史。
     *
     * @param ids 已锁普通卡集合
     * @return 影响行数
     */
    int invalidateProductQuotations(@Param("ids") Collection<Long> ids);

    /**
     * 普通卡自身或推荐品当前存在有价格且正式发布的报价时，销售删除保留整组资料。
     *
     * @param ids 普通卡集合
     * @return 需保留的普通卡
     */
    List<Long> achievementProductIds(@Param("ids") Collection<Long> ids);

    /**
     * 批量读取当前完整采纳关系，含同一报价对应不同下游的多条身份。
     *
     * @param ids     当前报价集合，可空
     * @param saleIds 当前销售头集合，可空
     * @return 存续关系
     */
    List<InqSaleInquiryRelation> relations(@Param("ids") Collection<Long> ids, @Param("saleIds") Collection<Long> saleIds);
}
