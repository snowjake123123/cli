package com.huake.erp.business.dao.inq;

import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.inq.InqSaleInquiryRelation;
import com.huake.erp.model.system.vo.req.BizFileReq;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 询价聚合主键有序锁，所有 SQL 定义在同名 XML。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Mapper
public interface InqInquiryWriteMapper {

    /**
     * 批量查询当前组织内允许读取的销售头，遵循制单人和创建人层级。
     *
     * @param ids       销售头集合
     * @param userIds   真实销售权限层级
     * @param orgId     当前组织
     * @param allFormal 总经理权限
     * @return 允许读取的销售头
     */
    List<Long> findVisibleSaleIds(@Param("ids") Collection<Long> ids, @Param("userIds") Collection<Long> userIds,
                                  @Param("orgId") Long orgId, @Param("allFormal") boolean allFormal);

    /**
     * 批量读取正式单各产品的整卡编辑和来源新增报价权限。
     *
     * @param ids       采购头集合
     * @param userIds   本人及组织下级
     * @param orgId     当前组织
     * @param allFormal 总经理权限
     * @return 普通及推荐产品权限，不把来源权限提升为整卡编辑权
     */
    List<Map<String, Object>> quotationProductPermissions(@Param("ids") Collection<Long> ids,
                                                          @Param("userIds") Collection<Long> userIds, @Param("orgId") Long orgId, @Param("allFormal") boolean allFormal);

    /**
     * 锁前只发现采购单关联的销售头，不能用发现结果作写入决策。
     *
     * @param ids 采购单集合
     * @return 采购头的身份与来源
     */
    List<InqPurInquirySheet> findPurchaseHeads(@Param("ids") Collection<Long> ids);

    /**
     * 主键升序锁销售头，必须先于所有采购锁。
     *
     * @param ids 销售单集合
     * @return 锁定的当前销售头
     */
    List<InqSaleInquiry> lockSaleHeads(@Param("ids") Collection<Long> ids);

    /**
     * 主键升序锁采购头，之后重新核验归属和权限。
     *
     * @param ids 采购单集合
     * @return 锁定的当前采购头
     */
    List<InqPurInquirySheet> lockPurchaseHeads(@Param("ids") Collection<Long> ids);

    /**
     * 已持锁聚合批量递增版本，调用方校验影响数量。
     *
     * @param heads 实际变化且仍存在的头，携带锁定时版本
     * @return 更新头数
     */

    /**
     * 判断旧协议是否面对包含合并成果的聚合。
     *
     * @param inquiryId 采购单
     * @return 存在合并成果
     */

    /**
     * 批量筛选当前组织内可见单据；手动新增单仅对制单人层级及公司总经理放行。
     *
     * @param ids       待查采购单
     * @param userIds   当前用户及组织下级
     * @param orgId     当前组织
     * @param allFormal 当前组织是否具有全部单据权限（包括手动新增单总经理权限）
     * @return 可见采购单标识
     */
    List<Long> findVisibleInquiryIds(@Param("ids") Collection<Long> ids, @Param("userIds") Collection<Long> userIds,
                                     @Param("orgId") Long orgId, @Param("allFormal") boolean allFormal);

    /**
     * 筛选可修改单据，不将来源关系的资料可见权扩大为整单修改权。
     *
     * @param ids       待查采购单
     * @param userIds   当前用户及组织下级
     * @param orgId     当前组织
     * @param allFormal 当前组织是否具有全部单据权限（包括手动新增单总经理权限）
     * @return 可修改单据标识
     */
    List<Long> findEditableInquiryIds(@Param("ids") Collection<Long> ids, @Param("userIds") Collection<Long> userIds,
                                      @Param("orgId") Long orgId, @Param("allFormal") boolean allFormal);

    /**
     * 批量解析报价、推荐、普通卡及数量所属；锁后再次调用核对。
     *
     * @param productIds        普通卡集合
     * @param recommendationIds 推荐集合
     * @param quotationIds      报价集合
     * @param demandIds         需求集合
     * @return 产品和报价真实归属
     */
    List<Map<String, Object>> discoverOwners(@Param("productIds") Collection<Long> productIds,
                                             @Param("recommendationIds") Collection<Long> recommendationIds,
                                             @Param("quotationIds") Collection<Long> quotationIds,
                                             @Param("demandIds") Collection<Long> demandIds);

    /**
     * 按文件对象批量发现真实归属，不以请求内关联实体的归属作依据。
     *
     * @param rows 文件对象集合
     * @return 每个真实对象唯一归属
     */
    List<Map<String, Object>> fileOwners(@Param("rows") Collection<BizFileReq> rows);

    /**
     * 批量核验普通卡的采购/销售编辑权限，不使用 origin 扩大共享卡权限。
     *
     * @param ids       普通卡集合
     * @param userIds   当前用户层级
     * @param orgId     当前组织
     * @param allFormal 组织全权
     * @return 产品及两侧权限
     */
    List<Map<String, Object>> fileProductPermissions(@Param("ids") Collection<Long> ids,
                                                     @Param("userIds") Collection<Long> userIds, @Param("orgId") Long orgId, @Param("allFormal") boolean allFormal);

    /**
     * 批量发现下游当前存续询价关系，删除和编辑外层先于下游写入持锁。
     *
     * @param billIds  下游主键
     * @param billType 服务端固定单据类型
     * @return 存续关系
     */
    List<InqSaleInquiryRelation> relationsByBills(@Param("billIds") Collection<Long> billIds, @Param("billType") int billType);

    /**
     * 按销售可见权限与当前发布有效状态筛选允许真实采纳的报价。
     *
     * @param ids       报价主键
     * @param userIds   当前用户层级
     * @param orgId     当前组织
     * @param allFormal 组织全权
     * @return 允许采纳的报价主键
     */
    List<Long> adoptableQuotationIds(@Param("ids") Collection<Long> ids, @Param("userIds") Collection<Long> userIds,
                                     @Param("orgId") Long orgId, @Param("allFormal") boolean allFormal);

    /**
     * 自动完成本批销售询价，状态与关系在同一事务提交。
     *
     * @param ids 已锁销售头
     * @return 更新数量
     */
    int completeSaleHeads(@Param("ids") Collection<Long> ids);

    /**
     * 自动完成本批关联采购头，不独立增加版本。
     *
     * @param ids 已锁采购头
     * @return 更新数量
     */
    int completePurchaseHeads(@Param("ids") Collection<Long> ids);
}
